
package com.clinic.management.security;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.common.enums.UserRole;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public class CustomUserDetails implements UserDetails {

    private final UserAccount userAccount;

    public CustomUserDetails(UserAccount userAccount) {
        this.userAccount = java.util.Objects.requireNonNull(
                userAccount,
                "User account is required."
        );
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {

        UserRole role = userAccount.getRole();

        if (role == null) {
            return List.of();
        }

        return List.of(
                new SimpleGrantedAuthority(
                        "ROLE_" + role.name()
                )
        );
    }

    @Override
    public String getPassword() {
        return userAccount.getPasswordHash();
    }

    @Override
    public String getUsername() {
        return userAccount.getEmail();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {

        LocalDateTime lockedUntil = userAccount.getLockedUntil();

        return lockedUntil == null
                || !lockedUntil.isAfter(LocalDateTime.now());
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return userAccount.isActive()
                && userAccount.getRole() != null;
    }

    public Long getId() {
        return userAccount.getUserAccountId();
    }

    public Long getUserAccountId() {
        return userAccount.getUserAccountId();
    }

    public UserAccount getUserAccount() {
        return userAccount;
    }
}
