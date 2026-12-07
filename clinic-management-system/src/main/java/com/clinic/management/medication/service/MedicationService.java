package com.clinic.management.medication.service;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.medication.dto.MedicationRequest;
import com.clinic.management.medication.dto.MedicationResponse;
import com.clinic.management.medication.entity.Medication;
import com.clinic.management.medication.repository.MedicationRepository;
import com.clinic.management.receptionist.entity.Receptionist;
import com.clinic.management.receptionist.repository.ReceptionistRepository;
import com.clinic.management.doctor.repository.DoctorRepository;
import com.clinic.management.doctor.entity.Doctor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
public class MedicationService {

    private final MedicationRepository medicationRepository;
    private final ReceptionistRepository receptionistRepository;
    private final DoctorRepository doctorRepository;

    public MedicationService(
            MedicationRepository medicationRepository,
            ReceptionistRepository receptionistRepository,
            DoctorRepository doctorRepository
    ) {
        this.medicationRepository = medicationRepository;
        this.receptionistRepository = receptionistRepository;
        this.doctorRepository = doctorRepository;
    }

    @Transactional(readOnly = true)
    public List<MedicationResponse> getActiveMedications(UserAccount actor) {
        requireReceptionist(actor);
        return medicationRepository.findAllByActiveTrueOrderByMedicationNameAsc()
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<MedicationResponse> getActiveMedicationsForDoctor(UserAccount actor) {
        if (actor == null || !actor.isActive() || actor.getRole() != UserRole.DOCTOR) {
            throw new IllegalStateException("An active Doctor account is required.");
        }
        doctorRepository.findByUserAccountUserAccountId(actor.getUserAccountId())
                .filter(Doctor::isActive)
                .orElseThrow(() -> new IllegalStateException(
                        "Active Doctor profile not found."
                ));
        return medicationRepository.findAllByActiveTrueOrderByMedicationNameAsc()
                .stream().map(this::toResponse).toList();
    }

    public MedicationResponse createMedication(
            MedicationRequest request,
            UserAccount actor
    ) {
        requireReceptionist(actor);
        validateRequest(request);
        if (medicationRepository.existsByMedicationNameIgnoreCaseAndUnitIgnoreCase(
                request.medicationName().trim(), request.unit().trim()
        )) {
            throw new IllegalArgumentException("A medication with this name and unit already exists.");
        }

        Medication medication = new Medication();
        applyRequest(medication, request);
        medication.setActive(true);
        return toResponse(medicationRepository.save(medication));
    }

    public MedicationResponse updateMedication(
            Long medicationId,
            MedicationRequest request,
            UserAccount actor
    ) {
        requireReceptionist(actor);
        validateRequest(request);
        Medication medication = medicationRepository.findById(medicationId)
                .orElseThrow(() -> new IllegalArgumentException("Medication not found."));
        if (medicationRepository.existsByMedicationNameIgnoreCaseAndUnitIgnoreCaseAndMedicationIdNot(
                request.medicationName().trim(), request.unit().trim(), medicationId
        )) {
            throw new IllegalArgumentException(
                    "A medication with this name and unit already exists."
            );
        }
        medication.setMedicationName(request.medicationName().trim());
        medication.setDescription(normalize(request.description()));
        medication.setUnit(request.unit().trim());
        medication.setStandardPrice(request.standardPrice());
        return toResponse(medicationRepository.save(medication));
    }

    public MedicationResponse setMedicationActive(
            Long medicationId,
            boolean active,
            UserAccount actor
    ) {
        requireReceptionist(actor);
        Medication medication = medicationRepository.findById(medicationId)
                .orElseThrow(() -> new IllegalArgumentException("Medication not found."));
        medication.setActive(active);
        return toResponse(medicationRepository.save(medication));
    }

    private Receptionist requireReceptionist(UserAccount actor) {
        if (actor == null || !actor.isActive() || actor.getRole() != UserRole.RECEPTIONIST) {
            throw new IllegalStateException("An active Receptionist account is required.");
        }
        Receptionist receptionist = receptionistRepository
                .findByUserAccountUserAccountId(actor.getUserAccountId())
                .filter(Receptionist::isActive)
                .orElseThrow(() -> new IllegalStateException(
                        "Active Receptionist profile not found."
                ));
        if (receptionist.getBranch() == null || !receptionist.getBranch().isActive()) {
            throw new IllegalStateException("Receptionist branch is unavailable.");
        }
        return receptionist;
    }

    private void validateRequest(MedicationRequest request) {
        if (request == null || request.medicationName() == null
                || request.medicationName().isBlank()
                || request.unit() == null || request.unit().isBlank()
                || request.standardPrice() == null
                || request.standardPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Valid medication information is required.");
        }
    }

    private void applyRequest(Medication medication, MedicationRequest request) {
        medication.setMedicationName(request.medicationName().trim());
        medication.setDescription(normalize(request.description()));
        medication.setUnit(request.unit().trim());
        medication.setStandardPrice(request.standardPrice());
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private MedicationResponse toResponse(Medication medication) {
        return new MedicationResponse(
                medication.getMedicationId(), medication.getMedicationName(),
                medication.getDescription(), medication.getUnit(),
                medication.getStandardPrice(), medication.isActive()
        );
    }
}
