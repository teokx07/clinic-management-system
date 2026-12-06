
package com.clinic.management.clinicaltest.dto;

public record CorrectClinicalTestResultRequest(
        String resultValue,
        String resultNotes,
        String changeReason
) {
}
