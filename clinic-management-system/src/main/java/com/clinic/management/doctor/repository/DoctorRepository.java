
package com.clinic.management.doctor.repository;

import com.clinic.management.branch.entity.Branch;
import com.clinic.management.doctor.entity.Doctor;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    Optional<Doctor> findByUserAccountUserAccountId(Long userAccountId);

    List<Doctor> findAllByBranchAndActiveTrue(Branch branch);

    Optional<Doctor> findByDoctorIdAndBranchAndActiveTrue(
            Long doctorId,
            Branch branch
    );

    List<Doctor> findByFullNameContainingIgnoreCaseAndActiveTrue(
            String fullName
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Doctor d WHERE d.doctorId = :doctorId")
    Optional<Doctor> findByIdForUpdate(
            @Param("doctorId") Long doctorId
    );
}
