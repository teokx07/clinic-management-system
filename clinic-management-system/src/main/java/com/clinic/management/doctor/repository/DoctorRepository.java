
package com.clinic.management.doctor.repository;

import com.clinic.management.branch.entity.Branch;
import com.clinic.management.doctor.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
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

    @Query(value = """
            SELECT *
            FROM doctors
            WHERE doctor_id = :doctorId
            FOR UPDATE
            """, nativeQuery = true)
    Optional<Doctor> findByIdForUpdate(
            @Param("doctorId") Long doctorId
    );
}
