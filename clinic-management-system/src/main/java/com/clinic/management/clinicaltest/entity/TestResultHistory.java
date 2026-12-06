package com.clinic.management.clinicaltest.entity;

import com.clinic.management.branch.entity.Branch;
import com.clinic.management.common.enums.ClinicalTestStatus;
import com.clinic.management.doctor.entity.Doctor;
import com.clinic.management.receptionist.entity.Receptionist;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "test_result_history")
public class TestResultHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "test_result_history_id")
    private Long testResultHistoryId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ordered_test_id", nullable = false)
    private OrderedTest orderedTest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Column(name = "previous_result_value", nullable = false, columnDefinition = "TEXT")
    private String previousResultValue;

    @Column(name = "previous_result_notes", columnDefinition = "TEXT")
    private String previousResultNotes;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_test_status", nullable = false, length = 20)
    private ClinicalTestStatus previousTestStatus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "previous_recorded_by_receptionist_id")
    private Receptionist previousRecordedByReceptionist;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "previous_reviewed_by_doctor_id")
    private Doctor previousReviewedByDoctor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "changed_by_receptionist_id", nullable = false)
    private Receptionist changedByReceptionist;

    @Column(name = "change_reason", nullable = false, length = 500)
    private String changeReason;

    @Column(name = "previous_recorded_at")
    private LocalDateTime previousRecordedAt;

    @Column(name = "previous_reviewed_at")
    private LocalDateTime previousReviewedAt;

    @Column(name = "changed_at", nullable = false,
            insertable = false, updatable = false)
    private LocalDateTime changedAt;

    protected TestResultHistory() {
    }

    public Long getTestResultHistoryId() {
        return testResultHistoryId;
    }

    public OrderedTest getOrderedTest() {
        return orderedTest;
    }

    public void setOrderedTest(OrderedTest orderedTest) {
        this.orderedTest = orderedTest;
    }

    public Branch getBranch() {
        return branch;
    }

    public void setBranch(Branch branch) {
        this.branch = branch;
    }

    public String getPreviousResultValue() {
        return previousResultValue;
    }

    public void setPreviousResultValue(String previousResultValue) {
        this.previousResultValue = previousResultValue;
    }

    public String getPreviousResultNotes() {
        return previousResultNotes;
    }

    public void setPreviousResultNotes(String previousResultNotes) {
        this.previousResultNotes = previousResultNotes;
    }

    public ClinicalTestStatus getPreviousTestStatus() {
        return previousTestStatus;
    }

    public void setPreviousTestStatus(ClinicalTestStatus previousTestStatus) {
        this.previousTestStatus = previousTestStatus;
    }

    public Receptionist getPreviousRecordedByReceptionist() {
        return previousRecordedByReceptionist;
    }

    public void setPreviousRecordedByReceptionist(Receptionist receptionist) {
        this.previousRecordedByReceptionist = receptionist;
    }

    public Doctor getPreviousReviewedByDoctor() {
        return previousReviewedByDoctor;
    }

    public void setPreviousReviewedByDoctor(Doctor doctor) {
        this.previousReviewedByDoctor = doctor;
    }

    public Receptionist getChangedByReceptionist() {
        return changedByReceptionist;
    }

    public void setChangedByReceptionist(Receptionist changedByReceptionist) {
        this.changedByReceptionist = changedByReceptionist;
    }

    public String getChangeReason() {
        return changeReason;
    }

    public void setChangeReason(String changeReason) {
        this.changeReason = changeReason;
    }

    public LocalDateTime getPreviousRecordedAt() {
        return previousRecordedAt;
    }

    public void setPreviousRecordedAt(LocalDateTime previousRecordedAt) {
        this.previousRecordedAt = previousRecordedAt;
    }

    public LocalDateTime getPreviousReviewedAt() {
        return previousReviewedAt;
    }

    public void setPreviousReviewedAt(LocalDateTime previousReviewedAt) {
        this.previousReviewedAt = previousReviewedAt;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }
}