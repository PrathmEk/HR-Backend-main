package com.hrbackend.auth.controller;

import com.hrbackend.auth.dto.*;
import com.hrbackend.auth.service.ReportService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for Reports.
 * All report endpoints require ADMIN or MANAGER access.
 */
@RestController
@RequestMapping("/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    /**
     * GET /reports/employees — Employee distribution report.
     * Optional filter: ?department=ENGINEERING
     */
    @GetMapping("/employees")
    @PreAuthorize("hasAuthority('employee:view')")
    public ResponseEntity<ApiResponse<EmployeeReportResponse>> getEmployeeReport(
            @RequestParam(required = false) String department) {
        EmployeeReportResponse response = reportService.getEmployeeReport(department);
        return ResponseEntity.ok(ApiResponse.success("Employee report generated", response));
    }

    /**
     * GET /reports/attendance — Attendance report for a single employee.
     * Required: ?employeeId=1&year=2026&month=4
     */
    @GetMapping("/attendance")
    @PreAuthorize("hasAuthority('attendance:view')")
    public ResponseEntity<ApiResponse<AttendanceReportResponse>> getAttendanceReport(
            @RequestParam Long employeeId,
            @RequestParam(defaultValue = "2026") int year,
            @RequestParam(defaultValue = "1") int month) {
        AttendanceReportResponse response = reportService.getAttendanceReport(employeeId, year, month);
        return ResponseEntity.ok(ApiResponse.success("Attendance report generated", response));
    }

    /**
     * GET /reports/attendance/department — Department attendance summary.
     * Required: ?department=ENGINEERING&year=2026&month=4
     */
    @GetMapping("/attendance/department")
    @PreAuthorize("hasAuthority('attendance:view')")
    public ResponseEntity<ApiResponse<AttendanceReportResponse>> getDeptAttendanceReport(
            @RequestParam String department,
            @RequestParam(defaultValue = "2026") int year,
            @RequestParam(defaultValue = "1") int month) {
        AttendanceReportResponse response = reportService.getDepartmentAttendanceReport(department, year, month);
        return ResponseEntity.ok(ApiResponse.success("Department attendance report generated", response));
    }

    /**
     * GET /reports/payroll — Monthly payroll summary.
     * Required: ?year=2026&month=4
     */
    @GetMapping("/payroll")
    @PreAuthorize("hasAuthority('payroll:view')")
    public ResponseEntity<ApiResponse<PayrollReportResponse>> getPayrollReport(
            @RequestParam(defaultValue = "2026") int year,
            @RequestParam(defaultValue = "1") int month) {
        PayrollReportResponse response = reportService.getPayrollReport(year, month);
        return ResponseEntity.ok(ApiResponse.success("Payroll report generated", response));
    }

    /**
     * GET /reports/payroll/employee — Yearly payroll for a specific employee.
     * Required: ?employeeId=1&year=2026
     */
    @GetMapping("/payroll/employee")
    @PreAuthorize("hasAuthority('payroll:view')")
    public ResponseEntity<ApiResponse<PayrollReportResponse>> getEmployeePayrollReport(
            @RequestParam Long employeeId,
            @RequestParam(defaultValue = "2026") int year) {
        PayrollReportResponse response = reportService.getEmployeePayrollReport(employeeId, year);
        return ResponseEntity.ok(ApiResponse.success("Employee payroll report generated", response));
    }
}
