package com.hrbackend.auth.service;

import com.hrbackend.auth.dto.PagedResponse;
import com.hrbackend.auth.dto.PayrollResponse;
import com.hrbackend.auth.dto.PayrollRunRequest;
import com.hrbackend.auth.entity.*;
import com.hrbackend.auth.exception.AuthException;
import com.hrbackend.auth.repository.EmployeeRepository;
import com.hrbackend.auth.repository.PayrollRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Month;

@Service
@Transactional
public class PayrollService {

    private static final Logger log = LoggerFactory.getLogger(PayrollService.class);

    // Tax and deduction rates
    private static final double PF_RATE = 0.12;       // 12% of basic
    private static final double TAX_RATE = 0.10;       // 10% of gross (simplified)
    private static final double PROFESSIONAL_TAX = 200; // flat ₹200/month

    private final PayrollRepository payrollRepository;
    private final EmployeeRepository employeeRepository;

    public PayrollService(PayrollRepository payrollRepository,
                          EmployeeRepository employeeRepository) {
        this.payrollRepository = payrollRepository;
        this.employeeRepository = employeeRepository;
    }

    /**
     * Run payroll for an employee for a specific month.
     * Auto-calculates PF, tax, gross, net.
     */
    public PayrollResponse runPayroll(PayrollRunRequest request) {
        Employee employee = findActiveEmployee(request.getEmployeeId());

        // Validate month
        if (request.getMonth() < 1 || request.getMonth() > 12) {
            throw new AuthException("Month must be between 1 and 12");
        }

        // Prevent duplicate payroll
        if (payrollRepository.existsByEmployeeIdAndYearAndMonth(
                request.getEmployeeId(), request.getYear(), request.getMonth())) {
            throw new AuthException("Payroll already processed for "
                    + Month.of(request.getMonth()) + " " + request.getYear());
        }

        // Handle null defaults
        double basic = request.getBasicSalary();
        double hra = request.getHra() != null ? request.getHra() : 0.0;
        double da = request.getDa() != null ? request.getDa() : 0.0;
        double special = request.getSpecialAllowance() != null ? request.getSpecialAllowance() : 0.0;
        double bonus = request.getBonus() != null ? request.getBonus() : 0.0;
        double otherDed = request.getOtherDeductions() != null ? request.getOtherDeductions() : 0.0;

        // Auto-calculate deductions
        double pf = Math.round(basic * PF_RATE * 100.0) / 100.0;
        double gross = basic + hra + da + special + bonus;
        double tax = Math.round(gross * TAX_RATE * 100.0) / 100.0;

        Payroll payroll = Payroll.builder()
                .employee(employee)
                .year(request.getYear())
                .month(request.getMonth())
                .basicSalary(basic)
                .hra(hra)
                .da(da)
                .specialAllowance(special)
                .bonus(bonus)
                .pf(pf)
                .tax(tax)
                .professionalTax(PROFESSIONAL_TAX)
                .otherDeductions(otherDed)
                .payrollStatus(PayrollStatus.GENERATED)
                .build();

        payroll.calculateSalary();
        payroll = payrollRepository.save(payroll);

        log.info("Payroll generated for {} — {} {}: Net ₹{}",
                employee.getName(), Month.of(request.getMonth()), request.getYear(), payroll.getNetSalary());

        return mapToResponse(payroll);
    }

    /**
     * Get payroll history for an employee (paginated).
     */
    @Transactional(readOnly = true)
    public PagedResponse<PayrollResponse> getPayrollHistory(Long employeeId, int page, int size) {
        findActiveEmployee(employeeId);

        Pageable pageable = PageRequest.of(page, size);
        Page<Payroll> payrollPage = payrollRepository
                .findByEmployeeIdOrderByYearDescMonthDesc(employeeId, pageable);

        return PagedResponse.<PayrollResponse>builder()
                .content(payrollPage.getContent().stream().map(this::mapToResponse).toList())
                .page(payrollPage.getNumber())
                .size(payrollPage.getSize())
                .totalElements(payrollPage.getTotalElements())
                .totalPages(payrollPage.getTotalPages())
                .first(payrollPage.isFirst())
                .last(payrollPage.isLast())
                .build();
    }

    /**
     * Get payslip for a specific employee + month.
     */
    @Transactional(readOnly = true)
    public PayrollResponse getPayslip(Long employeeId, Integer year, Integer month) {
        findActiveEmployee(employeeId);

        Payroll payroll = payrollRepository.findByEmployeeIdAndYearAndMonth(employeeId, year, month)
                .orElseThrow(() -> new AuthException("Payroll not found for "
                        + Month.of(month) + " " + year));

        return mapToResponse(payroll);
    }

    /**
     * Mark payroll as paid.
     */
    public PayrollResponse markAsPaid(Long payrollId) {
        Payroll payroll = payrollRepository.findById(payrollId)
                .orElseThrow(() -> new AuthException("Payroll not found with ID: " + payrollId));

        if (payroll.getPayrollStatus() == PayrollStatus.PAID) {
            throw new AuthException("Payroll is already marked as PAID");
        }

        payroll.setPayrollStatus(PayrollStatus.PAID);
        payroll = payrollRepository.save(payroll);
        log.info("Payroll ID {} marked as PAID", payrollId);

        return mapToResponse(payroll);
    }

    // ==================== Private Helpers ====================

    private Employee findActiveEmployee(Long employeeId) {
        return employeeRepository.findByIdAndStatusNot(employeeId, EmployeeStatus.TERMINATED)
                .orElseThrow(() -> new AuthException("Employee not found with ID: " + employeeId));
    }

    private PayrollResponse mapToResponse(Payroll p) {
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
