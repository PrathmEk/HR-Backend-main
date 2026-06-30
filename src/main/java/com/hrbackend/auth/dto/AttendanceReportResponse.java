package com.hrbackend.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.util.List;

/**
 * Attendance summary report DTO.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AttendanceReportResponse {

    private Long employeeId;
    private String employeeName;
    private String department;
    private Integer year;
    private Integer month;

    private long totalDaysPresent;
    private long totalDaysAbsent;
    private double totalHoursWorked;
    private double averageHoursPerDay;

    private List<AttendanceResponse> records;

    /**
     * Summary row for department-level reports.
     */
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DepartmentSummary {
        private String department;
        private long employeeCount;
        private long totalPresent;
        private double totalHours;
        private double avgHoursPerEmployee;
    }

    private List<DepartmentSummary> departmentSummaries;
}
