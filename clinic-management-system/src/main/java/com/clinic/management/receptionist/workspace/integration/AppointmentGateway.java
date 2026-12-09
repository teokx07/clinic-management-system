package com.clinic.management.receptionist.workspace.integration;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

/**
 * INTEGRATION POINT 3 (Member 1 - Appointment Management).
 * When operating hours change, the branch module asks which upcoming appointments
 * (status PENDING / CONFIRMED) at this branch on this weekday would no longer fit.
 * Implemented by {@link AppointmentHoursGateway} (queries the appointments table).
 */
public interface AppointmentGateway {

    List<AffectedAppointment> findAffectedByHoursChange(Long branchId, DayOfWeek day,
                                                        LocalTime newOpening, LocalTime newClosing,
                                                        boolean closed);
}
