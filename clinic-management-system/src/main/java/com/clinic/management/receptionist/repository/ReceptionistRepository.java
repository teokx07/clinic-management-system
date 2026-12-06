
package com.clinic.management.receptionist.repository;

import com.clinic.management.branch.entity.Branch;
import com.clinic.management.receptionist.entity.Receptionist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReceptionistRepository
        extends JpaRepository<Receptionist, Long> {

    Optional<Receptionist> findByUserAccountUserAccountId(Long userAccountId);

    List<Receptionist> findAllByBranchAndActiveTrue(Branch branch);

    Optional<Receptionist> findByReceptionistIdAndBranchAndActiveTrue(
            Long receptionistId,
            Branch branch
    );
}
