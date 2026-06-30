package com.hrbackend.auth.controller;

import com.hrbackend.auth.dto.*;
import com.hrbackend.auth.service.PayrollService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for Payroll management.
 * Run payroll / Generate payslip: ADMIN only
 * View payroll: Any authenticated user
 */
@RestController
@RequestMapping("/payroll")
public class PayrollController {

    private final PayrollService payrollService;

    public PayrollController(PayrollService payrollService) {
        this.payrollService = payrollService;
    }

    /**
     * POST /payroll/run — Run payroll for an employee.
     * ADMIN only.
     */
    @PostMapping("/run")
    @PreAuthorize("hasAuthority('payroll:run')")
    public ResponseEntity<ApiResponse<PayrollResponse>> runPayroll(
            @Valid @RequestBody PayrollRunRequest request) {
        PayrollResponse response = payrollService.runPayroll(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Payroll generated successfully", response));
    }

    /**
     * GET /payroll/{employeeId} — Get payroll history.
     */
    @GetMapping("/{employeeId}")
    @PreAuthorize("hasAuthority('payroll:view')")
    public ResponseEntity<ApiResponse<PagedResponse<PayrollResponse>>> getHistory(
            @PathVariable Long employeeId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PagedResponse<PayrollResponse> response = payrollService.getPayrollHistory(employeeId, page, size);
        return ResponseEntity.ok(ApiResponse.success("Payroll history retrieved", response));
    }

    /**
     * GET /payroll/{employeeId}/{year}/{month} — Get payslip for a specific month.
     */
    @GetMapping("/{employeeId}/{year}/{month}")
    @PreAuthorize("hasAuthority('payroll:view')")
    public ResponseEntity<ApiResponse<PayrollResponse>> getPayslip(
            @PathVariable Long employeeId,
            @PathVariable Integer year,
            @PathVariable Integer month) {
        PayrollResponse response = payrollService.getPayslip(employeeId, year, month);
        return ResponseEntity.ok(ApiResponse.success("Payslip retrieved", response));
    }

    /**
     * PUT /payroll/{id}/pay — Mark payroll as paid. ADMIN only.
     */
    @PutMapping("/{id}/pay")
    @PreAuthorize("hasAuthority('payroll:run')")
    public ResponseEntity<ApiResponse<PayrollResponse>> markAsPaid(@PathVariable Long id) {
        PayrollResponse response = payrollService.markAsPaid(id);
        return ResponseEntity.ok(ApiResponse.success("Payroll marked as paid", response));
    }
}
