package com.clinic.management.receptionist.workspace.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class BranchForm {

    @NotNull(message = "Consultation fee is required.")
    @DecimalMin(value = "0.00", message = "Consultation fee cannot be negative.")
    @DecimalMax(value = "99999999.99", message = "Consultation fee is too large.")
    @Digits(integer = 8, fraction = 2, message = "Consultation fee may have at most 2 decimal places.")
    private BigDecimal consultationFee;


    @NotBlank(message = "Branch name is required.")
    @Size(max = 100, message = "Branch name must not exceed 100 characters.")
    private String branchName;

    @NotBlank(message = "Phone number is required.")
    @Pattern(regexp = "^(\\+?60|0)\\d{8,10}$",
            message = "Enter a valid Malaysian phone number, digits only (e.g. 0345678901).")
    private String phone;

    @NotBlank(message = "Email is required.")
    @Size(max = 254, message = "Email must not exceed 254 characters.")
    @Pattern(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", message = "Enter a valid email address.")
    private String email;

    @NotBlank(message = "Address is required.")
    @Size(max = 255, message = "Address must not exceed 255 characters.")
    private String address;

    @NotBlank(message = "City is required.")
    @Size(max = 100, message = "City must not exceed 100 characters.")
    private String city;

    @NotBlank(message = "State is required.")
    private String state;

    @NotBlank(message = "Postcode is required.")
    @Pattern(regexp = "^\\d{5}$", message = "Postcode must be exactly 5 digits.")
    private String postcode;

    public BigDecimal getConsultationFee() { return consultationFee; }
    public void setConsultationFee(BigDecimal consultationFee) { this.consultationFee = consultationFee; }
    public String getBranchName() { return branchName; }
    public void setBranchName(String branchName) { this.branchName = branchName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public String getPostcode() { return postcode; }
    public void setPostcode(String postcode) { this.postcode = postcode; }
}
