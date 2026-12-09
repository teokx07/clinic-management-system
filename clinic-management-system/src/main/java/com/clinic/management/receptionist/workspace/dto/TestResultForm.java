package com.clinic.management.receptionist.workspace.dto;

import jakarta.validation.constraints.*;

public class TestResultForm {
    @NotBlank(message = "Enter the test result.")
    @Size(max = 5000, message = "Result must not exceed 5000 characters.")
    private String testResult;

    public String getTestResult() { return testResult; }
    public void setTestResult(String v) { this.testResult = v; }
}
