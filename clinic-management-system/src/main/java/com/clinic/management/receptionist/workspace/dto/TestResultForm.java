package com.clinic.management.receptionist.workspace.dto;

import jakarta.validation.constraints.*;

public class TestResultForm {
    @NotBlank(message = "Enter the test result.")
    @Size(max = 5000, message = "Result must not exceed 5000 characters.")
    private String testResult;

    @Size(max = 5000, message = "Notes must not exceed 5000 characters.")
    private String resultNotes;

    @Size(max = 500, message = "Change reason must not exceed 500 characters.")
    private String changeReason;

    public String getTestResult() { return testResult; }
    public void setTestResult(String v) { this.testResult = v; }
    public String getResultNotes() { return resultNotes; }
    public void setResultNotes(String v) { this.resultNotes = v; }
    public String getChangeReason() { return changeReason; }
    public void setChangeReason(String v) { this.changeReason = v; }
}
