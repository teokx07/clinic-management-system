
package com.clinic.management.common.exception;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Object handleValidationException(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        String message = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .findFirst()
                .map(org.springframework.validation.FieldError::getDefaultMessage)
                .orElse("Invalid request.");

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                message,
                request
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Object handleMalformedJsonException(
            HttpMessageNotReadableException ex,
            HttpServletRequest request
    ) {
        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "Invalid or malformed request body.",
                request
        );
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public Object handleMissingParameterException(
            MissingServletRequestParameterException ex,
            HttpServletRequest request
    ) {
        String message = "Required parameter '"
                + ex.getParameterName()
                + "' is missing.";

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                message,
                request
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Object handleTypeMismatchException(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request
    ) {
        String message = "Invalid value for parameter '"
                + ex.getName()
                + "'.";

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                message,
                request
        );
    }

    @ExceptionHandler(ResponseStatusException.class)
    public Object handleResponseStatusException(
            ResponseStatusException ex,
            HttpServletRequest request
    ) {
        HttpStatus status = HttpStatus.valueOf(
                ex.getStatusCode().value()
        );

        String message = ex.getReason() != null
                ? ex.getReason()
                : status.getReasonPhrase();

        return buildErrorResponse(status, message, request);
    }


    @ExceptionHandler(DataIntegrityViolationException.class)
    public Object handleDataIntegrityViolation(
            DataIntegrityViolationException ex,
            HttpServletRequest request
    ) {
        log.warn("Data integrity conflict while processing request: {} {}",
                request.getMethod(),
                request.getRequestURI());

        Throwable cause = org.springframework.core.NestedExceptionUtils
                .getMostSpecificCause(ex);

        String causeMessage = cause.getMessage() != null
                ? cause.getMessage().toLowerCase()
                : "";

        String message = getDataIntegrityErrorMessage(causeMessage);

        return buildErrorResponse(
                HttpStatus.CONFLICT,
                message,
                request
        );
    }

    private String getDataIntegrityErrorMessage(String causeMessage) {
        if (causeMessage.contains("uq_patients_phone")) {
            return "This phone number is already registered.";
        } else if (causeMessage.contains("uq_patients_email")) {
            return "This email address is already registered.";
        } else if (causeMessage.contains("uq_medications_name_unit")) {
            return "A medication with this name and unit already exists.";
        } else if (causeMessage.contains("uq_bills_appointment")) {
            return "A bill already exists for this appointment.";
        }

        return "The request conflicts with existing data.";
    }

    @ExceptionHandler(org.springframework.web.HttpMediaTypeNotSupportedException.class)
    public Object handleUnsupportedMediaType(
            HttpServletRequest request
    ) {
        return buildErrorResponse(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "The requested content type is not supported.",
                request
        );
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public Object handleNotFoundException(
            NoResourceFoundException ex,
            HttpServletRequest request
    ) {
        return buildErrorResponse(
                HttpStatus.NOT_FOUND,
                "The requested page or resource could not be found.",
                request
        );
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Object handleMethodNotSupportedException(
            HttpRequestMethodNotSupportedException ex,
            HttpServletRequest request
    ) {
        return buildErrorResponse(
                HttpStatus.METHOD_NOT_ALLOWED,
                "The requested HTTP method is not supported.",
                request
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public Object handleIllegalArgumentException(
            IllegalArgumentException ex,
            HttpServletRequest request
    ) {
        String message = ex.getMessage();

        if (message == null || message.isBlank()) {
            message = "Invalid request.";
        }

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                message,
                request
        );
    }

    @ExceptionHandler(IllegalStateException.class)
    public Object handleIllegalStateException(
            IllegalStateException ex,
            HttpServletRequest request
    ) {
        return buildErrorResponse(
                HttpStatus.CONFLICT,
                "The requested operation cannot be completed.",
                request
        );
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public Object handleEntityNotFoundException(
            EntityNotFoundException ex,
            HttpServletRequest request
    ) {
        String message = ex.getMessage();

        if (message == null || message.isBlank()) {
            message = "The requested resource could not be found.";
        }

        return buildErrorResponse(
                HttpStatus.NOT_FOUND,
                message,
                request
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public Object handleAccessDeniedException(
            AccessDeniedException ex,
            HttpServletRequest request
    ) {
        return buildErrorResponse(
                HttpStatus.FORBIDDEN,
                "You do not have permission to perform this action.",
                request
        );
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    public Object handlePessimisticLockingFailure(
            PessimisticLockingFailureException ex,
            HttpServletRequest request
    ) {
        log.warn(
                "Database lock conflict while processing request: {} {}",
                request.getMethod(),
                request.getRequestURI()
        );

        return buildErrorResponse(
                HttpStatus.CONFLICT,
                "Another request is currently updating this data. Please try again.",
                request
        );
    }

    @ExceptionHandler(TransientDataAccessException.class)
    public Object handleTransientDataAccessException(
            TransientDataAccessException ex,
            HttpServletRequest request
    ) {
        log.error(
                "Temporary database error while processing request: {} {}",
                request.getMethod(),
                request.getRequestURI(),
                ex
        );

        return buildErrorResponse(
                HttpStatus.SERVICE_UNAVAILABLE,
                "The database is temporarily unavailable. Please try again later.",
                request
        );
    }

    @ExceptionHandler(Exception.class)
    public Object handleGeneralException(
            Exception ex,
            HttpServletRequest request
    ) {
        log.error(
                "Unexpected error occurred while processing request: {} {}",
                request.getMethod(),
                request.getRequestURI(),
                ex
        );

        return buildErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred. Please try again later.",
                request
        );
    }

    private Object buildErrorResponse(
            HttpStatus status,
            String message,
            HttpServletRequest request
    ) {
        if (request.getServletPath().startsWith("/api/")) {
            ApiErrorResponse error = new ApiErrorResponse(
                    status.value(),
                    message,
                    LocalDateTime.now()
            );

            return ResponseEntity.status(status).body(error);
        }

        ModelAndView modelAndView =
                new ModelAndView("error/general-error");

        modelAndView.setStatus(status);
        modelAndView.addObject("status", status.value());
        modelAndView.addObject("message", message);

        return modelAndView;
    }
}
