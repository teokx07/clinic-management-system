package com.clinic.management.receptionist.workspace.repository;

import com.clinic.management.receptionist.workspace.entity.RcptBranchOperatingHours;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RcptBranchOperatingHoursRepository extends JpaRepository<RcptBranchOperatingHours, Long> {

    List<RcptBranchOperatingHours> findByBranchId(Long branchId);
}
