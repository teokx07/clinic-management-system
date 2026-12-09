package com.clinic.management.receptionist.workspace.dto;

import java.time.LocalDate;

/** Read-only view of one row of the shared `patients` table (receptionist side). */
public record PatientInfo(Long id, String fullName, String email, String phone, LocalDate dateOfBirth, String gender,
                          String address) {
}
