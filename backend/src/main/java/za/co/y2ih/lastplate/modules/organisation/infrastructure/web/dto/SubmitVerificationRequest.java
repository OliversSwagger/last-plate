package za.co.y2ih.lastplate.modules.organisation.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SubmitVerificationRequest {

    private String organisationCategory;
    private String registrationNumber;

    @NotBlank(message = "Primary contact name is required")
    @Size(max = 255)
    private String primaryContactName;

    @NotBlank(message = "Activities description is required")
    @Size(max = 5000, message = "Activities description must not exceed 5000 characters")
    private String activitiesDescription;

    public String getOrganisationCategory() { return organisationCategory; }
    public void setOrganisationCategory(String organisationCategory) { this.organisationCategory = organisationCategory; }
    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }
    public String getPrimaryContactName() { return primaryContactName; }
    public void setPrimaryContactName(String primaryContactName) { this.primaryContactName = primaryContactName; }
    public String getActivitiesDescription() { return activitiesDescription; }
    public void setActivitiesDescription(String activitiesDescription) { this.activitiesDescription = activitiesDescription; }
}
