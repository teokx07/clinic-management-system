package com.clinic.management.receptionist.workspace.dto;

import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.clinicaltest.entity.OrderedTest;
import com.clinic.management.receptionist.workspace.entity.RescheduleRequest;

/** Read-only view objects (entity + names to display). */
public final class ReceptionViews {

    private ReceptionViews() {
    }

    public record AppointmentRow(Appointment appointment, String patientName, String doctorName, String branchName) {
    }

    public record RescheduleRow(RescheduleRequest request, Appointment appointment, String patientName,
                                String doctorName) {
    }

    public record TestRow(OrderedTest test, String testName) {
    }
}
