package com.hrbackend.auth.service;

import com.hrbackend.auth.dto.DashboardResponse;
import com.hrbackend.auth.entity.*;
import com.hrbackend.auth.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Dashboard service — aggregates all key HR metrics.
 */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final Logger log = LoggerFactory.getLogger(DashboardService.class);

    private final EmployeeRepository employeeRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final PayrollRepository payrollRepository;

    public DashboardService(EmployeeRepository employeeRepository,
                             AttendanceRepository attendanceRepository,
                             LeaveRequestRepository leaveRequestRepository,
                             PayrollRepository payrollRepository) {
        this.employeeRepository = employeeRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.payrollRepository = payrollRepository;
    }

    /**
     * Build the full dashboard summary.
     */
    public DashboardResponse getDashboardSummary() {
        log.info("Building dashboard summary");

        return DashboardResponse.builder()
                .totalEmployees(getTotalEmployees())
                .activeEmployees(getActiveEmployees())
                .terminatedEmployees(getTerminatedEmployees())
                .employeesByDepartment(getEmployeesByDepartment())
                .employeesByRole(getEmployeesByRole())
                .attendanceToday(buildAttendanceToday())
                .leaveStats(buildLeaveStats())
                .payrollStats(buildPayrollStats())
                .build();
    }

    // ==================== Employee Stats ====================

    private long getTotalEmployees() {
        return employeeRepository.count();
    }

    private long getActiveEmployees() {
        return employeeRepository.countByStatus(EmployeeStatus.ACTIVE);
    }

    private long getTerminatedEmployees() {
        return employeeRepository.countByStatus(EmployeeStatus.TERMINATED);
    }

    private Map<String, Long> getEmployeesByDepartment() {
        List<Employee> active = employeeRepository.findAllByStatusNot(EmployeeStatus.TERMINATED);
        return active.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getDepartment().name(),
                        LinkedHashMap::new,
                        Collectors.counting()));
    }

    private Map<String, Long> getEmployeesByRole() {
        List<Employee> active = employeeRepository.findAllByStatusNot(EmployeeStatus.TERMINATED);
        return active.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getRole().name(),
                        LinkedHashMap::new,
                        Collectors.counting()));
    }

    // ==================== Attendance Today ====================

    private DashboardResponse.AttendanceToday buildAttendanceToday() {
        LocalDate today = LocalDate.now();
        long activeEmps = employeeRepository.countByStatus(EmployeeStatus.ACTIVE);

        long clockedIn = attendanceRepository.countByDateAndStatus(today, AttendanceStatus.CLOCKED_IN);
        long clockedOut = attendanceRepository.countByDateAndStatus(today, AttendanceStatus.CLOCKED_OUT);
        long totalPresent = clockedIn + clockedOut;
        long absent = Math.max(0, activeEmps - totalPresent);

        double percentage = activeEmps > 0
                ? Math.round((double) totalPresent / activeEmps * 10000.0) / 100.0
                : 0;

        return DashboardResponse.AttendanceToday.builder()
                .date(today.toString())
                .totalClockedIn(clockedIn)
                .totalClockedOut(clockedOut)
                .totalAbsent(absent)
                .attendancePercentage(percentage)
                .build();
    }

    // ==================== Leave Stats ====================

    private DashboardResponse.LeaveStats buildLeaveStats() {
        long pending = leaveRequestRepository.countByStatus(LeaveStatus.PENDING);

        // This month's range
        LocalDate now = LocalDate.now();
        LocalDateTime monthStart = now.withDayOfMonth(1).atStartOfDay();
        LocalDateTime monthEnd = now.withDayOfMonth(now.lengthOfMonth()).atTime(23, 59, 59);

        long approvedThisMonth = leaveRequestRepository
                .countByStatusAndCreatedAtBetween(LeaveStatus.APPROVED, monthStart, monthEnd);
        long rejectedThisMonth = leaveRequestRepository
                .countByStatusAndCreatedAtBetween(LeaveStatus.REJECTED, monthStart, monthEnd);

        return DashboardResponse.LeaveStats.builder()
                .pendingRequests(pending)
                .approvedThisMonth(approvedThisMonth)
                .rejectedThisMonth(rejectedThisMonth)
                .totalThisMonth(approvedThisMonth + rejectedThisMonth + pending)
                .build();
    }

    // ==================== Payroll Stats ====================

    private DashboardResponse.PayrollStats buildPayrollStats() {
        LocalDate now = LocalDate.now();
        int year = now.getYear();
        int month = now.getMonthValue();

        List<Payroll> payrolls = payrollRepository.findByYearAndMonth(year, month);

        double totalGross = payrolls.stream().mapToDouble(Payroll::getGrossSalary).sum();
        double totalNet = payrolls.stream().mapToDouble(Payroll::getNetSalary).sum();
        double avgNet = payrolls.size() > 0 ? Math.round(totalNet / payrolls.size() * 100.0) / 100.0 : 0;

        long paidCount = payrollRepository.countByYearAndMonthAndPayrollStatus(year, month, PayrollStatus.PAID);
        long generatedCount = payrollRepository.countByYearAndMonthAndPayrollStatus(year, month, PayrollStatus.GENERATED);

        return DashboardResponse.PayrollStats.builder()
                .year(year)
                .month(month)
                .monthName(Month.of(month).name())
                .totalPayrolls(payrolls.size())
                .totalGrossPaid(Math.round(totalGross * 100.0) / 100.0)
                .totalNetPaid(Math.round(totalNet * 100.0) / 100.0)
                .averageNetSalary(avgNet)
                .paidCount(paidCount)
                .pendingCount(generatedCount)
                .build();
    }
}
