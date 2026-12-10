package com.clinic.management.receptionist.workspace.dto;

import jakarta.validation.constraints.*;

public class DoctorForm {
    @NotBlank(message = "Full name is required.")
    @Size(max = 150, message = "Full name must not exceed 150 characters.")
    private String fullName;

    @NotBlank(message = "Phone number is required.")
    @Pattern(regexp = "^[0-9+\\-\\s]{7,20}$", message = "Enter a valid phone number (7-20 digits, + or -).")
    private String phone;

    @Size(max = 100, message = "Specialisation must not exceed 100 characters.")
    private String specialisation;

    @NotBlank(message = "Qualification is required.")
    @Size(max = 255, message = "Qualification must not exceed 255 characters.")
    private String qualification;

    @NotNull(message = "Select a clinic branch.")
    @Positive(message = "Select a clinic branch.")
    private Long branchId;

    public String getFullName() { return fullName; }
    public void setFullName(String v) { this.fullName = v; }
    public String getPhone() { return phone; }
    public void setPhone(String v) { this.phone = v; }
    public String getSpecialisation() { return specialisation; }
    public void setSpecialisation(String v) { this.specialisation = v; }
    public String getQualification() { return qualification; }
    public void setQualification(String v) { this.qualification = v; }
    public Long getBranchId() { return branchId; }
    public void setBranchId(Long v) { this.branchId = v; }
}
