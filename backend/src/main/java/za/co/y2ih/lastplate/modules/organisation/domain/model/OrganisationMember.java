package za.co.y2ih.lastplate.modules.organisation.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "organisation_members")
public class OrganisationMember {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organisation_id", nullable = false)
    private Organisation organisation;

    @Column(name = "role", nullable = false)
    private String role;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected OrganisationMember() {}

    public OrganisationMember(User user, Organisation organisation, String role) {
        this.user = user;
        this.organisation = organisation;
        this.role = role;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public User getUser() { return user; }
    public Organisation getOrganisation() { return organisation; }
    public String getRole() { return role; }
    public Instant getCreatedAt() { return createdAt; }
}
