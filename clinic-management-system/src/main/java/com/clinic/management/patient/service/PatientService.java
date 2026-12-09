
package com.clinic.management.patient.service;

import com.clinic.management.common.enums.Gender;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.receptionist.repository.ReceptionistRepository;
import com.clinic.management.receptionist.entity.Receptionist;
import com.clinic.management.notification.service.NotificationService;
import com.clinic.management.patient.dto.PatientProfileUpdateRequest;
import com.clinic.management.patient.dto.PatientRequest;
import com.clinic.management.patient.dto.PatientResponse;
import com.clinic.management.patient.dto.PatientSearchResponse;
import com.clinic.management.patient.entity.Patient;
import com.clinic.management.patient.repository.PatientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Service
@Transactional
public class PatientService {

    private final PatientRepository patientRepository;
    private final NotificationService notificationService;
    private final ReceptionistRepository receptionistRepository;

    public PatientService(
            PatientRepository patientRepository,
            NotificationService notificationService,
            ReceptionistRepository receptionistRepository
    ) {
        this.patientRepository = patientRepository;
        this.notificationService = notificationService;
        this.receptionistRepository = receptionistRepository;
    }

    public PatientResponse registerPatient(PatientRequest request) {
        validateRequest(request);

        String email = normalizeEmail(request.email());

        if (patientRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException(
                    "A patient with this email already exists."
            );
        }

        Patient patient = new Patient();

        patient.setFullName(request.fullName().trim());
        patient.setEmail(email);
        patient.setPhone(request.phone().trim());
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setGender(request.gender());
        patient.setAddress(normalizeOptionalAddress(request.address()));
        patient.setEmailNotificationsEnabled(
                request.emailNotificationsEnabled()
        );
        patient.setActive(true);
        patient.setUserAccount(null);
        patient.setEmailVerifiedAt(null);

        return toResponse(patientRepository.save(patient));
    }

    public PatientResponse registerWalkInPatient(
            PatientRequest request,
            UserAccount actor
    ) {
        requireActiveReceptionist(actor);
        return registerPatient(request);
    }

    private Receptionist requireActiveReceptionist(UserAccount actor) {
        if (actor == null || !actor.isActive()
                || actor.getRole() != UserRole.RECEPTIONIST) {
            throw new IllegalArgumentException(
                    "An active Receptionist account is required."
            );
        }
        return receptionistRepository
                .findByUserAccountUserAccountId(actor.getUserAccountId())
                .filter(Receptionist::isActive)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Active Receptionist profile not found."
                ));
    }

    @Transactional(readOnly = true)
    public PatientResponse getPatient(Long patientId) {
        return toResponse(findPatient(patientId));
    }

    @Transactional(readOnly = true)
    public Optional<Patient> getPatientByUserAccountId(
            Long userAccountId
    ) {
        if (userAccountId == null) {
            return Optional.empty();
        }

        return patientRepository
                .findByUserAccountUserAccountId(userAccountId);
    }

    @Transactional(readOnly = true)
    public List<PatientResponse> getAllActivePatients() {
        return patientRepository.findAllByActiveTrue()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PatientSearchResponse> searchPatients(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "A patient name is required for searching."
            );
        }

        return patientRepository
                .findAllByFullNameContainingIgnoreCaseAndActiveTrue(name.trim())
                .stream()
                .map(patient -> new PatientSearchResponse(
                        patient.getFullName(),
                        patient.getEmail(),
                        patient.getPhone()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public PatientResponse getPatientByEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required.");
        }

        Patient patient = patientRepository
                .findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException(
                        "Patient not found."
                ));

        return toResponse(patient);
    }

    public PatientResponse updatePatientProfile(
            Long patientId,
            PatientProfileUpdateRequest request
    ) {
        validateProfileUpdate(request);

        Patient patient = findPatient(patientId);

        Map<String, String> oldValues = new LinkedHashMap<>();
        Map<String, String> newValues = new LinkedHashMap<>();

        addChange(oldValues, newValues, "fullName",
                patient.getFullName(), request.fullName().trim());

        addChange(oldValues, newValues, "phone",
                patient.getPhone(), request.phone().trim());

        addChange(oldValues, newValues, "dateOfBirth",
                patient.getDateOfBirth(), request.dateOfBirth());

        addChange(oldValues, newValues, "gender",
                patient.getGender(), request.gender());

        String address = normalizeOptionalAddress(request.address());

        addChange(oldValues, newValues, "address",
                patient.getAddress(), address);

        addChange(oldValues, newValues, "emailNotificationsEnabled",
                patient.isEmailNotificationsEnabled(),
                request.emailNotificationsEnabled());

        patient.setFullName(request.fullName().trim());
        patient.setPhone(request.phone().trim());
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setGender(request.gender());
        patient.setAddress(address);
        patient.setEmailNotificationsEnabled(
                request.emailNotificationsEnabled()
        );

        Patient savedPatient = patientRepository.save(patient);

        if (!newValues.isEmpty()
                && patient.getUserAccount() != null
                && patient.getUserAccount().isActive()) {

            String changedFields = String.join(
                    ", ",
                    newValues.keySet()
            );

            notificationService.createNotification(
                    patient.getUserAccount(),
                    null,
                    "PATIENT",
                    patient.getPatientId(),
                    "Patient profile updated",
                    "Your profile information has been updated. "
                            + "Changed fields: " + changedFields + ".",
                    "PROFILE_UPDATED",
                    toJson(oldValues),
                    toJson(newValues)
            );
        }

        return toResponse(savedPatient);
    }

    public PatientResponse deactivatePatient(Long patientId) {
        Patient patient = findPatient(patientId);

        if (!patient.isActive()) {
            throw new IllegalArgumentException(
                    "This patient is already inactive."
            );
        }

        patient.setActive(false);

        Patient savedPatient = patientRepository.save(patient);

        notifyPatientStatusChange(
                savedPatient,
                "Patient profile deactivated",
                "Your patient profile has been deactivated.",
                "PROFILE_DEACTIVATED",
                "{\"active\":\"true\"}",
                "{\"active\":\"false\"}"
        );

        return toResponse(savedPatient);
    }

    public PatientResponse reactivatePatient(Long patientId) {
        Patient patient = findPatient(patientId);

        if (patient.isActive()) {
            throw new IllegalArgumentException(
                    "This patient is already active."
            );
        }

        patient.setActive(true);

        Patient savedPatient = patientRepository.save(patient);

        notifyPatientStatusChange(
                savedPatient,
                "Patient profile reactivated",
                "Your patient profile has been reactivated.",
                "PROFILE_REACTIVATED",
                "{\"active\":\"false\"}",
                "{\"active\":\"true\"}"
        );

        return toResponse(savedPatient);
    }

    private void notifyPatientStatusChange(
            Patient patient,
            String title,
            String message,
            String notificationType,
            String oldValue,
            String newValue
    ) {
        if (patient.getUserAccount() == null
                || !patient.getUserAccount().isActive()) {
            return;
        }

        notificationService.createNotification(
                patient.getUserAccount(),
                null,
                "PATIENT",
                patient.getPatientId(),
                title,
                message,
                notificationType,
                oldValue,
                newValue
        );
    }

    private void addChange(
            Map<String, String> oldValues,
            Map<String, String> newValues,
            String fieldName,
            Object oldValue,
            Object newValue
    ) {
        if (!Objects.equals(oldValue, newValue)) {
            oldValues.put(fieldName, String.valueOf(oldValue));
            newValues.put(fieldName, String.valueOf(newValue));
        }
    }

    private String toJson(Map<String, String> values) {
        StringBuilder json = new StringBuilder("{");
        boolean first = true;

        for (Map.Entry<String, String> entry : values.entrySet()) {
            if (!first) {
                json.append(",");
            }

            json.append("\"")
                    .append(escapeJson(entry.getKey()))
                    .append("\":\"")
                    .append(escapeJson(entry.getValue()))
                    .append("\"");

            first = false;
        }

        return json.append("}").toString();
    }

    private String escapeJson(String value) {
        StringBuilder escaped = new StringBuilder();

        for (char character : value.toCharArray()) {
            switch (character) {
                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (character < 0x20) {
                        escaped.append(String.format(
                                "\\u%04x",
                                (int) character
                        ));
                    } else {
                        escaped.append(character);
                    }
                }
            }
        }

        return escaped.toString();
    }

    private Patient findPatient(Long patientId) {
        return patientRepository.findById(patientId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Patient not found."
                ));
    }

    private void validateRequest(PatientRequest request) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Patient information is required."
            );
        }

        validateCommonFields(
                request.fullName(),
                request.phone(),
                request.dateOfBirth(),
                request.gender()
        );

        validateEmail(request.email());
    }

    private void validateProfileUpdate(
            PatientProfileUpdateRequest request
    ) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Patient profile information is required."
            );
        }

        validateCommonFields(
                request.fullName(),
                request.phone(),
                request.dateOfBirth(),
                request.gender()
        );

        requireText(request.address(), "Address");
    }

    private void validateCommonFields(
            String fullName,
            String phone,
            LocalDate dateOfBirth,
            Gender gender
    ) {
        requireText(fullName, "Full name");
        requireText(phone, "Phone number");

        if (dateOfBirth == null
                || dateOfBirth.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "A valid date of birth is required."
            );
        }

        if (gender == null) {
            throw new IllegalArgumentException("Gender is required.");
        }
    }

    private void validateEmail(String email) {
        if (email == null || email.isBlank()
                || !email.trim().matches(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$"
        )) {
            throw new IllegalArgumentException(
                    "A valid email address is required."
            );
        }
    }

    private void requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " is required."
            );
        }
    }

    private String normalizeOptionalAddress(String address) {
        return address == null || address.isBlank()
                ? null
                : address.trim();
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private PatientResponse toResponse(Patient patient) {
        return new PatientResponse(
                patient.getPatientId(),
                patient.getFullName(),
                patient.getEmail(),
                patient.getPhone(),
                patient.getDateOfBirth(),
                patient.getGender(),
                patient.getAddress(),
                patient.isEmailNotificationsEnabled(),
                patient.isActive(),
                patient.getUserAccount() != null
        );
    }
}
