
package com.clinic.management.doctor.service;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.account.repository.UserAccountRepository;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.branch.repository.BranchRepository;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.doctor.dto.DoctorRequest;
import com.clinic.management.doctor.dto.DoctorResponse;
import com.clinic.management.doctor.entity.Doctor;
import com.clinic.management.doctor.repository.DoctorRepository;
import com.clinic.management.notification.service.NotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@Transactional
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final UserAccountRepository userAccountRepository;
    private final BranchRepository branchRepository;
    private final NotificationService notificationService;

    public DoctorService(
            DoctorRepository doctorRepository,
            UserAccountRepository userAccountRepository,
            BranchRepository branchRepository,
            NotificationService notificationService
    ) {
        this.doctorRepository = doctorRepository;
        this.userAccountRepository = userAccountRepository;
        this.branchRepository = branchRepository;
        this.notificationService = notificationService;
    }

    public DoctorResponse createDoctor(DoctorRequest request) {
        validateRequest(request);

        UserAccount account = findAccount(request.userAccountId());

        if (account.getRole() != UserRole.DOCTOR) {
            throw new IllegalArgumentException(
                    "The selected account must have the DOCTOR role."
            );
        }

        if (!account.isActive()) {
            throw new IllegalArgumentException(
                    "The selected account is inactive."
            );
        }

        if (doctorRepository.findByUserAccountUserAccountId(
                account.getUserAccountId()
        ).isPresent()) {
            throw new IllegalArgumentException(
                    "This account is already linked to a Doctor profile."
            );
        }

        Branch branch = findActiveBranch(request.branchId());

        Doctor doctor = new Doctor();

        doctor.setUserAccount(account);
        doctor.setBranch(branch);
        doctor.setFullName(request.fullName().trim());
        doctor.setPhone(request.phone().trim());
        doctor.setQualification(request.qualification().trim());
        doctor.setSpecialisation(normalizeOptionalText(
                request.specialisation()
        ));
        doctor.setActive(true);

        return toResponse(doctorRepository.save(doctor));
    }

    @Transactional(readOnly = true)
    public DoctorResponse getDoctor(Long doctorId) {
        return toResponse(findDoctor(doctorId));
    }

    @Transactional(readOnly = true)
    public List<DoctorResponse> getDoctorsByBranch(Long branchId) {
        Branch branch = findActiveBranch(branchId);

        return doctorRepository.findAllByBranchAndActiveTrue(branch)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public DoctorResponse getDoctorByAccount(Long userAccountId) {
        Doctor doctor = doctorRepository
                .findByUserAccountUserAccountId(userAccountId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Doctor profile not found."
                ));

        return toResponse(doctor);
    }

    public DoctorResponse updateDoctor(
            Long doctorId,
            DoctorRequest request
    ) {
        validateRequest(request);

        Doctor doctor = findDoctor(doctorId);

        UserAccount account = findAccount(request.userAccountId());

        if (account.getRole() != UserRole.DOCTOR) {
            throw new IllegalArgumentException(
                    "The selected account must have the DOCTOR role."
            );
        }

        if (!account.isActive()) {
            throw new IllegalArgumentException(
                    "The selected account is inactive."
            );
        }

        doctorRepository.findByUserAccountUserAccountId(
                account.getUserAccountId()
        ).ifPresent(existing -> {
            if (!existing.getDoctorId().equals(doctorId)) {
                throw new IllegalArgumentException(
                        "This account is already linked to another Doctor profile."
                );
            }
        });

        Branch branch = findActiveBranch(request.branchId());

        Map<String, String> oldValues = new LinkedHashMap<>();
        Map<String, String> newValues = new LinkedHashMap<>();

        addChange(
                oldValues,
                newValues,
                "fullName",
                doctor.getFullName(),
                request.fullName().trim()
        );

        addChange(
                oldValues,
                newValues,
                "phone",
                doctor.getPhone(),
                request.phone().trim()
        );

        addChange(
                oldValues,
                newValues,
                "qualification",
                doctor.getQualification(),
                request.qualification().trim()
        );

        addChange(
                oldValues,
                newValues,
                "specialisation",
                doctor.getSpecialisation(),
                normalizeOptionalText(request.specialisation())
        );

        if (!Objects.equals(
                doctor.getBranch().getBranchId(),
                branch.getBranchId()
        )) {
            oldValues.put(
                    "branch",
                    doctor.getBranch().getBranchName()
            );

            newValues.put(
                    "branch",
                    branch.getBranchName()
            );
        }

        doctor.setUserAccount(account);
        doctor.setBranch(branch);
        doctor.setFullName(request.fullName().trim());
        doctor.setPhone(request.phone().trim());
        doctor.setQualification(request.qualification().trim());
        doctor.setSpecialisation(normalizeOptionalText(
                request.specialisation()
        ));

        Doctor savedDoctor = doctorRepository.save(doctor);

        if (!newValues.isEmpty() && account.isActive()) {
            String changedFields = String.join(
                    ", ",
                    newValues.keySet()
            );

            notificationService.createNotification(
                    account,
                    null,
                    "DOCTOR",
                    doctor.getDoctorId(),
                    "Doctor profile updated",
                    "Your profile information has been updated. "
                            + "Changed fields: " + changedFields + ".",
                    "PROFILE_UPDATED",
                    toJson(oldValues),
                    toJson(newValues)
            );
        }

        return toResponse(savedDoctor);
    }

    public DoctorResponse updateOwnProfile(
            Long userAccountId,
            String fullName,
            String phone
    ) {
        if (userAccountId == null || fullName == null || fullName.isBlank()
                || phone == null || phone.isBlank()) {
            throw new IllegalArgumentException(
                    "Full name and phone number are required."
            );
        }

        Doctor doctor = doctorRepository
                .findByUserAccountUserAccountId(userAccountId)
                .filter(Doctor::isActive)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Active Doctor profile not found."
                ));

        String oldName = doctor.getFullName();
        String oldPhone = doctor.getPhone();
        doctor.setFullName(fullName.trim());
        doctor.setPhone(phone.trim());
        Doctor saved = doctorRepository.save(doctor);

        if (doctor.getUserAccount().isActive()
                && (!Objects.equals(oldName, saved.getFullName())
                || !Objects.equals(oldPhone, saved.getPhone()))) {
            notificationService.createNotification(
                    doctor.getUserAccount(), null, "DOCTOR",
                    doctor.getDoctorId(), "Doctor profile updated",
                    "Your profile information has been updated.",
                    "PROFILE_UPDATED", null, null
            );
        }

        return toResponse(saved);
    }

    public DoctorResponse deactivateDoctor(Long doctorId) {
        Doctor doctor = findDoctor(doctorId);

        if (!doctor.isActive()) {
            throw new IllegalArgumentException(
                    "This Doctor profile is already inactive."
            );
        }

        doctor.setActive(false);

        Doctor savedDoctor = doctorRepository.save(doctor);

        notifyDoctorStatusChange(
                savedDoctor,
                "Doctor profile deactivated",
                "Your Doctor profile has been deactivated.",
                "PROFILE_DEACTIVATED",
                "{\"active\":\"true\"}",
                "{\"active\":\"false\"}"
        );

        return toResponse(savedDoctor);
    }

    public DoctorResponse reactivateDoctor(Long doctorId) {
        Doctor doctor = findDoctor(doctorId);

        if (doctor.isActive()) {
            throw new IllegalArgumentException(
                    "This Doctor profile is already active."
            );
        }

        if (!doctor.getUserAccount().isActive()) {
            throw new IllegalArgumentException(
                    "The Doctor's online account is inactive."
            );
        }

        if (!doctor.getBranch().isActive()) {
            throw new IllegalArgumentException(
                    "The Doctor's assigned branch is inactive."
            );
        }

        doctor.setActive(true);

        Doctor savedDoctor = doctorRepository.save(doctor);

        notifyDoctorStatusChange(
                savedDoctor,
                "Doctor profile reactivated",
                "Your Doctor profile has been reactivated.",
                "PROFILE_REACTIVATED",
                "{\"active\":\"false\"}",
                "{\"active\":\"true\"}"
        );

        return toResponse(savedDoctor);
    }

    private void notifyDoctorStatusChange(
            Doctor doctor,
            String title,
            String message,
            String notificationType,
            String oldValue,
            String newValue
    ) {
        if (doctor.getUserAccount() == null
                || !doctor.getUserAccount().isActive()) {
            return;
        }

        notificationService.createNotification(
                doctor.getUserAccount(),
                null,
                "DOCTOR",
                doctor.getDoctorId(),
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
            oldValues.put(
                    fieldName,
                    String.valueOf(oldValue)
            );

            newValues.put(
                    fieldName,
                    String.valueOf(newValue)
            );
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

    private Doctor findDoctor(Long doctorId) {
        return doctorRepository.findById(doctorId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Doctor not found."
                ));
    }

    private UserAccount findAccount(Long userAccountId) {
        return userAccountRepository.findById(userAccountId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User account not found."
                ));
    }

    private Branch findActiveBranch(Long branchId) {
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Branch not found."
                ));

        if (!branch.isActive()) {
            throw new IllegalArgumentException(
                    "The selected branch is inactive."
            );
        }

        return branch;
    }

    private void validateRequest(DoctorRequest request) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Doctor information is required."
            );
        }

        if (request.userAccountId() == null
                || request.branchId() == null) {
            throw new IllegalArgumentException(
                    "Doctor account and branch are required."
            );
        }

        requireText(request.fullName(), "Full name");
        requireText(request.phone(), "Phone number");
        requireText(request.qualification(), "Qualification");
    }

    private void requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " is required."
            );
        }
    }

    private String normalizeOptionalText(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }

    private DoctorResponse toResponse(Doctor doctor) {
        return new DoctorResponse(
                doctor.getDoctorId(),
                doctor.getUserAccount().getUserAccountId(),
                doctor.getUserAccount().getEmail(),
                doctor.getBranch().getBranchId(),
                doctor.getBranch().getBranchName(),
                doctor.getFullName(),
                doctor.getPhone(),
                doctor.getQualification(),
                doctor.getSpecialisation(),
                doctor.isActive()
        );
    }
}
