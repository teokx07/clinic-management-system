package com.clinic.management.receptionist.workspace.dto;

import com.clinic.management.receptionist.workspace.entity.AppointmentType;
import com.clinic.management.receptionist.workspace.entity.VisitType;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.time.LocalTime;

public class AppointmentForm {
    @NotNull(message = "Patient ID is required.")
    @Positive(message = "Patient ID must be a positive number.")
    private Long patientId;

    @NotNull(message = "Select a doctor.")
    @Positive(message = "Select a doctor.")
    private Long doctorId;

    /** Not entered by the user: the service copies the doctor's branch. */
    private Long branchId;

    @NotNull(message = "Select the appointment type.")
    private AppointmentType appointmentType = AppointmentType.WALK_IN;

    @NotNull(message = "Select the visit type.")
    private VisitType visitType = VisitType.STANDARD;

    @NotNull(message = "Date is required.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate appointmentDate;

    @NotNull(message = "Time is required.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime appointmentTime;

    @NotBlank(message = "Reason for visit is required.")
    @Size(max = 255, message = "Reason must not exceed 255 characters.")
    private String reason;

    public Long getPatientId() { return patientId; }
    public void setPatientId(Long v) { this.patientId = v; }
    public Long getDoctorId() { return doctorId; }
    public void setDoctorId(Long v) { this.doctorId = v; }
    public Long getBranchId() { return branchId; }
    public void setBranchId(Long v) { this.branchId = v; }
    public AppointmentType getAppointmentType() { return appointmentType; }
    public void setAppointmentType(AppointmentType v) { this.appointmentType = v; }
    public VisitType getVisitType() { return visitType; }
    public void setVisitType(VisitType v) { this.visitType = v; }
    public LocalDate getAppointmentDate() { return appointmentDate; }
    public void setAppointmentDate(LocalDate v) { this.appointmentDate = v; }
    public LocalTime getAppointmentTime() { return appointmentTime; }
    public void setAppointmentTime(LocalTime v) { this.appointmentTime = v; }
    public String getReason() { return reason; }
    public void setReason(String v) { this.reason = v; }
}
