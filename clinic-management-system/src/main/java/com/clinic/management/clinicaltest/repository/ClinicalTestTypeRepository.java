package com.clinic.management.clinicaltest.repository;

import com.clinic.management.branch.entity.Branch;
import com.clinic.management.clinicaltest.entity.ClinicalTestType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClinicalTestTypeRepository
        extends JpaRepository<ClinicalTestType, Long> {

    List<ClinicalTestType> findAllByBranchAndActiveTrue(Branch branch);

    List<ClinicalTestType> findAllByBranchBranchIdOrderByTestNameAsc(Long branchId);

    Optional<ClinicalTestType> findByClinicalTestTypeIdAndBranch(
            Long clinicalTestTypeId,
            Branch branch
    );

    boolean existsByBranchAndTestNameIgnoreCase(
            Branch branch,
            String testName
    );

    boolean existsByBranchAndTestNameIgnoreCaseAndClinicalTestTypeIdNot(
            Branch branch,
            String testName,
            Long clinicalTestTypeId
    );
}
