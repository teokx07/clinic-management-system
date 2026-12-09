package com.clinic.management.receptionist.workspace.common;

/**
 * Thrown by services when a business rule is broken (duplicate email, branch inactive, ...).
 * If {@code field} is set the controller attaches the message to that form field,
 * otherwise it is shown as a general error on the form.
 */
public class BusinessRuleException extends RuntimeException {

    private final String field;

    public BusinessRuleException(String message) {
        this(null, message);
    }

    public BusinessRuleException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
