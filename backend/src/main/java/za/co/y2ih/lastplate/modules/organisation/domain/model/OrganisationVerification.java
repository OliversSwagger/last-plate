package za.co.y2ih.lastplate.modules.organisation.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "organisation_verification")
public class OrganisationVerification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organisation_id", nullable = false, unique = true)
    private Organisation organisation;

    @Column(name = "organisation_category")
    private String organisationCategory;

    @Column(name = "registration_number")
    private String registrationNumber;

    @Column(name = "primary_contact_name", nullable = false)
    private String primaryContactName;

    @Column(name = "activities_description", nullable = false, columnDefinition = "TEXT")
    private String activitiesDescription;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected OrganisationVerification() {}

    public OrganisationVerification(Organisation organisation, String organisationCategory,
                                    String registrationNumber, String primaryContactName,
                                    String activitiesDescription) {
        this.organisation = organisation;
        this.organisationCategory = organisationCategory;
        this.registrationNumber = registrationNumber;
        this.primaryContactName = primaryContactName;
        this.activitiesDescription = activitiesDescription;
        this.submittedAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Organisation getOrganisation() { return organisation; }
    public String getOrganisationCategory() { return organisationCategory; }
    public String getRegistrationNumber() { return registrationNumber; }
    public String getPrimaryContactName() { return primaryContactName; }
    public String getActivitiesDescription() { return activitiesDescription; }
    public Instant getSubmittedAt() { return submittedAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(String organisationCategory, String registrationNumber,
                       String primaryContactName, String activitiesDescription) {
        this.organisationCategory = organisationCategory;
        this.registrationNumber = registrationNumber;
        this.primaryContactName = primaryContactName;
        this.activitiesDescription = activitiesDescription;
        this.updatedAt = Instant.now();
    }
}
