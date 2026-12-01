package za.co.y2ih.lastplate.modules.handover.infrastructure.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class ConfirmHandoverRequest {

    @NotNull(message = "Actual quantity is required")
    @Min(value = 0, message = "Actual quantity cannot be negative")
    private Integer actualQuantity;

    private String notes;

    public Integer getActualQuantity() { return actualQuantity; }
    public void setActualQuantity(Integer actualQuantity) { this.actualQuantity = actualQuantity; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
