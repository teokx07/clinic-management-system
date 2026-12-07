
package com.clinic.management.receptionist.service;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.account.repository.UserAccountRepository;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.branch.repository.BranchRepository;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.notification.service.NotificationService;
import com.clinic.management.receptionist.dto.ReceptionistRequest;
import com.clinic.management.receptionist.dto.ReceptionistResponse;
import com.clinic.management.receptionist.entity.Receptionist;
import com.clinic.management.receptionist.repository.ReceptionistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@Transactional
public class ReceptionistService {

    private final ReceptionistRepository receptionistRepository;
    private final UserAccountRepository userAccountRepository;
    private final BranchRepository branchRepository;
    private final NotificationService notificationService;

    public ReceptionistService(
            ReceptionistRepository receptionistRepository,
            UserAccountRepository userAccountRepository,
            BranchRepository branchRepository,
            NotificationService notificationService
    ) {
        this.receptionistRepository = receptionistRepository;
        this.userAccountRepository = userAccountRepository;
        this.branchRepository = branchRepository;
        this.notificationService = notificationService;
    }

    public ReceptionistResponse createReceptionist(
            ReceptionistRequest request
    ) {
        validateRequest(request);

        UserAccount account = findAccount(request.userAccountId());

        if (account.getRole() != UserRole.RECEPTIONIST) {
            throw new IllegalArgumentException(
                    "The selected account must have the RECEPTIONIST role."
            );
        }

        if (!account.isActive()) {
            throw new IllegalArgumentException(
                    "The selected account is inactive."
            );
        }

        if (receptionistRepository.findByUserAccountUserAccountId(
                account.getUserAccountId()
        ).isPresent()) {
            throw new IllegalArgumentException(
                    "This account is already linked to a Receptionist profile."
            );
        }

        Branch branch = findActiveBranch(request.branchId());

        Receptionist receptionist = new Receptionist();

        receptionist.setUserAccount(account);
        receptionist.setBranch(branch);
        receptionist.setFullName(request.fullName().trim());
        receptionist.setPhone(request.phone().trim());
        receptionist.setActive(true);

        return toResponse(receptionistRepository.save(receptionist));
    }

    @Transactional(readOnly = true)
    public ReceptionistResponse getReceptionist(Long receptionistId) {
        return toResponse(findReceptionist(receptionistId));
    }

    @Transactional(readOnly = true)
    public ReceptionistResponse getReceptionistByAccount(
            Long userAccountId
    ) {
        Receptionist receptionist = receptionistRepository
                .findByUserAccountUserAccountId(userAccountId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Receptionist profile not found."
                ));

        return toResponse(receptionist);
    }

    @Transactional(readOnly = true)
    public List<ReceptionistResponse> getReceptionistsByBranch(
            Long branchId
    ) {
        Branch branch = findActiveBranch(branchId);

        return receptionistRepository
                .findAllByBranchAndActiveTrue(branch)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReceptionistResponse> getAllActiveReceptionists() {
        return receptionistRepository.findAll()
                .stream()
                .filter(Receptionist::isActive)
                .map(this::toResponse)
                .toList();
    }

    public ReceptionistResponse updateReceptionist(
            Long receptionistId,
            ReceptionistRequest request
    ) {
        validateRequest(request);

        Receptionist receptionist = findReceptionist(receptionistId);

        if (!receptionist.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot update an inactive Receptionist profile."
            );
        }

        if (!Objects.equals(
                receptionist.getUserAccount().getUserAccountId(),
                request.userAccountId()
        )) {
            throw new IllegalArgumentException(
                    "Changing the account linked to a Receptionist profile is not allowed."
            );
        }

        Branch branch = findActiveBranch(request.branchId());

        Map<String, String> oldValues = new LinkedHashMap<>();
        Map<String, String> newValues = new LinkedHashMap<>();

        addChange(
                oldValues,
                newValues,
                "fullName",
                receptionist.getFullName(),
                request.fullName().trim()
        );

        addChange(
                oldValues,
                newValues,
                "phone",
                receptionist.getPhone(),
                request.phone().trim()
        );

        if (!Objects.equals(
                receptionist.getBranch().getBranchId(),
                branch.getBranchId()
        )) {
            oldValues.put(
                    "branch",
                    receptionist.getBranch().getBranchName()
            );

            newValues.put(
                    "branch",
                    branch.getBranchName()
            );
        }

        receptionist.setBranch(branch);
        receptionist.setFullName(request.fullName().trim());
        receptionist.setPhone(request.phone().trim());

        Receptionist savedReceptionist =
                receptionistRepository.save(receptionist);

        UserAccount account = receptionist.getUserAccount();

        if (!newValues.isEmpty() && account.isActive()) {
            String changedFields = String.join(
                    ", ",
                    newValues.keySet()
            );

            notificationService.createNotification(
                    account,
                    null,
                    "RECEPTIONIST",
                    receptionist.getReceptionistId(),
                    "Receptionist profile updated",
                    "Your profile information has been updated. "
                            + "Changed fields: " + changedFields + ".",
                    "PROFILE_UPDATED",
                    toJson(oldValues),
                    toJson(newValues)
            );
        }

        return toResponse(savedReceptionist);
    }

    public ReceptionistResponse updateOwnProfile(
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

        Receptionist receptionist = receptionistRepository
                .findByUserAccountUserAccountId(userAccountId)
                .filter(Receptionist::isActive)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Active Receptionist profile not found."
                ));

        String oldName = receptionist.getFullName();
        String oldPhone = receptionist.getPhone();
        receptionist.setFullName(fullName.trim());
        receptionist.setPhone(phone.trim());
        Receptionist saved = receptionistRepository.save(receptionist);

        if (receptionist.getUserAccount().isActive()
                && (!Objects.equals(oldName, saved.getFullName())
                || !Objects.equals(oldPhone, saved.getPhone()))) {
            notificationService.createNotification(
                    receptionist.getUserAccount(), null, "RECEPTIONIST",
                    receptionist.getReceptionistId(), "Receptionist profile updated",
                    "Your profile information has been updated.",
                    "PROFILE_UPDATED", null, null
            );
        }

        return toResponse(saved);
    }

    public ReceptionistResponse deactivateReceptionist(
            Long receptionistId
    ) {
        Receptionist receptionist = findReceptionist(receptionistId);

        if (!receptionist.isActive()) {
            throw new IllegalArgumentException(
                    "This Receptionist profile is already inactive."
            );
        }

        receptionist.setActive(false);

        Receptionist savedReceptionist =
                receptionistRepository.save(receptionist);

        notifyReceptionistStatusChange(
                savedReceptionist,
                "Receptionist profile deactivated",
                "Your Receptionist profile has been deactivated.",
                "PROFILE_DEACTIVATED",
                "{\"active\":\"true\"}",
                "{\"active\":\"false\"}"
        );

        return toResponse(savedReceptionist);
    }

    public ReceptionistResponse reactivateReceptionist(
            Long receptionistId
    ) {
        Receptionist receptionist = findReceptionist(receptionistId);

        if (receptionist.isActive()) {
            throw new IllegalArgumentException(
                    "This Receptionist profile is already active."
            );
        }

        if (!receptionist.getUserAccount().isActive()) {
            throw new IllegalArgumentException(
                    "The Receptionist's online account is inactive."
            );
        }

        if (!receptionist.getBranch().isActive()) {
            throw new IllegalArgumentException(
                    "The Receptionist's assigned branch is inactive."
            );
        }

        receptionist.setActive(true);

        Receptionist savedReceptionist =
                receptionistRepository.save(receptionist);

        notifyReceptionistStatusChange(
                savedReceptionist,
                "Receptionist profile reactivated",
                "Your Receptionist profile has been reactivated.",
                "PROFILE_REACTIVATED",
                "{\"active\":\"false\"}",
                "{\"active\":\"true\"}"
        );

        return toResponse(savedReceptionist);
    }

    private void notifyReceptionistStatusChange(
            Receptionist receptionist,
            String title,
            String message,
            String notificationType,
            String oldValue,
            String newValue
    ) {
        if (receptionist.getUserAccount() == null
                || !receptionist.getUserAccount().isActive()) {
            return;
        }

        notificationService.createNotification(
                receptionist.getUserAccount(),
                null,
                "RECEPTIONIST",
                receptionist.getReceptionistId(),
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

    private Receptionist findReceptionist(Long receptionistId) {
        return receptionistRepository.findById(receptionistId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Receptionist not found."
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

    private void validateRequest(ReceptionistRequest request) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Receptionist information is required."
            );
        }

        if (request.userAccountId() == null
                || request.branchId() == null) {
            throw new IllegalArgumentException(
                    "Receptionist account and branch are required."
            );
        }

        requireText(request.fullName(), "Full name");
        requireText(request.phone(), "Phone number");
    }

    private void requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " is required."
            );
        }
    }

    private ReceptionistResponse toResponse(
            Receptionist receptionist
    ) {
        return new ReceptionistResponse(
                receptionist.getReceptionistId(),
                receptionist.getUserAccount().getUserAccountId(),
                receptionist.getUserAccount().getEmail(),
                receptionist.getBranch().getBranchId(),
                receptionist.getBranch().getBranchName(),
                receptionist.getFullName(),
                receptionist.getPhone(),
                receptionist.isActive()
        );
    }
}
