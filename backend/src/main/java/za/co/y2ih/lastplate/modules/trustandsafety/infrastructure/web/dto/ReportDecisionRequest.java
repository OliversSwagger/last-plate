package za.co.y2ih.lastplate.modules.trustandsafety.infrastructure.web.dto;

import jakarta.validation.constraints.Size;

public class ReportDecisionRequest {

    @Size(max = 5000, message = "Note must not exceed 5000 characters")
    private String note;

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
