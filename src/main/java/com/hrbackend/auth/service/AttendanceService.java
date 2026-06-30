package com.hrbackend.auth.service;

import com.hrbackend.auth.dto.AttendanceResponse;
import com.hrbackend.auth.dto.PagedResponse;
import com.hrbackend.auth.entity.*;
import com.hrbackend.auth.exception.AuthException;
import com.hrbackend.auth.repository.AttendanceRepository;
import com.hrbackend.auth.repository.EmployeeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Service layer for Attendance operations.
 * Handles clock-in, clock-out, hours calculation, and edge cases.
 */
@Service
@Transactional
public class AttendanceService {

    private static final Logger log = LoggerFactory.getLogger(AttendanceService.class);

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;

    public AttendanceService(AttendanceRepository attendanceRepository,
                             EmployeeRepository employeeRepository) {
        this.attendanceRepository = attendanceRepository;
        this.employeeRepository = employeeRepository;
    }

    /**
     * Clock in an employee. Prevents duplicate clock-in for the same day.
     */
    public AttendanceResponse clockIn(Long employeeId) {
        // Validate employee exists and is active
        Employee employee = findActiveEmployee(employeeId);

        LocalDate today = LocalDate.now();

        // Prevent duplicate clock-in for today
        if (attendanceRepository.existsByEmployeeIdAndDate(employeeId, today)) {
            throw new AuthException("Employee already clocked in today. Cannot clock in again.");
        }

        Attendance attendance = Attendance.builder()
                .employee(employee)
                .date(today)
                .clockIn(LocalDateTime.now())
                .status(AttendanceStatus.CLOCKED_IN)
                .build();

        attendance = attendanceRepository.save(attendance);
        log.info("Employee {} clocked in at {}", employee.getName(), attendance.getClockIn());

        return mapToResponse(attendance);
    }

    /**
     * Clock out an employee. Calculates total working hours automatically.
     */
    public AttendanceResponse clockOut(Long employeeId) {
        // Validate employee exists
        findActiveEmployee(employeeId);

        LocalDate today = LocalDate.now();

        // Find today's open attendance record
        Attendance attendance = attendanceRepository
                .findByEmployeeIdAndDateAndStatus(employeeId, today, AttendanceStatus.CLOCKED_IN)
                .orElseThrow(() -> new AuthException(
                        "No active clock-in found for today. Please clock in first."));

        // Prevent double clock-out
        if (attendance.getClockOut() != null) {
            throw new AuthException("Employee already clocked out today.");
        }

        // Set clock-out time and calculate hours
        attendance.setClockOut(LocalDateTime.now());
        attendance.calculateTotalHours();
        attendance.setStatus(AttendanceStatus.CLOCKED_OUT);

        attendance = attendanceRepository.save(attendance);
        log.info("Employee {} clocked out. Worked {} hours", 
                attendance.getEmployee().getName(), attendance.getTotalHours());

        return mapToResponse(attendance);
    }

    /**
     * Get attendance history for an employee (paginated).
     */
    @Transactional(readOnly = true)
    public PagedResponse<AttendanceResponse> getAttendanceByEmployee(
            Long employeeId, int page, int size) {

        findActiveEmployee(employeeId);

        Pageable pageable = PageRequest.of(page, size);
        Page<Attendance> attendancePage = attendanceRepository
                .findByEmployeeIdOrderByDateDesc(employeeId, pageable);

        return PagedResponse.<AttendanceResponse>builder()
                .content(attendancePage.getContent().stream()
                        .map(this::mapToResponse).toList())
                .page(attendancePage.getNumber())
                .size(attendancePage.getSize())
                .totalElements(attendancePage.getTotalElements())
                .totalPages(attendancePage.getTotalPages())
                .first(attendancePage.isFirst())
                .last(attendancePage.isLast())
                .build();
    }

    /**
     * Get attendance records for an employee within a date range.
     */
    @Transactional(readOnly = true)
    public List<AttendanceResponse> getAttendanceByDateRange(
            Long employeeId, LocalDate startDate, LocalDate endDate) {

        findActiveEmployee(employeeId);

        if (startDate.isAfter(endDate)) {
            throw new AuthException("Start date cannot be after end date");
        }

        List<Attendance> records = attendanceRepository
                .findByEmployeeIdAndDateRange(employeeId, startDate, endDate);

        return records.stream().map(this::mapToResponse).toList();
    }

    /**
     * Get today's attendance status for an employee.
     */
    @Transactional(readOnly = true)
    public AttendanceResponse getTodayStatus(Long employeeId) {
        findActiveEmployee(employeeId);

        LocalDate today = LocalDate.now();

        return attendanceRepository
                .findByEmployeeIdAndDateAndStatus(employeeId, today, AttendanceStatus.CLOCKED_IN)
                .or(() -> attendanceRepository
                        .findByEmployeeIdAndDateAndStatus(employeeId, today, AttendanceStatus.CLOCKED_OUT))
                .map(this::mapToResponse)
                .orElseThrow(() -> new AuthException("No attendance record found for today"));
    }

    /**
     * Get monthly summary (total hours worked in a month).
     */
    @Transactional(readOnly = true)
    public Double getMonthlyHours(Long employeeId, int year, int month) {
        findActiveEmployee(employeeId);

        LocalDate startDate = LocalDate.of(year, month, 1);
        LocalDate endDate = startDate.withDayOfMonth(startDate.lengthOfMonth());

        return attendanceRepository.getTotalHoursInRange(employeeId, startDate, endDate,
                AttendanceStatus.CLOCKED_OUT);
    }

    // ==================== Private Helpers ====================

    private Employee findActiveEmployee(Long employeeId) {
        return employeeRepository.findByIdAndStatusNot(employeeId, EmployeeStatus.TERMINATED)
                .orElseThrow(() -> new AuthException("Employee not found with ID: " + employeeId));
    }

    private AttendanceResponse mapToResponse(Attendance attendance) {
        return AttendanceResponse.builder()
                .id(attendance.getId())
                .employeeId(attendance.getEmployee().getId())
                .employeeName(attendance.getEmployee().getName())
                .date(attendance.getDate())
                .clockIn(attendance.getClockIn())
                .clockOut(attendance.getClockOut())
                .totalHours(attendance.getTotalHours())
                .status(attendance.getStatus().name())
                .notes(attendance.getNotes())
                .build();
    }
}
