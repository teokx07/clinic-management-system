
package com.clinic.management.clinicaltest.dto;

import java.util.List;

public record OrderClinicalTestsRequest(
        List<Long> clinicalTestTypeIds
) {
}
