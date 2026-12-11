
package com.clinic.management.medicalrecord.service;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.appointment.entity.Appointment;
import com.clinic.management.appointment.repository.AppointmentRepository;
import com.clinic.management.appointment.service.AppointmentService;
import com.clinic.management.billing.repository.BillRepository;
import com.clinic.management.clinicaltest.repository.OrderedTestRepository;
import com.clinic.management.common.enums.AppointmentStatus;
import com.clinic.management.common.enums.ClinicalTestStatus;
import com.clinic.management.common.enums.MedicalRecordStatus;
import com.clinic.management.common.enums.MedicationDecision;
import com.clinic.management.common.enums.PrescriptionStatus;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.doctor.entity.Doctor;
import com.clinic.management.doctor.repository.DoctorRepository;
import com.clinic.management.medicalrecord.dto.AmendMedicalRecordRequest;
import com.clinic.management.medicalrecord.dto.CreateMedicalRecordRequest;
import com.clinic.management.medicalrecord.dto.MedicalRecordResponse;
import com.clinic.management.medicalrecord.dto.UpdateMedicalRecordRequest;
import com.clinic.management.medicalrecord.entity.MedicalRecord;
import com.clinic.management.medicalrecord.repository.MedicalRecordRepository;
import com.clinic.management.notification.event.MedicalRecordFinalizedEvent;
import com.clinic.management.patient.entity.Patient;
import com.clinic.management.patient.repository.PatientRepository;
import com.clinic.management.prescription.entity.Prescription;
import com.clinic.management.prescription.repository.PrescriptionRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class MedicalRecordService {

    private final MedicalRecordRepository medicalRecordRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentService appointmentService;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final OrderedTestRepository orderedTestRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final BillRepository billRepository;

    public MedicalRecordService(
            MedicalRecordRepository medicalRecordRepository,
            AppointmentRepository appointmentRepository,
            AppointmentService appointmentService,
            DoctorRepository doctorRepository,
            PatientRepository patientRepository,
            PrescriptionRepository prescriptionRepository,
            OrderedTestRepository orderedTestRepository,
            ApplicationEventPublisher eventPublisher,
            BillRepository billRepository
    ) {
        this.medicalRecordRepository = medicalRecordRepository;
        this.appointmentRepository = appointmentRepository;
        this.appointmentService = appointmentService;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.orderedTestRepository = orderedTestRepository;
        this.eventPublisher = eventPublisher;
        this.billRepository = billRepository;
    }

    @Transactional
    public MedicalRecordResponse createMedicalRecord(
            CreateMedicalRecordRequest request,
            UserAccount actor
    ) {
        Doctor doctor = getActiveDoctor(actor);

        if (request == null || request.appointmentId() == null
                || request.appointmentId() <= 0) {
            throw new IllegalArgumentException(
                    "A valid appointment ID is required."
            );
        }

        if (isBlank(request.symptoms())) {
            throw new IllegalArgumentException(
                    "Symptoms are required to save a medical record."
            );
        }

        Appointment appointment = appointmentRepository
                .findByAppointmentIdAndDoctor(
                        request.appointmentId(),
                        doctor
                )
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Appointment not found or not assigned to this Doctor."
                        )
                );

        if (!appointment.getAppointmentDate().equals(LocalDate.now())) {
            throw new IllegalStateException(
                    "Medical records can only be created for today's appointments."
            );
        }

        if (appointment.getStatus() != AppointmentStatus.CONFIRMED
                && appointment.getStatus()
                != AppointmentStatus.AWAITING_TEST_RESULTS) {
            throw new IllegalStateException(
                    "A medical record cannot be created for this appointment status."
            );
        }

        if (medicalRecordRepository
                .findCurrentRecordByAppointmentId(
                        appointment.getAppointmentId()
                )
                .isPresent()) {
            throw new IllegalStateException(
                    "A current medical record already exists for this appointment."
            );
        }

        MedicalRecord medicalRecord = new MedicalRecord();
        medicalRecord.setAppointment(appointment);
        medicalRecord.setPatient(appointment.getPatient());
        medicalRecord.setDoctor(doctor);
        medicalRecord.setVersionNumber(1);
        medicalRecord.setCurrent(true);
        medicalRecord.setSymptoms(normalize(request.symptoms()));
        medicalRecord.setDiagnosis(normalize(request.diagnosis()));
        medicalRecord.setTreatmentPlan(normalize(request.treatmentPlan()));
        medicalRecord.setDoctorNotes(normalize(request.doctorNotes()));
        medicalRecord.setRecordStatus(MedicalRecordStatus.DRAFT);

        return toResponse(medicalRecordRepository.save(medicalRecord));
    }

    @Transactional
    public MedicalRecordResponse updateDraftMedicalRecord(
            Long medicalRecordId,
            UpdateMedicalRecordRequest request,
            UserAccount actor
    ) {
        Doctor doctor = getActiveDoctor(actor);

        if (request == null) {
            throw new IllegalArgumentException(
                    "Medical record update details are required."
            );
        }

        if (isBlank(request.symptoms())) {
            throw new IllegalArgumentException(
                    "Symptoms are required to save a medical record."
            );
        }

        MedicalRecord medicalRecord = getCurrentRecord(
                medicalRecordId,
                doctor
        );

        if (medicalRecord.getRecordStatus() != MedicalRecordStatus.DRAFT
                && medicalRecord.getRecordStatus() != MedicalRecordStatus.AWAITING_TEST_RESULTS) {
            throw new IllegalStateException(
                    "Only draft medical records can be updated directly."
            );
        }

        applyRecordDetails(
                medicalRecord,
                request.symptoms(),
                request.diagnosis(),
                request.treatmentPlan(),
                request.doctorNotes()
        );

        return toResponse(medicalRecordRepository.save(medicalRecord));
    }

    @Transactional
    public MedicalRecordResponse finalizeMedicalRecord(
            Long medicalRecordId,
            UserAccount actor
    ) {
        Doctor doctor = getActiveDoctor(actor);

        MedicalRecord medicalRecord = getCurrentRecord(
                medicalRecordId,
                doctor
        );

        if (medicalRecord.getRecordStatus()
                != MedicalRecordStatus.DRAFT) {
            throw new IllegalStateException(
                    "Only draft medical records can be finalized."
            );
        }

        boolean hasUnreviewedTests = orderedTestRepository
                .existsByMedicalRecordMedicalRecordIdAndTestStatusNot(
                        medicalRecordId,
                        ClinicalTestStatus.REVIEWED
                );

        if (hasUnreviewedTests) {
            throw new IllegalStateException(
                    "All requested clinical test results must be reviewed before finalizing this medical record."
            );
        }

        if (isBlank(medicalRecord.getSymptoms())) {
            throw new IllegalArgumentException(
                    "Symptoms are required before finalizing a medical record."
            );
        }

        if (isBlank(medicalRecord.getDiagnosis())) {
            throw new IllegalArgumentException(
                    "Diagnosis is required before finalizing a medical record."
            );
        }

        if (isBlank(medicalRecord.getTreatmentPlan())) {
            throw new IllegalArgumentException(
                    "Treatment plan is required before finalizing a medical record."
            );
        }

        medicalRecord.setRecordStatus(MedicalRecordStatus.FINALIZED);
        medicalRecord.setFinalizedAt(LocalDateTime.now());
        medicalRecordRepository.save(medicalRecord);
        appointmentService.updateAppointmentStatus(
                medicalRecord.getAppointment().getAppointmentId(),
                AppointmentStatus.COMPLETED,
                "Medical record finalized by the Doctor.",
                actor
        );

        publishMedicalRecordFinalizedEvent(medicalRecord);

        return toResponse(medicalRecord);
    }

    @Transactional
    public MedicalRecordResponse confirmNoMedicationRequired(
            Long medicalRecordId,
            UserAccount actor
    ) {
        Doctor doctor = getActiveDoctor(actor);

        MedicalRecord medicalRecord = getCurrentRecord(
                medicalRecordId,
                doctor
        );

        validateAppointmentNotBilled(
                medicalRecord.getAppointment().getAppointmentId()
        );

        if (medicalRecord.getRecordStatus()
                != MedicalRecordStatus.FINALIZED) {
            throw new IllegalStateException(
                    "Only finalized medical records can confirm a medication decision."
            );
        }

        if (prescriptionRepository
                .findAllByMedicalRecordMedicalRecordIdAndCurrentTrue(
                        medicalRecordId
                )
                .stream()
                .anyMatch(prescription ->
                        prescription.getPrescriptionStatus()
                                == PrescriptionStatus.ACTIVE
                )) {
            throw new IllegalStateException(
                    "An active prescription already exists for this medical record."
            );
        }

        medicalRecord.setMedicationDecision(
                MedicationDecision.NO_MEDICATION
        );

        return toResponse(
                medicalRecordRepository.save(medicalRecord)
        );
    }

    @Transactional
    public MedicalRecordResponse amendMedicalRecord(
            Long medicalRecordId,
            AmendMedicalRecordRequest request,
            UserAccount actor
    ) {
        Doctor doctor = getActiveDoctor(actor);

        if (request == null) {
            throw new IllegalArgumentException(
                    "Medical record amendment details are required."
            );
        }

        String changeReason = normalize(request.changeReason());

        if (changeReason == null) {
            throw new IllegalArgumentException(
                    "A reason is required when amending a medical record."
            );
        }

        if (changeReason.length() > 500) {
            throw new IllegalArgumentException(
                    "Amendment reason cannot exceed 500 characters."
            );
        }

        MedicalRecord previousRecord = getCurrentRecord(
                medicalRecordId,
                doctor
        );

        validateAppointmentNotBilled(
                previousRecord.getAppointment().getAppointmentId()
        );

        if (previousRecord.getRecordStatus()
                != MedicalRecordStatus.FINALIZED) {
            throw new IllegalStateException(
                    "Only finalized medical records can be amended."
            );
        }

        boolean hasActivePrescription = prescriptionRepository
                .findAllByMedicalRecordMedicalRecordIdAndCurrentTrue(
                        previousRecord.getMedicalRecordId()
                )
                .stream()
                .anyMatch(prescription ->
                        prescription.getPrescriptionStatus()
                                == PrescriptionStatus.ACTIVE
                );

        if (hasActivePrescription) {
            throw new IllegalStateException(
                    "Cancel the active prescription before amending this medical record."
            );
        }

        previousRecord.setCurrent(false);
        medicalRecordRepository.save(previousRecord);

        MedicalRecord amendedRecord = new MedicalRecord();
        amendedRecord.setAppointment(previousRecord.getAppointment());
        amendedRecord.setPatient(previousRecord.getPatient());
        amendedRecord.setDoctor(doctor);
        amendedRecord.setVersionNumber(
                previousRecord.getVersionNumber() + 1
        );
        amendedRecord.setCurrent(true);
        amendedRecord.setSymptoms(normalize(request.symptoms()));
        amendedRecord.setDiagnosis(normalize(request.diagnosis()));
        amendedRecord.setTreatmentPlan(
                normalize(request.treatmentPlan())
        );
        amendedRecord.setDoctorNotes(normalize(request.doctorNotes()));
        amendedRecord.setRecordStatus(MedicalRecordStatus.FINALIZED);
        amendedRecord.setChangeReason(changeReason);
        amendedRecord.setFinalizedAt(LocalDateTime.now());

        MedicalRecord savedRecord =
                medicalRecordRepository.save(amendedRecord);

        publishMedicalRecordFinalizedEvent(savedRecord);

        return toResponse(savedRecord);
    }

    private void validateAppointmentNotBilled(Long appointmentId) {
        if (billRepository.existsByAppointmentAppointmentId(appointmentId)) {
            throw new IllegalStateException(
                    "This appointment has already been billed. The medical record can no longer be changed."
            );
        }
    }

    private void publishMedicalRecordFinalizedEvent(
            MedicalRecord medicalRecord
    ) {
        Patient patient = medicalRecord.getPatient();

        if (!patient.isEmailNotificationsEnabled()) {
            return;
        }

        eventPublisher.publishEvent(
                new MedicalRecordFinalizedEvent(
                        patient.getEmail(),
                        patient.getFullName(),
                        medicalRecord.getDoctor().getFullName(),
                        medicalRecord.getAppointment()
                                .getBranch().getBranchName(),
                        medicalRecord.getFinalizedAt(),
                        medicalRecord.getVersionNumber()
                )
        );
    }

    @Transactional
    public MedicalRecordResponse voidMedicalRecord(
            Long medicalRecordId,
            String reason,
            UserAccount actor
    ) {
        Doctor doctor = getActiveDoctor(actor);

        String changeReason = normalize(reason);

        if (changeReason == null) {
            throw new IllegalArgumentException(
                    "A reason is required when voiding a medical record."
            );
        }

        if (changeReason.length() > 500) {
            throw new IllegalArgumentException(
                    "Void reason cannot exceed 500 characters."
            );
        }

        MedicalRecord medicalRecord = getCurrentRecord(
                medicalRecordId,
                doctor
        );

        validateAppointmentNotBilled(
                medicalRecord.getAppointment().getAppointmentId()
        );

        List<Prescription> prescriptions =
                prescriptionRepository
                        .findAllByMedicalRecordMedicalRecordIdAndCurrentTrue(
                                medicalRecordId
                        );

        boolean hasActivePrescription = prescriptions.stream()
                .anyMatch(prescription ->
                        prescription.getPrescriptionStatus()
                                == PrescriptionStatus.ACTIVE
                );

        if (hasActivePrescription) {
            throw new IllegalStateException(
                    "This medical record cannot be voided while it has an active prescription."
            );
        }

        medicalRecord.setRecordStatus(MedicalRecordStatus.VOIDED);
        medicalRecord.setCurrent(false);
        medicalRecord.setChangeReason(changeReason);

        return toResponse(medicalRecordRepository.save(medicalRecord));
    }

    public MedicalRecordResponse getMedicalRecord(
            Long medicalRecordId,
            UserAccount actor
    ) {
        Doctor doctor = getActiveDoctor(actor);

        MedicalRecord medicalRecord = getCurrentRecord(
                medicalRecordId,
                doctor
        );

        return toResponse(medicalRecord);
    }

    public List<MedicalRecordResponse> getPatientMedicalRecords(
            Long patientId,
            UserAccount actor
    ) {
        Doctor doctor = getActiveDoctor(actor);

        if (patientId == null || patientId <= 0) {
            throw new IllegalArgumentException(
                    "A valid Patient ID is required."
            );
        }

        if (!appointmentRepository
                .existsByPatientPatientIdAndDoctorDoctorId(
                        patientId,
                        doctor.getDoctorId()
                )) {
            throw new EntityNotFoundException(
                    "This Patient has no appointment assigned to this Doctor."
            );
        }

        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Patient not found."
                        )
                );

        return medicalRecordRepository
                .findAllByPatientAndCurrentTrueOrderByCreatedAtDesc(
                        patient
                )
                .stream()
                .filter(record ->
                        record.getDoctor().getDoctorId()
                                .equals(doctor.getDoctorId())
                )
                .map(this::toResponse)
                .toList();
    }

    public List<MedicalRecordResponse> getMyMedicalRecords(
            UserAccount actor
    ) {
        if (actor == null
                || !actor.isActive()
                || actor.getRole() != UserRole.PATIENT) {
            throw new AccessDeniedException(
                    "An active Patient account is required."
            );
        }

        Patient patient = patientRepository
                .findByUserAccountUserAccountId(actor.getUserAccountId())
                .filter(Patient::isActive)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "No active Patient profile is linked to this account."
                        )
                );

        return medicalRecordRepository
                .findAllByPatientAndCurrentTrueOrderByCreatedAtDesc(patient)
                .stream()
                .filter(record ->
                        record.getRecordStatus()
                                == MedicalRecordStatus.FINALIZED
                )
                .map(this::toResponse)
                .toList();
    }

    public List<MedicalRecordResponse> getMedicalRecordVersions(
            Long appointmentId,
            UserAccount actor
    ) {
        Doctor doctor = getActiveDoctor(actor);

        if (appointmentId == null || appointmentId <= 0) {
            throw new IllegalArgumentException(
                    "A valid appointment ID is required."
            );
        }

        Appointment appointment = appointmentRepository
                .findByAppointmentIdAndDoctor(appointmentId, doctor)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Appointment not found or access denied."
                        )
                );

        return medicalRecordRepository
                .findAllByAppointmentAppointmentIdOrderByVersionNumberDesc(
                        appointment.getAppointmentId()
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private MedicalRecord getCurrentRecord(
            Long medicalRecordId,
            Doctor doctor
    ) {
        if (medicalRecordId == null || medicalRecordId <= 0) {
            throw new IllegalArgumentException(
                    "A valid medical record ID is required."
            );
        }

        MedicalRecord medicalRecord = medicalRecordRepository
                .findById(medicalRecordId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Medical record not found."
                        )
                );

        if (!medicalRecord.isCurrent()
                || !medicalRecord.getDoctor().getDoctorId()
                .equals(doctor.getDoctorId())) {
            throw new EntityNotFoundException(
                    "Medical record not found or access denied."
            );
        }

        return medicalRecord;
    }

    private Doctor getActiveDoctor(UserAccount actor) {
        if (actor == null
                || !actor.isActive()
                || actor.getRole() != UserRole.DOCTOR) {
            throw new AccessDeniedException(
                    "An active Doctor account is required."
            );
        }

        return doctorRepository
                .findByUserAccountUserAccountId(actor.getUserAccountId())
                .filter(Doctor::isActive)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "No active Doctor profile is linked to this account."
                        )
                );
    }

    private void applyRecordDetails(
            MedicalRecord medicalRecord,
            String symptoms,
            String diagnosis,
            String treatmentPlan,
            String doctorNotes
    ) {
        medicalRecord.setSymptoms(normalize(symptoms));
        medicalRecord.setDiagnosis(normalize(diagnosis));
        medicalRecord.setTreatmentPlan(normalize(treatmentPlan));
        medicalRecord.setDoctorNotes(normalize(doctorNotes));
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private MedicalRecordResponse toResponse(
            MedicalRecord medicalRecord
    ) {
        return new MedicalRecordResponse(
                medicalRecord.getMedicalRecordId(),
                medicalRecord.getAppointment().getAppointmentId(),
                medicalRecord.getPatient().getPatientId(),
                medicalRecord.getPatient().getFullName(),
                medicalRecord.getDoctor().getDoctorId(),
                medicalRecord.getDoctor().getFullName(),
                medicalRecord.getVersionNumber(),
                medicalRecord.isCurrent(),
                medicalRecord.getSymptoms(),
                medicalRecord.getDiagnosis(),
                medicalRecord.getTreatmentPlan(),
                medicalRecord.getDoctorNotes(),
                medicalRecord.getRecordStatus(),
                medicalRecord.getMedicationDecision(),
                medicalRecord.getChangeReason(),
                medicalRecord.getCreatedAt(),
                medicalRecord.getFinalizedAt()
        );
    }
}
