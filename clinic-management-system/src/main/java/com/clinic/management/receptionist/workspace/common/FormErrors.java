package com.clinic.management.receptionist.workspace.common;

import org.springframework.validation.BindingResult;

public final class FormErrors {

    private FormErrors() {
    }

    /** Copies a business rule failure into the form's BindingResult. */
    public static void reject(BindingResult result, BusinessRuleException ex) {
        if (ex.getField() != null) {
            result.rejectValue(ex.getField(), "business.rule", ex.getMessage());
        } else {
            result.reject("business.rule", ex.getMessage());
        }
    }
}
