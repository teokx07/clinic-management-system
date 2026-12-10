package com.clinic.management.receptionist.workspace.dto;

/** Small id + name pair for branch drop-down lists (the id is the real branches.branch_id). */
public final class BranchOption {

    private final Long id;
    private final String branchName;

    public BranchOption(Long id, String branchName) {
        this.id = id;
        this.branchName = branchName;
    }

    public Long id() { return id; }
    public String branchName() { return branchName; }

    public Long getId() { return id; }
    public String getBranchName() { return branchName; }
}
