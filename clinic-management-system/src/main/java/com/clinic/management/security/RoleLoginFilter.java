
package com.clinic.management.security;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.account.repository.UserAccountRepository;
import com.clinic.management.common.enums.UserRole;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Locale;

public class RoleLoginFilter extends OncePerRequestFilter {

    private final UserAccountRepository userAccountRepository;

    public RoleLoginFilter(UserAccountRepository userAccountRepository) {
        this.userAccountRepository = userAccountRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        boolean loginRequest =
                "/login".equals(request.getServletPath())
                        && "POST".equalsIgnoreCase(request.getMethod());

        if (!loginRequest) {
            filterChain.doFilter(request, response);
            return;
        }

        String email = request.getParameter("email");
        String expectedRole = request.getParameter("expectedRole");

        if (email == null || email.isBlank()
                || expectedRole == null || expectedRole.isBlank()) {

            response.sendRedirect(
                    request.getContextPath() + "/login/patient?error"
            );
            return;
        }

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        UserRole selectedRole;

        try {
            selectedRole = UserRole.valueOf(
                    expectedRole.trim().toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException exception) {
            response.sendRedirect(
                    request.getContextPath() + "/login/patient?error"
            );
            return;
        }

        UserAccount account = userAccountRepository
                .findByEmail(normalizedEmail)
                .orElse(null);

        if (account != null) {

            UserRole actualRole = account.getRole();

            if (actualRole == null || actualRole != selectedRole) {

                String loginPage =
                        "/login/" + selectedRole.name().toLowerCase(Locale.ROOT);

                response.sendRedirect(
                        request.getContextPath() + loginPage + "?role"
                );
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}
