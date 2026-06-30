package com.hrbackend.auth.controller;

import com.hrbackend.auth.dto.ApiResponse;
import com.hrbackend.auth.dto.AttendanceResponse;
import com.hrbackend.auth.dto.PagedResponse;
import com.hrbackend.auth.service.AttendanceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/attendance")
public class AttendanceController {

    private static final Logger log = LoggerFactory.getLogger(AttendanceController.class);
    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping("/clock-in")
    @PreAuthorize("hasAuthority('attendance:mark')")
    public ResponseEntity<ApiResponse<AttendanceResponse>> clockIn(@RequestParam Long employeeId) {
        AttendanceResponse response = attendanceService.clockIn(employeeId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Clocked in successfully", response));
    }

    @PostMapping("/clock-out")
    @PreAuthorize("hasAuthority('attendance:mark')")
    public ResponseEntity<ApiResponse<AttendanceResponse>> clockOut(@RequestParam Long employeeId) {
        AttendanceResponse response = attendanceService.clockOut(employeeId);
        return ResponseEntity.ok(ApiResponse.success("Clocked out successfully", response));
    }

    @GetMapping("/{employeeId}")
    @PreAuthorize("hasAuthority('attendance:view')")
    public ResponseEntity<ApiResponse<PagedResponse<AttendanceResponse>>> getAttendance(
            @PathVariable Long employeeId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PagedResponse<AttendanceResponse> response = attendanceService.getAttendanceByEmployee(employeeId, page, size);
        return ResponseEntity.ok(ApiResponse.success("Attendance records retrieved", response));
    }

    @GetMapping("/{employeeId}/range")
    @PreAuthorize("hasAuthority('attendance:view')")
    public ResponseEntity<ApiResponse<List<AttendanceResponse>>> getByRange(
            @PathVariable Long employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        List<AttendanceResponse> response = attendanceService.getAttendanceByDateRange(employeeId, startDate, endDate);
        return ResponseEntity.ok(ApiResponse.success("Attendance records retrieved", response));
    }

    @GetMapping("/{employeeId}/today")
    @PreAuthorize("hasAuthority('attendance:view')")
    public ResponseEntity<ApiResponse<AttendanceResponse>> getTodayStatus(@PathVariable Long employeeId) {
        AttendanceResponse response = attendanceService.getTodayStatus(employeeId);
        return ResponseEntity.ok(ApiResponse.success("Today's attendance", response));
    }

    @GetMapping("/{employeeId}/monthly")
    @PreAuthorize("hasAuthority('attendance:view')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getMonthlyHours(
            @PathVariable Long employeeId, @RequestParam int year, @RequestParam int month) {
        Double totalHours = attendanceService.getMonthlyHours(employeeId, year, month);
        Map<String, Object> data = Map.of("employeeId", employeeId, "year", year, "month", month, "totalHoursWorked", totalHours);
        return ResponseEntity.ok(ApiResponse.success("Monthly hours retrieved", data));
    }
}
