package com.hrbackend.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.LocalDateTime;

/**
 * DTO for payroll / payslip responses.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PayrollResponse {

    private Long id;
    private Long employeeId;
    private String employeeName;
    private String department;
    private String designation;
    private Integer year;
    private Integer month;
    private String monthName;

    // Earnings
    private Double basicSalary;
    private Double hra;
    private Double da;
    private Double specialAllowance;
    private Double bonus;
    private Double grossSalary;

    // Deductions
    private Double pf;
    private Double tax;
    private Double professionalTax;
    private Double otherDeductions;
    private Double totalDeductions;

    // Net
    private Double netSalary;
    private String status;
    private LocalDateTime createdAt;
}
