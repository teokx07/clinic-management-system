
package com.clinic.management.clinicaltest.entity;

import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.common.enums.ClinicalTestStatus;
import com.clinic.management.doctor.entity.Doctor;
import com.clinic.management.medicalrecord.entity.MedicalRecord;
import com.clinic.management.receptionist.entity.Receptionist;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "ordered_tests")
public class OrderedTest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ordered_test_id")
    private Long orderedTestId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medical_record_id", nullable = false)
    private MedicalRecord medicalRecord;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", nullable = false)
    private Appointment appointment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "clinical_test_type_id", nullable = false)
    private ClinicalTestType clinicalTestType;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ordered_by_doctor_id", nullable = false)
    private Doctor orderedByDoctor;

    @Enumerated(EnumType.STRING)
    @Column(name = "test_status", nullable = false, length = 20)
    private ClinicalTestStatus testStatus = ClinicalTestStatus.PENDING;

    @Column(name = "result_value", columnDefinition = "TEXT")
    private String resultValue;

    @Column(name = "result_notes", columnDefinition = "TEXT")
    private String resultNotes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recorded_by_receptionist_id")
    private Receptionist recordedByReceptionist;

    @Column(name = "recorded_at")
    private LocalDateTime recordedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_doctor_id")
    private Doctor reviewedByDoctor;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "created_at", nullable = false,
            insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false,
            insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    protected OrderedTest() {
    }

    public Long getOrderedTestId() {
        return orderedTestId;
    }

    public MedicalRecord getMedicalRecord() {
        return medicalRecord;
    }

    public void setMedicalRecord(MedicalRecord medicalRecord) {
        this.medicalRecord = medicalRecord;
    }

    public Appointment getAppointment() {
        return appointment;
    }

    public void setAppointment(Appointment appointment) {
        this.appointment = appointment;
    }

    public Branch getBranch() {
        return branch;
    }

    public void setBranch(Branch branch) {
        this.branch = branch;
    }

    public ClinicalTestType getClinicalTestType() {
        return clinicalTestType;
    }

    public void setClinicalTestType(ClinicalTestType clinicalTestType) {
        this.clinicalTestType = clinicalTestType;
    }

    public Doctor getOrderedByDoctor() {
        return orderedByDoctor;
    }

    public void setOrderedByDoctor(Doctor orderedByDoctor) {
        this.orderedByDoctor = orderedByDoctor;
    }

    public ClinicalTestStatus getTestStatus() {
        return testStatus;
    }

    public void setTestStatus(ClinicalTestStatus testStatus) {
        this.testStatus = testStatus;
    }

    public String getResultValue() {
        return resultValue;
    }

    public void setResultValue(String resultValue) {
        this.resultValue = resultValue;
    }

    public String getResultNotes() {
        return resultNotes;
    }

    public void setResultNotes(String resultNotes) {
        this.resultNotes = resultNotes;
    }

    public Receptionist getRecordedByReceptionist() {
        return recordedByReceptionist;
    }

    public void setRecordedByReceptionist(Receptionist recordedByReceptionist) {
        this.recordedByReceptionist = recordedByReceptionist;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(LocalDateTime recordedAt) {
        this.recordedAt = recordedAt;
    }

    public Doctor getReviewedByDoctor() {
        return reviewedByDoctor;
    }

    public void setReviewedByDoctor(Doctor reviewedByDoctor) {
        this.reviewedByDoctor = reviewedByDoctor;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
