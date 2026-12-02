package za.co.y2ih.lastplate.modules.discovery.infrastructure.persistence;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import za.co.y2ih.lastplate.modules.discovery.domain.model.DiscoveryCriteria;
import za.co.y2ih.lastplate.modules.discovery.domain.model.DiscoveryRow;
import za.co.y2ih.lastplate.modules.discovery.domain.model.DiscoverySearchResult;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

/**
 * Discovery search against PostgreSQL/PostGIS (Spec 04).
 *
 * <p>The SQL is assembled from fixed fragments only. Every value that comes from a request
 * (coordinates, radius, filters, paging) is a bound parameter and is never concatenated into the
 * text. A filter fragment is added only when that filter is present, so no nullable enum
 * parameter is ever bound.</p>
 *
 * <p>Distance search uses {@code ST_DWithin} on the {@code geography} column, which can use the
 * GiST index {@code idx_food_listings_location}, and orders by exact geodesic distance in metres.
 * The exact address and the coordinates are never selected.</p>
 *
 * <p>{@code collection_deadline} is a {@code TIMESTAMP} column written from an {@code Instant}
 * by JPA. Bound values here are passed as {@link OffsetDateTime} (UTC) so PostgreSQL converts
 * them with the same session time zone rule JPA uses when it writes the column.</p>
 */
@Repository
public class DiscoverySearchRepository {

    /** A SQL text and its bound parameters, exposed so the plan test can EXPLAIN exactly what runs. */
    public record SqlQuery(String sql, MapSqlParameterSource parameters) {
    }

    // Longitude first: ST_MakePoint(x, y)
    private static final String ORIGIN =
            "CAST(ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326) AS geography)";

    private static final String SELECT_COLUMNS = """
            SELECT f.id,
                   f.title,
                   CAST(f.category AS text) AS category,
                   f.quantity_available - f.quantity_reserved AS quantity_remaining,
                   f.unit_of_measurement,
                   f.collection_deadline,
                   f.location_city,
                   CAST(f.delivery_arrangement AS text) AS delivery_arrangement,
                   f.delivery_fee_rands,
            """;

    private static final String FROM_AND_BASE_FILTER = """
            FROM food_listings f
            WHERE f.status = 'AVAILABLE'
              AND f.collection_deadline > :now
              AND f.quantity_available - f.quantity_reserved > 0
            """;

    private static final RowMapper<DiscoveryRow> ROW_MAPPER = (rs, rowNum) -> {
        double distance = rs.getDouble("distance_m");
        Double distanceMetres = rs.wasNull() ? null : distance;
        return new DiscoveryRow(
                rs.getObject("id", UUID.class),
                rs.getString("title"),
                FoodCategory.valueOf(rs.getString("category")),
                rs.getInt("quantity_remaining"),
                rs.getString("unit_of_measurement"),
                // TIMESTAMP without time zone: read as local time, the inverse of how JPA wrote it
                rs.getTimestamp("collection_deadline").toInstant(),
                rs.getString("location_city"),
                DeliveryArrangement.valueOf(rs.getString("delivery_arrangement")),
                rs.getBigDecimal("delivery_fee_rands"),
                distanceMetres);
    };

    private final NamedParameterJdbcTemplate jdbc;

    public DiscoverySearchRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public DiscoverySearchResult search(DiscoveryCriteria criteria) {
        SqlQuery pageQuery = buildSearchQuery(criteria);
        List<DiscoveryRow> rows = jdbc.query(pageQuery.sql(), pageQuery.parameters(), ROW_MAPPER);

        SqlQuery countQuery = buildCountQuery(criteria);
        Long total = jdbc.queryForObject(countQuery.sql(), countQuery.parameters(), Long.class);
        return new DiscoverySearchResult(rows, total == null ? 0 : total);
    }

    /** The exact page query that {@link #search} runs, including ordering and paging. */
    public SqlQuery buildSearchQuery(DiscoveryCriteria criteria) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String where = filters(criteria, params);

        StringBuilder sql = new StringBuilder(SELECT_COLUMNS);
        if (criteria.isSpatial()) {
            sql.append("       ST_Distance(f.location, ").append(ORIGIN).append(") AS distance_m\n");
        } else {
            sql.append("       CAST(NULL AS double precision) AS distance_m\n");
        }
        sql.append(FROM_AND_BASE_FILTER).append(where);
        if (criteria.isSpatial()) {
            sql.append("ORDER BY distance_m ASC, f.collection_deadline ASC, f.id ASC\n");
        } else {
            sql.append("ORDER BY f.collection_deadline ASC, f.id ASC\n");
        }
        sql.append("LIMIT :limit OFFSET :offset");
        params.addValue("limit", criteria.size());
        params.addValue("offset", criteria.offset());
        return new SqlQuery(sql.toString(), params);
    }

    /** The count query with exactly the same filters as the page query. */
    public SqlQuery buildCountQuery(DiscoveryCriteria criteria) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String where = filters(criteria, params);
        return new SqlQuery("SELECT COUNT(*)\n" + FROM_AND_BASE_FILTER + where, params);
    }

    /** Appends the optional filter fragments and binds their parameters. Fixed text only. */
    private static String filters(DiscoveryCriteria criteria, MapSqlParameterSource params) {
        params.addValue("now", utc(criteria.now()));
        StringBuilder where = new StringBuilder();
        if (criteria.isSpatial()) {
            where.append("  AND f.location IS NOT NULL\n")
                 .append("  AND ST_DWithin(f.location, ").append(ORIGIN).append(", :radiusMetres)\n");
            params.addValue("latitude", criteria.origin().latitude());
            params.addValue("longitude", criteria.origin().longitude());
            params.addValue("radiusMetres", criteria.radiusMetres());
        }
        if (criteria.category() != null) {
            where.append("  AND f.category = CAST(:category AS food_category)\n");
            params.addValue("category", criteria.category().name());
        }
        if (criteria.delivery() != null) {
            where.append("  AND f.delivery_arrangement = CAST(:delivery AS delivery_arrangement)\n");
            params.addValue("delivery", criteria.delivery().name());
        }
        if (criteria.collectBefore() != null) {
            where.append("  AND f.collection_deadline <= :collectBefore\n");
            params.addValue("collectBefore", utc(criteria.collectBefore()));
        }
        return where.toString();
    }

    private static OffsetDateTime utc(Instant instant) {
        return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}
