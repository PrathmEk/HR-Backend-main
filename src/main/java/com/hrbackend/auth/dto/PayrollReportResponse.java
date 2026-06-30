package com.hrbackend.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.util.List;

/**
 * Payroll summary report DTO.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PayrollReportResponse {

    private Integer year;
    private Integer month;
    private String monthName;

    private long totalPayrolls;
    private double totalGrossPaid;
    private double totalDeductions;
    private double totalNetPaid;
    private double averageNetSalary;

    private List<PayrollResponse> payrolls;

    /**
     * Department-level payroll breakdown.
     */
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DepartmentPayroll {
        private String department;
        private long employeeCount;
        private double totalGross;
        private double totalDeductions;
        private double totalNet;
        private double avgNet;
    }

    private List<DepartmentPayroll> departmentBreakdown;
}
