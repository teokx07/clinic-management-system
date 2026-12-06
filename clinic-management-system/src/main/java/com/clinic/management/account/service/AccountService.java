
package com.clinic.management.account.service;

import com.clinic.management.account.dto.AccountRequest;
import com.clinic.management.account.dto.AccountResponse;
import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.account.repository.UserAccountRepository;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.notification.service.NotificationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;

@Service
@Transactional
public class AccountService {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    @Value("${clinic.security.max-failed-login-attempts:5}")
    private int maxFailedLoginAttempts;

    @Value("${clinic.security.account-lock-minutes:15}")
    private long accountLockMinutes;

    public AccountService(
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder,
            NotificationService notificationService
    ) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
    }

    public AccountResponse createClinicStaffAccount(AccountRequest request) {
        validateRequest(request);

        if (request.role() != UserRole.DOCTOR
                && request.role() != UserRole.RECEPTIONIST) {
            throw new IllegalArgumentException(
                    "Only Doctor and Receptionist accounts can be created through this operation."
            );
        }

        String email = normalizeEmail(request.email());

        if (userAccountRepository.existsByEmail(email)) {
            throw new IllegalArgumentException(
                    "An account with this email already exists."
            );
        }

        UserAccount account = new UserAccount();

        account.setEmail(email);
        account.setPasswordHash(passwordEncoder.encode(request.password()));
        account.setRole(request.role());
        account.setActive(true);
        account.setFailedLoginAttempts(0);
        account.setLockedUntil(null);

        return toResponse(userAccountRepository.save(account));
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccount(Long userAccountId) {
        return toResponse(findAccount(userAccountId));
    }

    @Transactional(readOnly = true)
    public AccountResponse findAccountByEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required.");
        }

        return toResponse(
                userAccountRepository.findByEmail(normalizeEmail(email))
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Account not found."
                        ))
        );
    }

    public AccountResponse deactivateAccount(Long userAccountId) {
        UserAccount account = findAccountForUpdate(userAccountId);

        if (account.isActive()) {
            notificationService.createNotification(
                    account,
                    null,
                    "USER_ACCOUNT",
                    account.getUserAccountId(),
                    "Account deactivated",
                    "Your account has been deactivated. "
                            + "You will not be able to sign in until it is reactivated.",
                    "ACCOUNT_DEACTIVATED",
                    "{\"active\":\"true\"}",
                    "{\"active\":\"false\"}"
            );

            account.setActive(false);
            account.setLockedUntil(null);
            account.setFailedLoginAttempts(0);
        }

        return toResponse(userAccountRepository.save(account));
    }

    public AccountResponse activateAccount(Long userAccountId) {
        UserAccount account = findAccountForUpdate(userAccountId);

        boolean wasInactive = !account.isActive();

        account.setActive(true);
        account.setFailedLoginAttempts(0);
        account.setLockedUntil(null);

        UserAccount savedAccount = userAccountRepository.save(account);

        if (wasInactive) {
            notificationService.createNotification(
                    savedAccount,
                    null,
                    "USER_ACCOUNT",
                    savedAccount.getUserAccountId(),
                    "Account reactivated",
                    "Your account has been reactivated. "
                            + "You can now sign in again.",
                    "ACCOUNT_REACTIVATED",
                    "{\"active\":\"false\"}",
                    "{\"active\":\"true\"}"
            );
        }

        return toResponse(savedAccount);
    }

    public void recordFailedLoginByEmail(String email) {
        if (email == null || email.isBlank()) {
            return;
        }

        userAccountRepository.findByEmail(normalizeEmail(email))
                .ifPresent(account ->
                        recordFailedLogin(account.getUserAccountId())
                );
    }

    public void recordFailedLogin(Long userAccountId) {
        validateSecuritySettings();

        UserAccount account = findAccountForUpdate(userAccountId);

        if (!account.isActive()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime lockedUntil = account.getLockedUntil();

        if (lockedUntil != null && lockedUntil.isAfter(now)) {
            return;
        }

        // Reset previous attempts after an expired lock.
        if (lockedUntil != null) {
            account.setLockedUntil(null);
            account.setFailedLoginAttempts(0);
        }

        int attempts = account.getFailedLoginAttempts() + 1;
        account.setFailedLoginAttempts(attempts);

        if (attempts >= maxFailedLoginAttempts) {
            LocalDateTime newLockedUntil =
                    now.plusMinutes(accountLockMinutes);

            account.setLockedUntil(newLockedUntil);

            userAccountRepository.save(account);

            notificationService.createNotification(
                    account,
                    null,
                    "USER_ACCOUNT",
                    account.getUserAccountId(),
                    "Account temporarily locked",
                    "Your account has been temporarily locked because "
                            + "the maximum number of failed login attempts "
                            + "was reached. You can try signing in again after "
                            + newLockedUntil + ".",
                    "ACCOUNT_LOCKED",
                    "{\"accountStatus\":\"UNLOCKED\"}",
                    "{\"accountStatus\":\"LOCKED\"}"
            );

            return;
        }

        userAccountRepository.save(account);
    }

    public void resetLoginFailures(Long userAccountId) {
        UserAccount account = findAccountForUpdate(userAccountId);

        account.setFailedLoginAttempts(0);
        account.setLockedUntil(null);

        userAccountRepository.save(account);
    }

    @Transactional(readOnly = true)
    public boolean isLoginLocked(Long userAccountId) {
        UserAccount account = findAccount(userAccountId);
        return isCurrentlyLocked(account);
    }

    private boolean isCurrentlyLocked(UserAccount account) {
        LocalDateTime lockedUntil = account.getLockedUntil();

        return lockedUntil != null
                && lockedUntil.isAfter(LocalDateTime.now());
    }

    private UserAccount findAccount(Long userAccountId) {
        return userAccountRepository.findById(userAccountId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Account not found."
                ));
    }

    private UserAccount findAccountForUpdate(Long userAccountId) {
        return userAccountRepository.findByIdForUpdate(userAccountId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Account not found."
                ));
    }

    private void validateRequest(AccountRequest request) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Account information is required."
            );
        }

        if (request.email() == null || request.email().isBlank()) {
            throw new IllegalArgumentException("Email is required.");
        }

        if (!request.email().trim().matches(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$"
        )) {
            throw new IllegalArgumentException(
                    "Please provide a valid email address."
            );
        }

        if (request.password() == null
                || request.password().length() < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters."
            );
        }

        if (request.role() == null) {
            throw new IllegalArgumentException("Account role is required.");
        }
    }

    private void validateSecuritySettings() {
        if (maxFailedLoginAttempts <= 0 || accountLockMinutes <= 0) {
            throw new IllegalStateException(
                    "Login security settings must be greater than zero."
            );
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private AccountResponse toResponse(UserAccount account) {
        return new AccountResponse(
                account.getUserAccountId(),
                account.getEmail(),
                account.getRole(),
                account.isActive(),
                account.getFailedLoginAttempts(),
                account.getLockedUntil()
        );
    }
}
