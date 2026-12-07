
package com.clinic.management.medication.repository;

import com.clinic.management.medication.entity.Medication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MedicationRepository extends JpaRepository<Medication, Long> {

    List<Medication> findAllByActiveTrueOrderByMedicationNameAsc();

    List<Medication> findByMedicationNameContainingIgnoreCaseAndActiveTrue(
            String medicationName
    );

    boolean existsByMedicationNameIgnoreCase(String medicationName);

    boolean existsByMedicationNameIgnoreCaseAndUnitIgnoreCase(
            String medicationName,
            String unit
    );

    boolean existsByMedicationNameIgnoreCaseAndUnitIgnoreCaseAndMedicationIdNot(
            String medicationName,
            String unit,
            Long medicationId
    );

    Optional<Medication> findByMedicationIdAndActiveTrue(Long medicationId);
}
