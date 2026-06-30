package com.hrbackend.auth.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

/**
 * DTO for running payroll for an employee.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PayrollRunRequest {

    @NotNull(message = "Employee ID is required")
    private Long employeeId;

    @NotNull(message = "Year is required")
    private Integer year;

    @NotNull(message = "Month is required (1-12)")
    @Min(value = 1, message = "Month must be between 1 and 12")
    private Integer month;

    @NotNull(message = "Basic salary is required")
    @Min(value = 0, message = "Basic salary cannot be negative")
    private Double basicSalary;

    @Builder.Default
    private Double hra = 0.0;

    @Builder.Default
    private Double da = 0.0;

    @Builder.Default
    private Double specialAllowance = 0.0;

    @Builder.Default
    private Double bonus = 0.0;

    @Builder.Default
    private Double otherDeductions = 0.0;
}
