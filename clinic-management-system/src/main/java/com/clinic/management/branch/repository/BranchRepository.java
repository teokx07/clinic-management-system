
package com.clinic.management.branch.repository;

import com.clinic.management.branch.entity.Branch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BranchRepository extends JpaRepository<Branch, Long> {

    Optional<Branch> findByEmail(String email);

    boolean existsByEmail(String email);

    List<Branch> findAllByCity(String city);

    boolean existsByBranchNameIgnoreCaseAndCityIgnoreCase(
            String branchName,
            String city
    );

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndBranchIdNot(
            String email,
            Long branchId
    );
}
