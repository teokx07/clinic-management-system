package com.clinic.management.billing.controller;

import com.clinic.management.billing.dto.BillResponse;
import com.clinic.management.billing.dto.CreateBillRequest;
import com.clinic.management.billing.service.BillService;
import com.clinic.management.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/receptionist/bills")
public class BillingApiController {

    private final BillService billService;

    public BillingApiController(BillService billService) {
        this.billService = billService;
    }

    @GetMapping
    public java.util.List<BillResponse> getBranchBills(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return billService.getBranchBills(userDetails.getUserAccount());
    }

    @PostMapping
    public BillResponse createBill(
            @Valid @RequestBody CreateBillRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return billService.createBill(request, userDetails.getUserAccount());
    }

    @GetMapping("/{billId}")
    public BillResponse getBill(
            @PathVariable Long billId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return billService.getBillById(billId, userDetails.getUserAccount());
    }

    @GetMapping("/appointments/{appointmentId}")
    public BillResponse getBillByAppointment(
            @PathVariable Long appointmentId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return billService.getBillByAppointmentId(
                appointmentId, userDetails.getUserAccount()
        );
    }
}
