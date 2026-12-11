package com.clinic.management.receptionist.workspace.dto;

import com.clinic.management.common.enums.AppointmentVisitType;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.time.LocalTime;

public class RescheduleForm {
    @NotNull(message = "Appointment ID is required.")
    @Positive(message = "Appointment ID must be a positive number.")
    private Long appointmentId;

    @NotNull(message = "Proposed date is required.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate proposedDate;

    @NotNull(message = "Proposed time is required.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime proposedTime;

    @NotNull(message = "Visit type is required.")
    private AppointmentVisitType visitType;

    @NotBlank(message = "Reason for rescheduling is required.")
    @Size(max = 255, message = "Reason must not exceed 255 characters.")
    private String reason;

    public Long getAppointmentId() { return appointmentId; }
    public void setAppointmentId(Long v) { this.appointmentId = v; }
    public LocalDate getProposedDate() { return proposedDate; }
    public void setProposedDate(LocalDate v) { this.proposedDate = v; }
    public LocalTime getProposedTime() { return proposedTime; }
    public void setProposedTime(LocalTime v) { this.proposedTime = v; }
    public AppointmentVisitType getVisitType() { return visitType; }
    public void setVisitType(AppointmentVisitType v) { this.visitType = v; }
    public String getReason() { return reason; }
    public void setReason(String v) { this.reason = v; }
}
