
package com.clinic.management.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;

@Component
public class RoleBasedAccessDeniedHandler implements AccessDeniedHandler {

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception
    ) throws IOException, ServletException {

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);

        if (request.getServletPath().startsWith("/api/")) {
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");

            String timestamp = LocalDateTime.now().toString();

            response.getWriter().write(
                    "{\"status\":403,"
                            + "\"message\":\"You do not have permission to access this resource.\","
                            + "\"timestamp\":\"" + timestamp + "\"}"
            );

            return;
        }

        request.getRequestDispatcher("/error/access-denied")
                .forward(request, response);
    }
}
