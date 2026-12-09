package com.clinic.management.receptionist.workspace.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class DoctorForm {
    @NotBlank(message = "Full name is required.")
    @Size(max = 150, message = "Full name must not exceed 150 characters.")
    private String fullName;

    @NotBlank(message = "Phone number is required.")
    @Pattern(regexp = "^[0-9+\\-\\s]{7,20}$", message = "Enter a valid phone number (7-20 digits, + or -).")
    private String phone;

    @NotBlank(message = "Specialization is required.")
    @Size(max = 100, message = "Specialization must not exceed 100 characters.")
    private String specialization;

    @NotBlank(message = "Qualification is required.")
    @Size(max = 255, message = "Qualification must not exceed 255 characters.")
    private String qualification;

    @NotNull(message = "Consultation fee is required.")
    @DecimalMin(value = "0.00", message = "Consultation fee cannot be negative.")
    @DecimalMax(value = "99999999.99", message = "Consultation fee is too large.")
    @Digits(integer = 8, fraction = 2, message = "Consultation fee may have at most 2 decimal places.")
    private BigDecimal consultationFee;

    @NotNull(message = "Select a clinic branch.")
    @Positive(message = "Select a clinic branch.")
    private Long branchId;

    public String getFullName() { return fullName; }
    public void setFullName(String v) { this.fullName = v; }
    public String getPhone() { return phone; }
    public void setPhone(String v) { this.phone = v; }
    public String getSpecialization() { return specialization; }
    public void setSpecialization(String v) { this.specialization = v; }
    public String getQualification() { return qualification; }
    public void setQualification(String v) { this.qualification = v; }
    public BigDecimal getConsultationFee() { return consultationFee; }
    public void setConsultationFee(BigDecimal v) { this.consultationFee = v; }
    public Long getBranchId() { return branchId; }
    public void setBranchId(Long v) { this.branchId = v; }
}
