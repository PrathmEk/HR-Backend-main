package com.hrbackend.auth.controller;

import com.hrbackend.auth.dto.*;
import com.hrbackend.auth.service.LeaveService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for Leave Management.
 *
 * Access:
 * - Apply/Cancel/My Leaves/Balance: Any authenticated user
 * - Approve/Reject/Pending: MANAGER or ADMIN
 */
@RestController
@RequestMapping("/leave")
public class LeaveController {

    private static final Logger log = LoggerFactory.getLogger(LeaveController.class);
    private final LeaveService leaveService;

    public LeaveController(LeaveService leaveService) {
        this.leaveService = leaveService;
    }

    /**
     * POST /leave/apply — Apply for leave.
     */
    @PostMapping("/apply")
    @PreAuthorize("hasAuthority('leave:apply')")
    public ResponseEntity<ApiResponse<LeaveResponse>> applyLeave(
            @Valid @RequestBody LeaveApplyRequest request) {
        log.info("Leave apply: emp={}, type={}", request.getEmployeeId(), request.getLeaveType());
        LeaveResponse response = leaveService.applyLeave(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Leave applied successfully", response));
    }

    /**
     * GET /leave/my?employeeId={id} — Get my leave requests.
     */
    @GetMapping("/my")
    @PreAuthorize("hasAuthority('leave:view')")
    public ResponseEntity<ApiResponse<PagedResponse<LeaveResponse>>> getMyLeaves(
            @RequestParam Long employeeId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PagedResponse<LeaveResponse> response = leaveService.getMyLeaves(employeeId, page, size);
        return ResponseEntity.ok(ApiResponse.success("Leave requests retrieved", response));
    }

    /**
     * GET /leave/pending — Get all pending leave requests (MANAGER/ADMIN).
     */
    @GetMapping("/pending")
    @PreAuthorize("hasAuthority('leave:approve')")
    public ResponseEntity<ApiResponse<PagedResponse<LeaveResponse>>> getPendingLeaves(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PagedResponse<LeaveResponse> response = leaveService.getPendingLeaves(page, size);
        return ResponseEntity.ok(ApiResponse.success("Pending leaves retrieved", response));
    }

    /**
     * PUT /leave/{id}/approve?approverId={id} — Approve leave (MANAGER/ADMIN).
     */
    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('leave:approve')")
    public ResponseEntity<ApiResponse<LeaveResponse>> approveLeave(
            @PathVariable Long id,
            @RequestParam Long approverId,
            @RequestParam(required = false) String remarks) {
        log.info("Approve leave ID: {} by {}", id, approverId);
        LeaveResponse response = leaveService.approveLeave(id, approverId, remarks);
        return ResponseEntity.ok(ApiResponse.success("Leave approved", response));
    }

    /**
     * PUT /leave/{id}/reject?rejectedBy={id} — Reject leave (MANAGER/ADMIN).
     */
    @PutMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('leave:approve')")
    public ResponseEntity<ApiResponse<LeaveResponse>> rejectLeave(
            @PathVariable Long id,
            @RequestParam Long rejectedBy,
            @RequestParam(required = false) String remarks) {
        log.info("Reject leave ID: {} by {}", id, rejectedBy);
        LeaveResponse response = leaveService.rejectLeave(id, rejectedBy, remarks);
        return ResponseEntity.ok(ApiResponse.success("Leave rejected", response));
    }

    /**
     * PUT /leave/{id}/cancel?employeeId={id} — Cancel own leave.
     */
    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('leave:apply')")
    public ResponseEntity<ApiResponse<LeaveResponse>> cancelLeave(
            @PathVariable Long id,
            @RequestParam Long employeeId) {
        log.info("Cancel leave ID: {} by employee {}", id, employeeId);
        LeaveResponse response = leaveService.cancelLeave(id, employeeId);
        return ResponseEntity.ok(ApiResponse.success("Leave cancelled", response));
    }

    /**
     * GET /leave/balance?employeeId={id}&year=2026 — Get leave balance.
     */
    @GetMapping("/balance")
    @PreAuthorize("hasAuthority('leave:view')")
    public ResponseEntity<ApiResponse<LeaveBalanceResponse>> getBalance(
            @RequestParam Long employeeId,
            @RequestParam(defaultValue = "2026") int year) {
        LeaveBalanceResponse response = leaveService.getLeaveBalance(employeeId, year);
        return ResponseEntity.ok(ApiResponse.success("Leave balance retrieved", response));
    }
}
