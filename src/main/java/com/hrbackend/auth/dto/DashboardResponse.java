package com.hrbackend.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.util.List;
import java.util.Map;

/**
 * Dashboard summary DTO — all key HR metrics at a glance.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DashboardResponse {

    // ========== Employee Stats ==========
    private long totalEmployees;
    private long activeEmployees;
    private long terminatedEmployees;
    private Map<String, Long> employeesByDepartment;
    private Map<String, Long> employeesByRole;

    // ========== Attendance Today ==========
    private AttendanceToday attendanceToday;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class AttendanceToday {
        private String date;
        private long totalClockedIn;
        private long totalClockedOut;
        private long totalAbsent;
        private double attendancePercentage;
    }

    // ========== Leave Stats ==========
    private LeaveStats leaveStats;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class LeaveStats {
        private long pendingRequests;
        private long approvedThisMonth;
        private long rejectedThisMonth;
        private long totalThisMonth;
    }

    // ========== Payroll Stats ==========
    private PayrollStats payrollStats;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class PayrollStats {
        private int year;
        private int month;
        private String monthName;
        private long totalPayrolls;
        private double totalGrossPaid;
        private double totalNetPaid;
        private double averageNetSalary;
        private long paidCount;
        private long pendingCount;
    }

    // ========== Recent Activity ==========
    private List<RecentActivity> recentActivities;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class RecentActivity {
        private String type;      // EMPLOYEE, ATTENDANCE, LEAVE, PAYROLL
        private String action;    // CREATED, CLOCKED_IN, APPLIED, etc.
        private String description;
        private String timestamp;
    }
}
