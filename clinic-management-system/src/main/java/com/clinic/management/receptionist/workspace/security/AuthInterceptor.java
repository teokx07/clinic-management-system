package com.clinic.management.receptionist.workspace.security;

import com.clinic.management.receptionist.entity.Receptionist;
import com.clinic.management.receptionist.repository.ReceptionistRepository;
import com.clinic.management.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Objects;

/**
 * Connects the Receptionist pages to the team's Spring Security login.
 * Spring Security already checks the role (RECEPTIONIST) and the CSRF token; this interceptor only copies the
 * logged-in receptionist into the session values that the Receptionist pages use:
 * role, userName, staffId (receptionists.receptionist_id) and csrfToken (= Spring Security's token, so every
 * hidden "_csrf" field in the pages is accepted).
 */
public class AuthInterceptor implements HandlerInterceptor {

    public static final String SESSION_ROLE = "role";
    public static final String SESSION_USER_NAME = "userName";
    public static final String SESSION_STAFF_ID = "staffId";
    public static final String SESSION_CSRF = "csrfToken";
    public static final String SESSION_USER_ACCOUNT = "rcptUserAccountId";
    public static final String ROLE_RECEPTIONIST = "RECEPTIONIST";

    private final ReceptionistRepository receptionistRepository;

    public AuthInterceptor(ReceptionistRepository receptionistRepository) {
        this.receptionistRepository = receptionistRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean receptionist = auth != null && auth.getPrincipal() instanceof CustomUserDetails
                && auth.getAuthorities().stream().anyMatch(a -> "ROLE_RECEPTIONIST".equals(a.getAuthority()));
        if (!receptionist) {
            response.sendRedirect(request.getContextPath() + "/login/receptionist");
            return false;
        }
        CustomUserDetails user = (CustomUserDetails) auth.getPrincipal();
        HttpSession session = request.getSession();

        Object token = request.getAttribute(CsrfToken.class.getName());
        if (token == null) {
            token = request.getAttribute("_csrf");
        }
        if (token instanceof CsrfToken csrf) {
            session.setAttribute(SESSION_CSRF, csrf.getToken());
        }

        if (!Objects.equals(session.getAttribute(SESSION_USER_ACCOUNT), user.getUserAccountId())
                || session.getAttribute(SESSION_STAFF_ID) == null) {
            Receptionist profile = receptionistRepository
                    .findByUserAccountUserAccountId(user.getUserAccountId()).orElse(null);
            session.setAttribute(SESSION_USER_ACCOUNT, user.getUserAccountId());
            session.setAttribute(SESSION_STAFF_ID,
                    profile != null ? profile.getReceptionistId() : user.getUserAccountId());
            session.setAttribute(SESSION_USER_NAME, profile != null ? profile.getFullName() : user.getUsername());
        }
        session.setAttribute(SESSION_ROLE, ROLE_RECEPTIONIST);
        return true;
    }
}
