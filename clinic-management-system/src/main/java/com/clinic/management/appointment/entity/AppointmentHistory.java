package com.clinic.management.appointment.entity;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.common.enums.AppointmentHistoryAction;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.common.enums.AppointmentVisitType;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "appointment_history")
public class AppointmentHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "appointment_history_id")
    private Long appointmentHistoryId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", nullable = false)
    private Appointment appointment;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_type", nullable = false, length = 30)
    private AppointmentHistoryAction actionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "old_visit_type", length = 20)
    private AppointmentVisitType oldVisitType;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_visit_type", length = 20)
    private AppointmentVisitType newVisitType;

    @Column(name = "old_appointment_date")
    private LocalDate oldAppointmentDate;

    @Column(name = "old_start_time")
    private LocalTime oldStartTime;

    @Column(name = "new_appointment_date")
    private LocalDate newAppointmentDate;

    @Column(name = "new_start_time")
    private LocalTime newStartTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "old_status", length = 30)
    private AppointmentStatus oldStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", length = 30)
    private AppointmentStatus newStatus;

    @Column(name = "reason", length = 500)
    private String reason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "changed_by_account_id", nullable = false)
    private UserAccount changedByAccount;

    @Column(name = "changed_at", nullable = false,
            insertable = false, updatable = false)
    private LocalDateTime changedAt;

    protected AppointmentHistory() {
    }

    public Long getAppointmentHistoryId() {
        return appointmentHistoryId;
    }

    public Appointment getAppointment() {
        return appointment;
    }

    public void setAppointment(Appointment appointment) {
        this.appointment = appointment;
    }

    public AppointmentHistoryAction getActionType() {
        return actionType;
    }

    public void setActionType(AppointmentHistoryAction actionType) {
        this.actionType = actionType;
    }

    public AppointmentVisitType getOldVisitType() {
        return oldVisitType;
    }

    public void setOldVisitType(AppointmentVisitType oldVisitType) {
        this.oldVisitType = oldVisitType;
    }

    public AppointmentVisitType getNewVisitType() {
        return newVisitType;
    }

    public void setNewVisitType(AppointmentVisitType newVisitType) {
        this.newVisitType = newVisitType;
    }

    public LocalDate getOldAppointmentDate() {
        return oldAppointmentDate;
    }

    public void setOldAppointmentDate(LocalDate oldAppointmentDate) {
        this.oldAppointmentDate = oldAppointmentDate;
    }

    public LocalTime getOldStartTime() {
        return oldStartTime;
    }

    public void setOldStartTime(LocalTime oldStartTime) {
        this.oldStartTime = oldStartTime;
    }

    public LocalDate getNewAppointmentDate() {
        return newAppointmentDate;
    }

    public void setNewAppointmentDate(LocalDate newAppointmentDate) {
        this.newAppointmentDate = newAppointmentDate;
    }

    public LocalTime getNewStartTime() {
        return newStartTime;
    }

    public void setNewStartTime(LocalTime newStartTime) {
        this.newStartTime = newStartTime;
    }

    public AppointmentStatus getOldStatus() {
        return oldStatus;
    }

    public void setOldStatus(AppointmentStatus oldStatus) {
        this.oldStatus = oldStatus;
    }

    public AppointmentStatus getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(AppointmentStatus newStatus) {
        this.newStatus = newStatus;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public UserAccount getChangedByAccount() {
        return changedByAccount;
    }

    public void setChangedByAccount(UserAccount changedByAccount) {
        this.changedByAccount = changedByAccount;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }
}