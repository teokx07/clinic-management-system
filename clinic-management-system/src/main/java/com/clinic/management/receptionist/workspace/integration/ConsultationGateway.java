package com.clinic.management.receptionist.workspace.integration;

import java.util.Optional;

/**
 * INTEGRATION POINT 3b (Appointment Management).
 * "Bills should only be generated after consultation": before a bill is created, Billing asks
 * the appointment module whether the appointment exists and whether its consultation is completed.
 * 
 * (return Optional.empty() when the appointment does not exist).
 */
public interface ConsultationGateway {

    Optional<ConsultationInfo> findConsultation(Long appointmentId);
}
