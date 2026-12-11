package com.clinic.management.receptionist.workspace.dto;

import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.clinicaltest.entity.OrderedTest;
import com.clinic.management.appointment.entity.AppointmentHistory;

/** Read-only view objects (entity + names to display). */
public final class ReceptionViews {

    private ReceptionViews() {
    }

    public record AppointmentRow(Appointment appointment, String patientName, String doctorName, String branchName) {
    }

    /** One reschedule that has been done (a RESCHEDULED row of the team's appointment history). */
    public record RescheduleRow(AppointmentHistory history, Appointment appointment, String patientName,
                                String doctorName) {
    }

    public record TestRow(OrderedTest test, String testName) {
    }
}
