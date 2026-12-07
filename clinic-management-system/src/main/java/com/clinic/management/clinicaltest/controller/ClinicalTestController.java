
package com.clinic.management.clinicaltest.controller;

import com.clinic.management.clinicaltest.dto.ClinicalTestTypeResponse;
import com.clinic.management.clinicaltest.dto.CorrectClinicalTestResultRequest;
import com.clinic.management.clinicaltest.dto.OrderClinicalTestsRequest;
import com.clinic.management.clinicaltest.dto.OrderedClinicalTestResponse;
import com.clinic.management.clinicaltest.dto.RecordClinicalTestResultRequest;
import com.clinic.management.clinicaltest.dto.TestResultHistoryResponse;
import com.clinic.management.clinicaltest.service.ClinicalTestTypeService;
import com.clinic.management.clinicaltest.service.OrderedTestService;
import com.clinic.management.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/clinical-tests")
public class ClinicalTestController {

    private final ClinicalTestTypeService clinicalTestTypeService;
    private final OrderedTestService orderedTestService;

    public ClinicalTestController(
            ClinicalTestTypeService clinicalTestTypeService,
            OrderedTestService orderedTestService
    ) {
        this.clinicalTestTypeService = clinicalTestTypeService;
        this.orderedTestService = orderedTestService;
    }

    @GetMapping("/types")
    public List<ClinicalTestTypeResponse> getClinicalTestTypes(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return clinicalTestTypeService.getActiveClinicalTestTypes(
                userDetails.getUserAccount()
        );
    }

    @PostMapping("/appointments/{appointmentId}")
    public List<OrderedClinicalTestResponse> orderClinicalTests(
            @PathVariable Long appointmentId,
            @RequestBody OrderClinicalTestsRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return orderedTestService.orderClinicalTests(
                appointmentId,
                request,
                userDetails.getUserAccount()
        );
    }

    @GetMapping("/appointments/{appointmentId}")
    public List<OrderedClinicalTestResponse> getAppointmentTests(
            @PathVariable Long appointmentId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return orderedTestService.getAppointmentTests(
                appointmentId,
                userDetails.getUserAccount()
        );
    }

    @GetMapping("/receptionist/branch")
    public List<OrderedClinicalTestResponse> getBranchTests(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return orderedTestService.getBranchTests(userDetails.getUserAccount());
    }

    @PostMapping("/{orderedTestId}/result")
    public OrderedClinicalTestResponse recordTestResult(
            @PathVariable Long orderedTestId,
            @RequestBody RecordClinicalTestResultRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return orderedTestService.recordTestResult(
                orderedTestId,
                request,
                userDetails.getUserAccount()
        );
    }

    @PutMapping("/{orderedTestId}/result")
    public OrderedClinicalTestResponse correctTestResult(
            @PathVariable Long orderedTestId,
            @RequestBody CorrectClinicalTestResultRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return orderedTestService.correctTestResult(
                orderedTestId,
                request,
                userDetails.getUserAccount()
        );
    }

    @PostMapping("/{orderedTestId}/review")
    public OrderedClinicalTestResponse reviewTestResult(
            @PathVariable Long orderedTestId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return orderedTestService.reviewTestResult(
                orderedTestId,
                userDetails.getUserAccount()
        );
    }

    @GetMapping("/{orderedTestId}/history")
    public List<TestResultHistoryResponse> getTestResultHistory(
            @PathVariable Long orderedTestId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return orderedTestService.getTestResultHistory(
                orderedTestId,
                userDetails.getUserAccount()
        );
    }
}
