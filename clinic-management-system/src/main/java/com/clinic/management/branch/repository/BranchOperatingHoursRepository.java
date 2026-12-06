
package com.clinic.management.branch.repository;

import com.clinic.management.branch.entity.Branch;
import com.clinic.management.branch.entity.BranchOperatingHours;
import com.clinic.management.common.enums.ClinicDayOfWeek;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BranchOperatingHoursRepository
        extends JpaRepository<BranchOperatingHours, Long> {

    List<BranchOperatingHours> findAllByBranch(Branch branch);

    Optional<BranchOperatingHours> findByBranchAndDayOfWeek(
            Branch branch,
            ClinicDayOfWeek dayOfWeek
    );
}
