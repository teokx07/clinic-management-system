
package com.clinic.management.patient.repository;

import com.clinic.management.patient.entity.Patient;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {

    Optional<Patient> findByEmailIgnoreCase(String email);

    Optional<Patient> findByUserAccountUserAccountId(Long userAccountId);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPendingEmailIgnoreCase(String pendingEmail);

    List<Patient> findByFullNameContainingIgnoreCase(String fullName);

    List<Patient> findAllByFullNameContainingIgnoreCaseAndActiveTrue(
            String fullName
    );

    List<Patient> findAllByActiveTrue();

    boolean existsByPhone(String phone);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT patient
            FROM Patient patient
            WHERE patient.patientId = :patientId
            """)
    Optional<Patient> findByIdForUpdate(
            @Param("patientId") Long patientId
    );
}
