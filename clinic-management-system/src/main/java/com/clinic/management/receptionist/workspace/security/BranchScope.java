package com.clinic.management.receptionist.workspace.security;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

/** The logged-in receptionist only works with data of the branch he/she is assigned to. */
@Component
public class BranchScope {

    /** Branch id of the logged-in receptionist, or null when unknown (then nothing is filtered). */
    public Long current() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes a)) {
            return null;
        }
        HttpSession s = a.getRequest().getSession(false);
        Object v = s == null ? null : s.getAttribute(AuthInterceptor.SESSION_BRANCH_ID);
        return v instanceof Long l ? l : null;
    }

    public boolean allows(Long branchId) {
        Long c = current();
        return c == null || c.equals(branchId);
    }

    /** Shows the normal "not found" page for data of another branch. */
    public void require(Long branchId) {
        if (!allows(branchId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found in your branch.");
        }
    }
}
