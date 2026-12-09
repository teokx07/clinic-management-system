package com.clinic.management.receptionist.workspace.dto;

import com.clinic.management.receptionist.workspace.entity.RcptAppointment;
import com.clinic.management.receptionist.workspace.entity.RescheduleRequest;

/** Read-only view objects (entity + names to display). */
public final class ReceptionViews {

    private ReceptionViews() {
    }

    public record AppointmentRow(RcptAppointment appointment, String patientName, String doctorName, String branchName) {
    }

    public record RescheduleRow(RescheduleRequest request, RcptAppointment appointment, String patientName,
                                String doctorName) {
    }

    public record TestRow(com.clinic.management.receptionist.workspace.entity.MedicalRecordTest test, String testName) {
    }
}
