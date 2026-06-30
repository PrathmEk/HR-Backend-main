package com.hrbackend.auth.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Payroll entity storing monthly salary records per employee.
 */
@Entity
@Table(name = "payroll", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"employee_id", "pay_year", "pay_month"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payroll {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "pay_year", nullable = false)
    private Integer year;

    @Column(name = "pay_month", nullable = false)
    private Integer month;

    // --- Earnings ---
    @Column(name = "basic_salary", nullable = false)
    private Double basicSalary;

    @Column(name = "hra", nullable = false)
    @Builder.Default
    private Double hra = 0.0;

    @Column(name = "da", nullable = false)
    @Builder.Default
    private Double da = 0.0;

    @Column(name = "special_allowance", nullable = false)
    @Builder.Default
    private Double specialAllowance = 0.0;

    @Column(name = "bonus", nullable = false)
    @Builder.Default
    private Double bonus = 0.0;

    // --- Deductions ---
    @Column(name = "pf", nullable = false)
    @Builder.Default
    private Double pf = 0.0;

    @Column(name = "tax", nullable = false)
    @Builder.Default
    private Double tax = 0.0;

    @Column(name = "professional_tax", nullable = false)
    @Builder.Default
    private Double professionalTax = 0.0;

    @Column(name = "other_deductions", nullable = false)
    @Builder.Default
    private Double otherDeductions = 0.0;

    // --- Totals ---
    @Column(name = "gross_salary", nullable = false)
    private Double grossSalary;

    @Column(name = "total_deductions", nullable = false)
    private Double totalDeductions;

    @Column(name = "net_salary", nullable = false)
    private Double netSalary;

    @Enumerated(EnumType.STRING)
    @Column(name = "payroll_status", nullable = false, length = 15)
    @Builder.Default
    private PayrollStatus payrollStatus = PayrollStatus.GENERATED;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    /**
     * Calculate all salary components.
     */
    public void calculateSalary() {
        this.grossSalary = basicSalary + hra + da + specialAllowance + bonus;
        this.totalDeductions = pf + tax + professionalTax + otherDeductions;
        this.netSalary = grossSalary - totalDeductions;
    }
}
