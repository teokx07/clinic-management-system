package com.clinic.management.receptionist.workspace.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** RESCHEDULE_REQUESTS (report 2.3.3.9). Exactly one of requestedByPatientId / requestedByReceptionistId is set. */
@Entity
@Table(name = "rcpt_reschedule_requests")
public class RescheduleRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "appointment_id", nullable = false)
    private Long appointmentId;

    @Column(name = "requested_by_patient_id")
    private Long requestedByPatientId;

    @Column(name = "requested_by_receptionist_id")
    private Long requestedByReceptionistId;

    @Column(name = "reviewed_by_doctor_id")
    private Long reviewedByDoctorId;

    @Column(name = "proposed_date", nullable = false)
    private LocalDate proposedDate;

    @Column(name = "proposed_time", nullable = false)
    private LocalTime proposedTime;

    @Column(name = "reason", length = 255)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private RescheduleStatus status;

    @Column(name = "decision_note", columnDefinition = "TEXT")
    private String decisionNote;

    @Column(name = "requested_at", nullable = false)
    private LocalDateTime requestedAt;

    @Column(name = "reservation_expires_at")
    private LocalDateTime reservationExpiresAt;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getAppointmentId() { return appointmentId; }
    public void setAppointmentId(Long appointmentId) { this.appointmentId = appointmentId; }
    public Long getRequestedByPatientId() { return requestedByPatientId; }
    public void setRequestedByPatientId(Long requestedByPatientId) { this.requestedByPatientId = requestedByPatientId; }
    public Long getRequestedByReceptionistId() { return requestedByReceptionistId; }
    public void setRequestedByReceptionistId(Long requestedByReceptionistId) { this.requestedByReceptionistId = requestedByReceptionistId; }
    public Long getReviewedByDoctorId() { return reviewedByDoctorId; }
    public void setReviewedByDoctorId(Long reviewedByDoctorId) { this.reviewedByDoctorId = reviewedByDoctorId; }
    public LocalDate getProposedDate() { return proposedDate; }
    public void setProposedDate(LocalDate proposedDate) { this.proposedDate = proposedDate; }
    public LocalTime getProposedTime() { return proposedTime; }
    public void setProposedTime(LocalTime proposedTime) { this.proposedTime = proposedTime; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public RescheduleStatus getStatus() { return status; }
    public void setStatus(RescheduleStatus status) { this.status = status; }
    public String getDecisionNote() { return decisionNote; }
    public void setDecisionNote(String decisionNote) { this.decisionNote = decisionNote; }
    public LocalDateTime getRequestedAt() { return requestedAt; }
    public void setRequestedAt(LocalDateTime requestedAt) { this.requestedAt = requestedAt; }
    public LocalDateTime getReservationExpiresAt() { return reservationExpiresAt; }
    public void setReservationExpiresAt(LocalDateTime reservationExpiresAt) { this.reservationExpiresAt = reservationExpiresAt; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; }
}
