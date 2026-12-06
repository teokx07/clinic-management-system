
package com.clinic.management.prescription.entity;

import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.common.enums.PrescriptionStatus;
import com.clinic.management.doctor.entity.Doctor;
import com.clinic.management.medicalrecord.entity.MedicalRecord;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "prescriptions")
public class Prescription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "prescription_id")
    private Long prescriptionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", nullable = false)
    private Appointment appointment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medical_record_id", nullable = false)
    private MedicalRecord medicalRecord;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;

    @Column(name = "version_number", nullable = false)
    private int versionNumber;

    @Column(name = "is_current", nullable = false)
    private boolean current = true;

    @Column(name = "current_appointment_id",
            insertable = false, updatable = false)
    private Long currentAppointmentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "prescription_status", nullable = false, length = 20)
    private PrescriptionStatus prescriptionStatus = PrescriptionStatus.ACTIVE;

    @Column(name = "change_reason", length = 500)
    private String changeReason;

    @Column(name = "created_at", nullable = false,
            insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    protected Prescription() {
    }

    public Prescription(
            Appointment appointment,
            MedicalRecord medicalRecord,
            Doctor doctor,
            int versionNumber,
            String changeReason
    ) {
        this.appointment = appointment;
        this.medicalRecord = medicalRecord;
        this.doctor = doctor;
        this.versionNumber = versionNumber;
        this.changeReason = changeReason;
        this.current = true;
        this.prescriptionStatus = PrescriptionStatus.ACTIVE;
    }

    public Long getPrescriptionId() {
        return prescriptionId;
    }

    public Appointment getAppointment() {
        return appointment;
    }

    public void setAppointment(Appointment appointment) {
        this.appointment = appointment;
    }

    public MedicalRecord getMedicalRecord() {
        return medicalRecord;
    }

    public void setMedicalRecord(MedicalRecord medicalRecord) {
        this.medicalRecord = medicalRecord;
    }

    public Doctor getDoctor() {
        return doctor;
    }

    public void setDoctor(Doctor doctor) {
        this.doctor = doctor;
    }

    public int getVersionNumber() {
        return versionNumber;
    }

    public void setVersionNumber(int versionNumber) {
        this.versionNumber = versionNumber;
    }

    public boolean isCurrent() {
        return current;
    }

    public void setCurrent(boolean current) {
        this.current = current;
    }

    public Long getCurrentAppointmentId() {
        return currentAppointmentId;
    }

    public PrescriptionStatus getPrescriptionStatus() {
        return prescriptionStatus;
    }

    public void setPrescriptionStatus(PrescriptionStatus prescriptionStatus) {
        this.prescriptionStatus = prescriptionStatus;
    }

    public String getChangeReason() {
        return changeReason;
    }

    public void setChangeReason(String changeReason) {
        this.changeReason = changeReason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }
}
