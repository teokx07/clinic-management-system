
package com.clinic.management.config;

import com.clinic.management.account.repository.UserAccountRepository;
import com.clinic.management.account.service.AccountService;
import com.clinic.management.common.enums.UserRole;
import com.clinic.management.security.CustomUserDetails;
import com.clinic.management.security.CustomUserDetailsService;
import com.clinic.management.security.RoleBasedAccessDeniedHandler;
import com.clinic.management.security.RoleBasedAuthenticationEntryPoint;
import com.clinic.management.security.RoleLoginFilter;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.util.Locale;

@Configuration
public class SecurityConfig {

    private final RoleBasedAccessDeniedHandler accessDeniedHandler;
    private final RoleBasedAuthenticationEntryPoint authenticationEntryPoint;
    private final UserAccountRepository userAccountRepository;
    private final AccountService accountService;

    public SecurityConfig(
            RoleBasedAccessDeniedHandler accessDeniedHandler,
            RoleBasedAuthenticationEntryPoint authenticationEntryPoint,
            UserAccountRepository userAccountRepository,
            AccountService accountService
    ) {
        this.accessDeniedHandler = accessDeniedHandler;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.userAccountRepository = userAccountRepository;
        this.accountService = accountService;
    }

    @Bean
    public AuthenticationProvider authenticationProvider(
            CustomUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder
    ) {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return provider;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AuthenticationProvider authenticationProvider,
            PasswordEncoder passwordEncoder
    ) throws Exception {

        http
                .authenticationProvider(authenticationProvider)

                .authorizeHttpRequests(auth -> auth

                        // Public pages
                        .requestMatchers(
                                "/",
                                "/login/**",
                                "/register",
                                "/register/**",
                                "/verify-email",
                                "/verify-email-change",
                                "/resend-verification",
                                "/resend-verification/**",
                                "/reset-password",
                                "/reset-password/**",
                                "/forgot-password",
                                "/forgot-password/**",

                                // Patient account linking
                                "/link-patient-account",
                                "/link-patient-account/**",

                                "/error/access-denied",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/error"
                        ).permitAll()

                        // Patient pages and APIs
                        .requestMatchers("/patient/**", "/api/patient/**")
                        .hasRole("PATIENT")

                        // Doctor pages and APIs
                        .requestMatchers("/doctor/**", "/api/doctor/**")
                        .hasRole("DOCTOR")

                        // Receptionist pages and APIs
                        .requestMatchers("/receptionist/**", "/api/receptionist/**")
                        .hasRole("RECEPTIONIST")

                        // Clinical test APIs — doctors and receptionists only
                        .requestMatchers("/api/clinical-tests/**")
                        .hasAnyRole("DOCTOR", "RECEPTIONIST")

                        // Other pages require authentication
                        .anyRequest().authenticated()
                )

                .addFilterBefore(
                        new RoleLoginFilter(userAccountRepository),
                        UsernamePasswordAuthenticationFilter.class
                )

                .formLogin(form -> form
                        .loginPage("/login/patient")
                        .loginProcessingUrl("/login")
                        .usernameParameter("email")
                        .passwordParameter("password")

                        // Handle successful authentication
                        .successHandler((request, response, authentication) -> {

                            if (authentication.getPrincipal()
                                    instanceof CustomUserDetails userDetails) {

                                accountService.resetLoginFailures(
                                        userDetails.getId()
                                );
                            }

                            boolean isPatient =
                                    authentication.getAuthorities().stream()
                                            .anyMatch(authority ->
                                                    authority.getAuthority()
                                                            .equals("ROLE_PATIENT"));

                            boolean isDoctor =
                                    authentication.getAuthorities().stream()
                                            .anyMatch(authority ->
                                                    authority.getAuthority()
                                                            .equals("ROLE_DOCTOR"));

                            boolean isReceptionist =
                                    authentication.getAuthorities().stream()
                                            .anyMatch(authority ->
                                                    authority.getAuthority()
                                                            .equals("ROLE_RECEPTIONIST"));

                            if (isPatient) {
                                response.sendRedirect(
                                        request.getContextPath()
                                                + "/patient/dashboard");
                            } else if (isDoctor) {
                                response.sendRedirect(
                                        request.getContextPath()
                                                + "/doctor/dashboard");
                            } else if (isReceptionist) {
                                response.sendRedirect(
                                        request.getContextPath()
                                                + "/receptionist/dashboard");
                            } else {
                                response.sendRedirect(
                                        request.getContextPath() + "/");
                            }
                        })

                        // Handle failed authentication
                        .failureHandler((request, response, exception) -> {

                            if (exception instanceof BadCredentialsException) {

                                accountService.recordFailedLoginByEmail(
                                        request.getParameter("email")
                                );
                            }

                            String expectedRole =
                                    request.getParameter("expectedRole");

                            String loginPage = "/login/patient";

                            if (expectedRole != null) {

                                String normalizedRole =
                                        expectedRole.trim()
                                                .toUpperCase(Locale.ROOT);

                                if (normalizedRole.equals("DOCTOR")) {
                                    loginPage = "/login/doctor";
                                } else if (normalizedRole.equals("RECEPTIONIST")) {
                                    loginPage = "/login/receptionist";
                                }
                            }

                            // Only show resend verification for a patient
                            // whose password was correct but account is inactive.
                            if (exception instanceof DisabledException
                                    && "/login/patient".equals(loginPage)) {

                                String email = request.getParameter("email");

                                if (email != null && !email.isBlank()) {

                                    var account = userAccountRepository.findByEmail(
                                            email.trim().toLowerCase(Locale.ROOT)
                                    ).orElse(null);

                                    String password = request.getParameter("password");

                                    if (account != null
                                            && account.getRole() == UserRole.PATIENT
                                            && !account.isActive()
                                            && password != null
                                            && passwordEncoder.matches(
                                            password,
                                            account.getPasswordHash()
                                    )) {

                                        // Store a short-lived, server-side resend authorization.
                                        HttpSession session = request.getSession(true);

                                        session.setAttribute(
                                                "RESEND_VERIFICATION_ACCOUNT_ID",
                                                account.getUserAccountId()
                                        );

                                        session.setAttribute(
                                                "RESEND_VERIFICATION_TIMESTAMP",
                                                System.currentTimeMillis()
                                        );

                                        response.sendRedirect(
                                                request.getContextPath()
                                                        + "/login/patient?unverified"
                                        );
                                        return;
                                    }
                                }
                            }

                            response.sendRedirect(
                                    request.getContextPath()
                                            + loginPage + "?error"
                            );
                        })

                        .permitAll()
                )

                .exceptionHandling(exception -> exception
                        .accessDeniedHandler(accessDeniedHandler)
                        .authenticationEntryPoint(authenticationEntryPoint)
                )

                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                );

        return http.build();
    }
}
