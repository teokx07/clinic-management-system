package com.clinic.management.receptionist.workspace.integration;

import java.time.LocalDate;
import java.time.LocalTime;

/** One appointment that would fall outside new branch operating hours. */
public record AffectedAppointment(Long appointmentId, LocalDate date, LocalTime time,
                                  String patientName, String doctorName) {
}
