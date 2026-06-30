package com.hrbackend.auth.service;

import com.hrbackend.auth.dto.*;
import com.hrbackend.auth.entity.*;
import com.hrbackend.auth.exception.AuthException;
import com.hrbackend.auth.repository.AttendanceRepository;
import com.hrbackend.auth.repository.EmployeeRepository;
import com.hrbackend.auth.repository.PayrollRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Month;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Reporting service — aggregates data from Employee, Attendance, and Payroll.
 * All queries are read-only.
 */
@Service
@Transactional(readOnly = true)
public class ReportService {

    private static final Logger log = LoggerFactory.getLogger(ReportService.class);

    private final EmployeeRepository employeeRepository;
    private final AttendanceRepository attendanceRepository;
    private final PayrollRepository payrollRepository;

    public ReportService(EmployeeRepository employeeRepository,
                          AttendanceRepository attendanceRepository,
                          PayrollRepository payrollRepository) {
        this.employeeRepository = employeeRepository;
        this.attendanceRepository = attendanceRepository;
        this.payrollRepository = payrollRepository;
    }

    // ==================== Employee Report ====================

    /**
     * Generate employee report with distribution stats.
     * Optionally filtered by department.
     */
    public EmployeeReportResponse getEmployeeReport(String department) {
        List<Employee> employees;

        if (department != null && !department.isBlank()) {
            Department dept = parseDepartment(department);
            employees = employeeRepository.findAllByDepartmentAndStatusNot(dept, EmployeeStatus.TERMINATED);
        } else {
            employees = employeeRepository.findAllByStatusNot(EmployeeStatus.TERMINATED);
        }

        // Count by department
        Map<String, Long> byDept = employees.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getDepartment().name(),
                        LinkedHashMap::new,
                        Collectors.counting()));

        // Count by role
        Map<String, Long> byRole = employees.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getRole().name(),
                        LinkedHashMap::new,
                        Collectors.counting()));

        // Count by status
        Map<String, Long> byStatus = employees.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getStatus().name(),
                        LinkedHashMap::new,
                        Collectors.counting()));

        long terminated = employeeRepository.countByStatus(EmployeeStatus.TERMINATED);

        List<EmployeeResponse> empResponses = employees.stream()
                .map(e -> mapEmployeeToResponse(e))
                .toList();

        log.info("Employee report generated: {} active employees", employees.size());

        return EmployeeReportResponse.builder()
                .totalEmployees(employees.size() + terminated)
                .activeEmployees(employees.size())
                .terminatedEmployees(terminated)
                .byDepartment(byDept)
                .byRole(byRole)
                .byStatus(byStatus)
                .employees(empResponses)
                .build();
    }

    // ==================== Attendance Report ====================

    /**
     * Generate attendance report for an employee in a month.
     */
    public AttendanceReportResponse getAttendanceReport(Long employeeId, int year, int month) {
        Employee employee = findActiveEmployee(employeeId);

        LocalDate startDate = LocalDate.of(year, month, 1);
        LocalDate endDate = startDate.withDayOfMonth(startDate.lengthOfMonth());
        int workingDaysInMonth = endDate.getDayOfMonth(); // simplified

        List<Attendance> records = attendanceRepository
                .findByEmployeeIdAndDateRange(employeeId, startDate, endDate);

        long daysPresent = records.size();
        double totalHours = records.stream()
                .filter(a -> a.getTotalHours() != null)
                .mapToDouble(Attendance::getTotalHours)
                .sum();
        double avgHours = daysPresent > 0 ? Math.round(totalHours / daysPresent * 100.0) / 100.0 : 0;

        List<AttendanceResponse> attendanceResponses = records.stream()
                .map(a -> mapAttendanceToResponse(a))
                .toList();

        log.info("Attendance report: emp={}, {}/{}, days={}", employeeId, month, year, daysPresent);

        return AttendanceReportResponse.builder()
                .employeeId(employeeId)
                .employeeName(employee.getName())
                .department(employee.getDepartment().name())
                .year(year)
                .month(month)
                .totalDaysPresent(daysPresent)
                .totalDaysAbsent(workingDaysInMonth - daysPresent)
                .totalHoursWorked(Math.round(totalHours * 100.0) / 100.0)
                .averageHoursPerDay(avgHours)
                .records(attendanceResponses)
                .build();
    }

    /**
     * Generate department-wide attendance summary for a month.
     */
    public AttendanceReportResponse getDepartmentAttendanceReport(String department, int year, int month) {
        Department dept = parseDepartment(department);
        List<Employee> employees = employeeRepository.findAllByDepartmentAndStatusNot(dept, EmployeeStatus.TERMINATED);

        LocalDate startDate = LocalDate.of(year, month, 1);
        LocalDate endDate = startDate.withDayOfMonth(startDate.lengthOfMonth());

        List<AttendanceReportResponse.DepartmentSummary> summaries = employees.stream().map(emp -> {
            List<Attendance> records = attendanceRepository
                    .findByEmployeeIdAndDateRange(emp.getId(), startDate, endDate);
            long present = records.size();
            double hours = records.stream()
                    .filter(a -> a.getTotalHours() != null)
                    .mapToDouble(Attendance::getTotalHours)
                    .sum();
            return AttendanceReportResponse.DepartmentSummary.builder()
                    .department(dept.name())
                    .employeeCount(1)
                    .totalPresent(present)
                    .totalHours(Math.round(hours * 100.0) / 100.0)
                    .avgHoursPerEmployee(present > 0 ? Math.round(hours / present * 100.0) / 100.0 : 0)
                    .build();
        }).toList();

        // Aggregate
        long totalPresent = summaries.stream().mapToLong(AttendanceReportResponse.DepartmentSummary::getTotalPresent).sum();
        double totalHours = summaries.stream().mapToDouble(AttendanceReportResponse.DepartmentSummary::getTotalHours).sum();

        log.info("Dept attendance report: dept={}, {}/{}, employees={}", department, month, year, employees.size());

        return AttendanceReportResponse.builder()
                .department(dept.name())
                .year(year)
                .month(month)
                .totalDaysPresent(totalPresent)
                .totalHoursWorked(Math.round(totalHours * 100.0) / 100.0)
                .averageHoursPerDay(employees.size() > 0 ? Math.round(totalHours / employees.size() * 100.0) / 100.0 : 0)
                .departmentSummaries(summaries)
                .build();
    }

    // ==================== Payroll Report ====================

    /**
     * Generate payroll summary for a specific month.
     */
    public PayrollReportResponse getPayrollReport(int year, int month) {
        List<Payroll> payrolls = payrollRepository.findByYearAndMonth(year, month);

        if (payrolls.isEmpty()) {
            return PayrollReportResponse.builder()
                    .year(year)
                    .month(month)
                    .monthName(Month.of(month).name())
                    .totalPayrolls(0)
                    .totalGrossPaid(0)
                    .totalDeductions(0)
                    .totalNetPaid(0)
                    .averageNetSalary(0)
                    .build();
        }

        double totalGross = payrolls.stream().mapToDouble(Payroll::getGrossSalary).sum();
        double totalDeductions = payrolls.stream().mapToDouble(Payroll::getTotalDeductions).sum();
        double totalNet = payrolls.stream().mapToDouble(Payroll::getNetSalary).sum();
        double avgNet = Math.round(totalNet / payrolls.size() * 100.0) / 100.0;

        // Department breakdown
        Map<String, List<Payroll>> byDept = payrolls.stream()
                .collect(Collectors.groupingBy(p -> p.getEmployee().getDepartment().name()));

        List<PayrollReportResponse.DepartmentPayroll> deptBreakdown = byDept.entrySet().stream()
                .map(entry -> {
                    List<Payroll> deptPayrolls = entry.getValue();
                    double dGross = deptPayrolls.stream().mapToDouble(Payroll::getGrossSalary).sum();
                    double dDeductions = deptPayrolls.stream().mapToDouble(Payroll::getTotalDeductions).sum();
                    double dNet = deptPayrolls.stream().mapToDouble(Payroll::getNetSalary).sum();
                    return PayrollReportResponse.DepartmentPayroll.builder()
                            .department(entry.getKey())
                            .employeeCount(deptPayrolls.size())
                            .totalGross(Math.round(dGross * 100.0) / 100.0)
                            .totalDeductions(Math.round(dDeductions * 100.0) / 100.0)
                            .totalNet(Math.round(dNet * 100.0) / 100.0)
                            .avgNet(Math.round(dNet / deptPayrolls.size() * 100.0) / 100.0)
                            .build();
                }).toList();

        List<PayrollResponse> payrollResponses = payrolls.stream()
                .map(p -> mapPayrollToResponse(p))
                .toList();

        log.info("Payroll report: {}/{}, count={}, totalNet={}", month, year, payrolls.size(), totalNet);

        return PayrollReportResponse.builder()
                .year(year)
                .month(month)
                .monthName(Month.of(month).name())
                .totalPayrolls(payrolls.size())
                .totalGrossPaid(Math.round(totalGross * 100.0) / 100.0)
                .totalDeductions(Math.round(totalDeductions * 100.0) / 100.0)
                .totalNetPaid(Math.round(totalNet * 100.0) / 100.0)
                .averageNetSalary(avgNet)
                .payrolls(payrollResponses)
                .departmentBreakdown(deptBreakdown)
                .build();
    }

    /**
     * Get payroll summary for a specific employee across a year.
     */
    public PayrollReportResponse getEmployeePayrollReport(Long employeeId, int year) {
        Employee employee = findActiveEmployee(employeeId);
        List<Payroll> payrolls = payrollRepository.findByEmployeeIdAndYear(employeeId, year);

        double totalGross = payrolls.stream().mapToDouble(Payroll::getGrossSalary).sum();
        double totalDeductions = payrolls.stream().mapToDouble(Payroll::getTotalDeductions).sum();
        double totalNet = payrolls.stream().mapToDouble(Payroll::getNetSalary).sum();
        double avgNet = payrolls.size() > 0 ? Math.round(totalNet / payrolls.size() * 100.0) / 100.0 : 0;

        List<PayrollResponse> payrollResponses = payrolls.stream()
                .map(p -> mapPayrollToResponse(p))
                .toList();

        return PayrollReportResponse.builder()
                .year(year)
                .totalPayrolls(payrolls.size())
                .totalGrossPaid(Math.round(totalGross * 100.0) / 100.0)
                .totalDeductions(Math.round(totalDeductions * 100.0) / 100.0)
                .totalNetPaid(Math.round(totalNet * 100.0) / 100.0)
                .averageNetSalary(avgNet)
                .payrolls(payrollResponses)
                .build();
    }

    // ==================== Private Helpers ====================

    private Employee findActiveEmployee(Long employeeId) {
        return employeeRepository.findByIdAndStatusNot(employeeId, EmployeeStatus.TERMINATED)
                .orElseThrow(() -> new AuthException("Employee not found with ID: " + employeeId));
    }

    private Department parseDepartment(String deptStr) {
        try {
            return Department.valueOf(deptStr.toUpperCase().trim());
        } catch (IllegalArgumentException e) {
            throw new AuthException("Invalid department: " + deptStr);
        }
    }

    private EmployeeResponse mapEmployeeToResponse(Employee e) {
        return EmployeeResponse.builder()
                .id(e.getId())
                .name(e.getName())
                .email(e.getEmail())
                .role(e.getRole().name())
                .department(e.getDepartment().name())
                .status(e.getStatus().name())
                .designation(e.getDesignation())
                .createdAt(e.getCreatedAt())
                .build();
    }

    private AttendanceResponse mapAttendanceToResponse(Attendance a) {
        return AttendanceResponse.builder()
                .id(a.getId())
                .employeeId(a.getEmployee().getId())
                .employeeName(a.getEmployee().getName())
                .date(a.getDate())
                .clockIn(a.getClockIn())
                .clockOut(a.getClockOut())
                .totalHours(a.getTotalHours())
                .status(a.getStatus().name())
                .build();
    }

    private PayrollResponse mapPayrollToResponse(Payroll p) {
        return PayrollResponse.builder()
                .id(p.getId())
                .employeeId(p.getEmployee().getId())
                .employeeName(p.getEmployee().getName())
                .department(p.getEmployee().getDepartment().name())
                .designation(p.getEmployee().getDesignation())
                .year(p.getYear())
                .month(p.getMonth())
                .monthName(Month.of(p.getMonth()).name())
                .basicSalary(p.getBasicSalary())
                .hra(p.getHra())
                .da(p.getDa())
                .specialAllowance(p.getSpecialAllowance())
                .bonus(p.getBonus())
                .grossSalary(p.getGrossSalary())
                .pf(p.getPf())
                .tax(p.getTax())
                .professionalTax(p.getProfessionalTax())
                .otherDeductions(p.getOtherDeductions())
                .totalDeductions(p.getTotalDeductions())
                .netSalary(p.getNetSalary())
                .status(p.getPayrollStatus().name())
                .createdAt(p.getCreatedAt())
                .build();
    }
}
