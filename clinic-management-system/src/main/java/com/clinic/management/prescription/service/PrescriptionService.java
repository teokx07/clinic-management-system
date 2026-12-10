
package com.clinic.management.prescription.service;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.billing.repository.BillRepository;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.common.enums.MedicalRecordStatus;
import com.clinic.management.common.enums.MedicationDecision;
import com.clinic.management.common.enums.PrescriptionStatus;
import com.clinic.management.doctor.entity.Doctor;
import com.clinic.management.doctor.repository.DoctorRepository;
import com.clinic.management.medicalrecord.entity.MedicalRecord;
import com.clinic.management.medicalrecord.repository.MedicalRecordRepository;
import com.clinic.management.patient.entity.Patient;
import com.clinic.management.patient.repository.PatientRepository;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.medication.entity.Medication;
import com.clinic.management.medication.repository.MedicationRepository;
import com.clinic.management.notification.event.PrescriptionCreatedEvent;
import com.clinic.management.prescription.dto.*;
import com.clinic.management.prescription.entity.Prescription;
import com.clinic.management.prescription.entity.PrescriptionItem;
import com.clinic.management.prescription.repository.PrescriptionItemRepository;
import com.clinic.management.prescription.repository.DispensingRecordRepository;
import com.clinic.management.prescription.repository.PrescriptionRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class PrescriptionService {

    private final PrescriptionRepository prescriptionRepository;
    private final PrescriptionItemRepository prescriptionItemRepository;
    private final MedicationRepository medicationRepository;
    private final AppointmentRepository appointmentRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final DispensingRecordRepository dispensingRecordRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final BillRepository billRepository;

    public PrescriptionService(
            PrescriptionRepository prescriptionRepository,
            PrescriptionItemRepository prescriptionItemRepository,
            BillRepository billRepository,
            MedicationRepository medicationRepository,
            AppointmentRepository appointmentRepository,
            MedicalRecordRepository medicalRecordRepository,
            DoctorRepository doctorRepository,
            PatientRepository patientRepository,
            DispensingRecordRepository dispensingRecordRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.prescriptionRepository = prescriptionRepository;
        this.prescriptionItemRepository = prescriptionItemRepository;
        this.medicationRepository = medicationRepository;
        this.appointmentRepository = appointmentRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.dispensingRecordRepository = dispensingRecordRepository;
        this.eventPublisher = eventPublisher;
        this.billRepository = billRepository;
    }

    public List<PrescriptionResponse> getMyPrescriptions(UserAccount actor) {
        if (actor == null || !actor.isActive() || actor.getRole() != UserRole.PATIENT) {
            throw new AccessDeniedException("An active Patient account is required.");
        }

        Patient patient = patientRepository
                .findByUserAccountUserAccountId(actor.getUserAccountId())
                .filter(Patient::isActive)
                .orElseThrow(() -> new EntityNotFoundException(
                        "No active Patient profile is linked to this account."
                ));

        return prescriptionRepository
                .findAllByAppointmentPatientPatientIdAndCurrentTrueOrderByCreatedAtDesc(
                        patient.getPatientId()
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public PrescriptionResponse createPrescription(
            CreatePrescriptionRequest request,
            UserAccount actor
    ) {
        Doctor doctor = getActiveDoctor(actor);

        Appointment appointment = appointmentRepository
                .findByAppointmentIdForUpdate(request.getAppointmentId())
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Appointment not found or not assigned to this doctor"
                        )
                );

        if (!appointment.getDoctor().getDoctorId()
                .equals(doctor.getDoctorId())) {
            throw new EntityNotFoundException(
                    "Appointment not found or not assigned to this doctor"
            );
        }

        if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
            throw new IllegalStateException(
                    "A prescription can only be created for a completed appointment."
            );
        }

        MedicalRecord medicalRecord = medicalRecordRepository
                .findById(request.getMedicalRecordId())
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Medical record not found"
                        )
                );

        validateMedicalRecord(medicalRecord, appointment, doctor);
        validateAppointmentNotBilled(appointment.getAppointmentId());

        if (prescriptionRepository
                .findByAppointmentAppointmentIdAndCurrentTrue(
                        appointment.getAppointmentId()
                )
                .isPresent()) {
            throw new IllegalStateException(
                    "A current prescription already exists for this appointment"
            );
        }

        List<Prescription> previousVersions =
                prescriptionRepository
                        .findAllByAppointmentAppointmentIdOrderByVersionNumberDesc(
                                appointment.getAppointmentId()
                        );

        int nextVersion = previousVersions.stream()
                .mapToInt(Prescription::getVersionNumber)
                .max()
                .orElse(0) + 1;

        validateItems(request.getItems());

        Prescription prescription = new Prescription(
                appointment,
                medicalRecord,
                doctor,
                nextVersion,
                request.getChangeReason()
        );

        prescription = prescriptionRepository.saveAndFlush(prescription);

        savePrescriptionItems(prescription, request.getItems());

        medicalRecord.setMedicationDecision(
                MedicationDecision.PRESCRIBED
        );
        medicalRecordRepository.save(medicalRecord);

        publishPrescriptionCreatedEvent(prescription);

        return toResponse(prescription);
    }

    private void publishPrescriptionCreatedEvent(Prescription prescription) {
        Patient patient = prescription.getAppointment().getPatient();

        if (!patient.isEmailNotificationsEnabled()) {
            return;
        }

        eventPublisher.publishEvent(
                new PrescriptionCreatedEvent(
                        patient.getEmail(),
                        patient.getFullName(),
                        prescription.getDoctor().getFullName(),
                        prescription.getAppointment().getBranch().getBranchName(),
                        prescription.getCreatedAt(),
                        prescription.getVersionNumber()
                )
        );
    }

    public PrescriptionResponse amendPrescription(
            Long prescriptionId,
            AmendPrescriptionRequest request,
            UserAccount actor
    ) {
        Doctor doctor = getActiveDoctor(actor);

        Prescription previousPrescription = getPrescriptionForDoctor(
                prescriptionId,
                doctor
        );

        Appointment appointment = appointmentRepository
                .findByAppointmentIdForUpdate(
                        previousPrescription.getAppointment().getAppointmentId()
                )
                .orElseThrow(() ->
                        new EntityNotFoundException("Appointment not found")
                );

        if (!appointment.getDoctor().getDoctorId()
                .equals(doctor.getDoctorId())) {
            throw new EntityNotFoundException(
                    "Appointment not found or not assigned to this doctor"
            );
        }

        validateAppointmentNotBilled(
                previousPrescription.getAppointment().getAppointmentId()
        );

        if (!previousPrescription.isCurrent()
                || previousPrescription.getPrescriptionStatus()
                != PrescriptionStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only the current active prescription can be amended"
            );
        }

        validateMedicalRecord(
                previousPrescription.getMedicalRecord(),
                previousPrescription.getAppointment(),
                doctor
        );

        boolean hasDispensedItems = prescriptionItemRepository
                .findAllByPrescriptionPrescriptionId(previousPrescription.getPrescriptionId())
                .stream()
                .anyMatch(item -> dispensingRecordRepository
                        .getTotalQuantityDispensed(item.getPrescriptionItemId()) > 0);
        if (hasDispensedItems) {
            throw new IllegalStateException(
                    "A prescription cannot be amended after medicine has been dispensed."
            );
        }

        validateItems(request.getItems());

        int nextVersion = previousPrescription.getVersionNumber() + 1;

        Prescription newPrescription = new Prescription(
                previousPrescription.getAppointment(),
                previousPrescription.getMedicalRecord(),
                doctor,
                nextVersion,
                request.getChangeReason().trim()
        );

        previousPrescription.setCurrent(false);
        prescriptionRepository.saveAndFlush(previousPrescription);

        newPrescription = prescriptionRepository.saveAndFlush(
                newPrescription
        );

        savePrescriptionItems(newPrescription, request.getItems());

        publishPrescriptionCreatedEvent(newPrescription);

        return toResponse(newPrescription);
    }

    public PrescriptionResponse cancelPrescription(
            Long prescriptionId,
            String changeReason,
            UserAccount actor
    ) {
        Doctor doctor = getActiveDoctor(actor);

        Prescription prescription = getPrescriptionForDoctor(
                prescriptionId,
                doctor
        );

        Appointment appointment = appointmentRepository
                .findByAppointmentIdForUpdate(
                        prescription.getAppointment().getAppointmentId()
                )
                .orElseThrow(() ->
                        new EntityNotFoundException("Appointment not found")
                );

        if (!appointment.getDoctor().getDoctorId()
                .equals(doctor.getDoctorId())) {
            throw new EntityNotFoundException(
                    "Appointment not found or not assigned to this doctor"
            );
        }

        validateAppointmentNotBilled(
                prescription.getAppointment().getAppointmentId()
        );

        if (!prescription.isCurrent()
                || prescription.getPrescriptionStatus()
                != PrescriptionStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only the current active prescription can be cancelled"
            );
        }

        if (changeReason == null || changeReason.isBlank()) {
            throw new IllegalArgumentException(
                    "Cancellation reason is required"
            );
        }

        if (changeReason.trim().length() > 500) {
            throw new IllegalArgumentException(
                    "Cancellation reason cannot exceed 500 characters"
            );
        }

        boolean hasDispensedItems = prescriptionItemRepository
                .findAllByPrescriptionPrescriptionId(
                        prescription.getPrescriptionId()
                )
                .stream()
                .anyMatch(item ->
                        dispensingRecordRepository.getTotalQuantityDispensed(
                                item.getPrescriptionItemId()
                        ) > 0
                );

        if (hasDispensedItems) {
            throw new IllegalStateException(
                    "A prescription cannot be cancelled after medicine has been dispensed."
            );
        }

        prescription.setPrescriptionStatus(PrescriptionStatus.CANCELLED);
        prescription.setCurrent(false);
        prescription.setChangeReason(changeReason.trim());
        prescription.setCancelledAt(LocalDateTime.now());

        prescription = prescriptionRepository.save(prescription);

        MedicalRecord medicalRecord = prescription.getMedicalRecord();

        medicalRecord.setMedicationDecision(
                MedicationDecision.PENDING
        );
        medicalRecordRepository.save(medicalRecord);

        return toResponse(prescription);
    }

    private void validateAppointmentNotBilled(Long appointmentId) {
        if (billRepository.existsByAppointmentAppointmentId(appointmentId)) {
            throw new IllegalStateException(
                    "This appointment has already been billed. Prescriptions can no longer be changed."
            );
        }
    }

    @Transactional
    public PrescriptionResponse getPrescription(
            Long prescriptionId,
            UserAccount actor
    ) {
        Doctor doctor = getActiveDoctor(actor);

        Prescription prescription = getPrescriptionForDoctor(
                prescriptionId,
                doctor
        );

        return toResponse(prescription);
    }

    public List<PrescriptionResponse> getPrescriptionHistory(
            Long appointmentId,
            UserAccount actor
    ) {
        Doctor doctor = getActiveDoctor(actor);

        appointmentRepository
                .findByAppointmentIdAndDoctor(appointmentId, doctor)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Appointment not found or not assigned to this doctor"
                        )
                );

        return prescriptionRepository
                .findAllByAppointmentAppointmentIdOrderByVersionNumberDesc(
                        appointmentId
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<PrescriptionResponse> getMyCurrentPrescriptions(
            UserAccount actor
    ) {
        Doctor doctor = getActiveDoctor(actor);

        return prescriptionRepository
                .findAllByDoctorDoctorIdAndCurrentTrueOrderByCreatedAtDesc(
                        doctor.getDoctorId()
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private Doctor getActiveDoctor(UserAccount actor) {
        if (actor == null || actor.getUserAccountId() == null) {
            throw new AccessDeniedException(
                    "Authenticated user is required"
            );
        }

        Doctor doctor = doctorRepository
                .findByUserAccountUserAccountId(
                        actor.getUserAccountId()
                )
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Doctor account not found"
                        )
                );

        if (!doctor.isActive()) {
            throw new AccessDeniedException(
                    "Inactive doctors cannot manage prescriptions"
            );
        }

        return doctor;
    }

    private Prescription getPrescriptionForDoctor(
            Long prescriptionId,
            Doctor doctor
    ) {
        Prescription prescription = prescriptionRepository
                .findById(prescriptionId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Prescription not found"
                        )
                );

        if (!prescription.getDoctor().getDoctorId()
                .equals(doctor.getDoctorId())) {
            throw new AccessDeniedException(
                    "You are not authorized to access this prescription"
            );
        }

        return prescription;
    }

    private void validateMedicalRecord(
            MedicalRecord medicalRecord,
            Appointment appointment,
            Doctor doctor
    ) {
        if (!medicalRecord.isCurrent()) {
            throw new IllegalStateException(
                    "Prescription must reference the current medical record"
            );
        }

        if (medicalRecord.getRecordStatus() != MedicalRecordStatus.FINALIZED) {
            throw new IllegalStateException(
                    "A prescription can only be created for a finalized medical record."
            );
        }

        if (!medicalRecord.getAppointment().getAppointmentId()
                .equals(appointment.getAppointmentId())) {
            throw new EntityNotFoundException(
                    "Medical record does not belong to this appointment"
            );
        }

        if (!medicalRecord.getDoctor().getDoctorId()
                .equals(doctor.getDoctorId())) {
            throw new EntityNotFoundException(
                    "Medical record does not belong to this doctor"
            );
        }
    }

    private void validateItems(
            List<PrescriptionItemRequest> items
    ) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one prescription item is required"
            );
        }

        Set<Long> medicationIds = new HashSet<>();

        for (PrescriptionItemRequest item : items) {

            if (item == null) {
                throw new IllegalArgumentException(
                        "Prescription item cannot be empty"
                );
            }

            if (item.getMedicationId() == null) {
                throw new IllegalArgumentException(
                        "Medication ID is required"
                );
            }

            if (!medicationIds.add(item.getMedicationId())) {
                throw new IllegalArgumentException(
                        "Duplicate medications are not allowed in one prescription"
                );
            }

            if (item.getDosage() == null
                    || item.getDosage().isBlank()
                    || item.getDosage().length() > 100) {
                throw new IllegalArgumentException(
                        "Valid dosage is required (maximum 100 characters)"
                );
            }

            if (item.getFrequency() == null
                    || item.getFrequency().isBlank()
                    || item.getFrequency().length() > 100) {
                throw new IllegalArgumentException(
                        "Valid frequency is required (maximum 100 characters)"
                );
            }

            if (item.getDurationDays() < 1) {
                throw new IllegalArgumentException(
                        "Duration must be at least 1 day"
                );
            }

            if (item.getPrescribedQuantity() < 1) {
                throw new IllegalArgumentException(
                        "Prescribed quantity must be at least 1"
                );
            }

            if (item.getInstructions() == null
                    || item.getInstructions().isBlank()) {
                throw new IllegalArgumentException(
                        "Prescription instructions are required"
                );
            }

            Medication medication = medicationRepository
                    .findById(item.getMedicationId())
                    .orElseThrow(() ->
                            new EntityNotFoundException(
                                    "Medication not found: "
                                            + item.getMedicationId()
                            )
                    );

            if (!medication.isActive()) {
                throw new IllegalStateException(
                        "Inactive medication cannot be prescribed: "
                                + medication.getMedicationName()
                );
            }
        }
    }

    private void savePrescriptionItems(
            Prescription prescription,
            List<PrescriptionItemRequest> requests
    ) {
        List<PrescriptionItem> items = new ArrayList<>();

        for (PrescriptionItemRequest request : requests) {

            Medication medication = medicationRepository
                    .findById(request.getMedicationId())
                    .orElseThrow(() ->
                            new EntityNotFoundException(
                                    "Medication not found"
                            )
                    );

            PrescriptionItem item = new PrescriptionItem(
                    prescription,
                    medication,
                    request.getDosage().trim(),
                    request.getFrequency().trim(),
                    request.getDurationDays(),
                    request.getPrescribedQuantity(),
                    request.getInstructions().trim()
            );

            items.add(item);
        }

        prescriptionItemRepository.saveAll(items);
    }

    private PrescriptionResponse toResponse(
            Prescription prescription
    ) {
        PrescriptionResponse response = new PrescriptionResponse();

        response.setPrescriptionId(prescription.getPrescriptionId());
        response.setAppointmentId(
                prescription.getAppointment().getAppointmentId()
        );
        response.setMedicalRecordId(
                prescription.getMedicalRecord().getMedicalRecordId()
        );
        response.setDoctorId(
                prescription.getDoctor().getDoctorId()
        );
        response.setDoctorName(
                prescription.getDoctor().getFullName()
        );
        response.setVersionNumber(prescription.getVersionNumber());
        response.setCurrent(prescription.isCurrent());
        response.setPrescriptionStatus(
                prescription.getPrescriptionStatus()
        );
        response.setChangeReason(prescription.getChangeReason());
        response.setCreatedAt(prescription.getCreatedAt());
        response.setCancelledAt(prescription.getCancelledAt());

        List<PrescriptionItemResponse> itemResponses =
                prescriptionItemRepository
                        .findAllByPrescriptionPrescriptionId(
                                prescription.getPrescriptionId()
                        )
                        .stream()
                        .map(this::toItemResponse)
                        .toList();

        response.setItems(itemResponses);

        return response;
    }

    private PrescriptionItemResponse toItemResponse(
            PrescriptionItem item
    ) {
        PrescriptionItemResponse response =
                new PrescriptionItemResponse();

        response.setPrescriptionItemId(item.getPrescriptionItemId());
        response.setMedicationId(
                item.getMedication().getMedicationId()
        );
        response.setMedicationName(
                item.getMedication().getMedicationName()
        );
        response.setMedicationUnit(
                item.getMedication().getUnit()
        );
        response.setDosage(item.getDosage());
        response.setFrequency(item.getFrequency());
        response.setDurationDays(item.getDurationDays());
        response.setPrescribedQuantity(item.getPrescribedQuantity());
        response.setInstructions(item.getInstructions());
        response.setDispensingStatus(item.getDispensingStatus());
        response.setCreatedAt(item.getCreatedAt());

        return response;
    }
}
