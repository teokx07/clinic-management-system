package com.clinic.management.receptionist.workspace.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Receptionist-only data: which branch registered a walk-in patient. The team's patients table has no branch
 * column, so this small table remembers it. Online (account) patients are shared by all branches and have no row.
 */
@Entity
@Table(name = "rcpt_walkin_patients")
public class RcptWalkInPatient {

    @Id
    @Column(name = "patient_id")
    private Long patientId;

    @Column(name = "branch_id", nullable = false)
    private Long branchId;

    public RcptWalkInPatient() {
    }

    public Long getPatientId() { return patientId; }
    public void setPatientId(Long patientId) { this.patientId = patientId; }
    public Long getBranchId() { return branchId; }
    public void setBranchId(Long branchId) { this.branchId = branchId; }
}
