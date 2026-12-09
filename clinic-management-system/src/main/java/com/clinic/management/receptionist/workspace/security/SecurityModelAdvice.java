package com.clinic.management.receptionist.workspace.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Makes the CSRF token, logged-in name and current URI available to every Thymeleaf page. */
@ControllerAdvice(basePackages = "com.clinic.management.receptionist")
public class SecurityModelAdvice {

    @ModelAttribute("csrfToken")
    public String csrfToken(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object token = session == null ? null : session.getAttribute(AuthInterceptor.SESSION_CSRF);
        return token instanceof String ? (String) token : null;
    }

    @ModelAttribute("loggedInName")
    public String loggedInName(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object name = session == null ? null : session.getAttribute(AuthInterceptor.SESSION_USER_NAME);
        return name instanceof String ? (String) name : null;
    }

    @ModelAttribute("requestUri")
    public String requestUri(HttpServletRequest request) {
        return request.getRequestURI();
    }
}
