
package com.clinic.management.account.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class EmailChangeRequest {

    @NotBlank(message = "New email address is required.")
    @Email(message = "Please provide a valid email address.")
    @Size(max = 254, message = "Email address cannot exceed 254 characters.")
    private String newEmail;

    public String getNewEmail() {
        return newEmail;
    }

    public void setNewEmail(String newEmail) {
        this.newEmail = newEmail;
    }
}
