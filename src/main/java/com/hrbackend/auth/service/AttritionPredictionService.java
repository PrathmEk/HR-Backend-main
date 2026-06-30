package com.hrbackend.auth.service;

import com.hrbackend.auth.dto.AttritionResponse;
import com.hrbackend.auth.dto.AttritionSummaryResponse;
import com.hrbackend.auth.entity.*;
import com.hrbackend.auth.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AttritionPredictionService {

    private static final Logger log = LoggerFactory.getLogger(AttritionPredictionService.class);

    private final EmployeeRepository employeeRepository;
    private final PayrollRepository payrollRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final AttendanceRepository attendanceRepository;

    public AttritionPredictionService(EmployeeRepository employeeRepository,
                                      PayrollRepository payrollRepository,
                                      LeaveRequestRepository leaveRequestRepository,
                                      AttendanceRepository attendanceRepository) {
        this.employeeRepository = employeeRepository;
        this.payrollRepository = payrollRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.attendanceRepository = attendanceRepository;
    }

    /**
     * Compute the detailed attrition risk for a single employee.
     */
    public AttritionResponse getAttritionRisk(Long employeeId) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new IllegalArgumentException("Employee not found with ID: " + employeeId));

        int score = 30; // base score
        List<String> factors = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();

        // 1. Tenure analysis
        long monthsTenure = ChronoUnit.MONTHS.between(employee.getCreatedAt(), LocalDateTime.now());
        if (monthsTenure < 6) {
            score += 15;
            factors.add("Early Tenure: Employed for less than 6 months (" + monthsTenure + " months). Initial transition period carries higher attrition probability.");
            recommendations.add("Initiate a 30/60/90 day check-in to ensure proper onboarding alignment and address early roadblocks.");
            recommendations.add("Pair with a senior department peer for buddy mentorship.");
        } else if (monthsTenure < 12) {
            score += 10;
            factors.add("Mid Tenure: Employed for less than 1 year (" + monthsTenure + " months). Career path clarity is critical during this phase.");
            recommendations.add("Conduct a career progression mapping session to establish long-term milestone goals.");
        } else if (monthsTenure > 36) {
            score -= 10;
            factors.add("High Tenure: Employed for over 3 years (" + (monthsTenure / 12) + " years). Higher organizational loyalty and stability.");
        }

        // 2. Salary Competitiveness
        double empSalary = getEmployeeAverageNetSalary(employeeId);
        double deptAvgSalary = getDepartmentAverageNetSalary(employee.getDepartment(), employeeId);

        if (empSalary > 0 && deptAvgSalary > 0) {
            double percentBelow = ((deptAvgSalary - empSalary) / deptAvgSalary) * 100;
            if (percentBelow > 20) {
                score += 25;
                factors.add(String.format("Salary Gap: Net salary ($%.2f) is significantly below the department average ($%.2f) by %.1f%%.", empSalary, deptAvgSalary, percentBelow));
                recommendations.add("Perform an urgent market and internal compensation benchmarking adjustment to match the department standards.");
            } else if (percentBelow > 5) {
                score += 15;
                factors.add(String.format("Salary Gap: Net salary ($%.2f) is below the department average ($%.2f) by %.1f%%.", empSalary, deptAvgSalary, percentBelow));
                recommendations.add("Consider a performance-based bonus or package optimization at the next review cycle.");
            }
        }

        // 3. Leave Request Patterns
        List<LeaveRequest> leaves = leaveRequestRepository.findByEmployeeId(employeeId);
        long totalLeaves = leaves.size();
        long rejectedLeaves = leaves.stream().filter(l -> l.getStatus() == LeaveStatus.REJECTED).count();

        if (totalLeaves == 0) {
            score += 10;
            factors.add("Burnout Risk: No leave requests registered in the system. High risk of overworking and eventual exhaustion.");
            recommendations.add("Encourage the employee to plan and utilize their annual leave balance to promote healthy work-life balance.");
        } else if (rejectedLeaves > 0) {
            double rejectionRate = ((double) rejectedLeaves / totalLeaves) * 100;
            if (rejectionRate > 40) {
                score += 20;
                factors.add(String.format("Leave Denials: High leave request rejection rate (%.1f%% of leave applications denied by management).", rejectionRate));
                recommendations.add("Audit the manager's leave denial history and conduct a 1-on-1 meeting to discuss scheduling conflicts.");
            } else if (rejectionRate > 15) {
                score += 10;
                factors.add(String.format("Leave Denials: Moderate leave request rejection rate (%.1f%%). Can lead to frustration and feeling undervalued.", rejectionRate));
            }
        }

        // 4. Attendance & Working Hours Analysis
        LocalDate thirtyDaysAgo = LocalDate.now().minusDays(30);
        List<Attendance> recentAttendance = attendanceRepository.findByEmployeeIdAndDateGreaterThanEqual(employeeId, thirtyDaysAgo);
        long daysLogged = recentAttendance.size();

        if (daysLogged > 0) {
            // Check average daily hours
            OptionalDouble avgHours = recentAttendance.stream()
                    .filter(a -> a.getTotalHours() != null)
                    .mapToDouble(Attendance::getTotalHours)
                    .average();
            if (avgHours.isPresent()) {
                double hours = avgHours.getAsDouble();
                if (hours < 6.5) {
                    score += 15;
                    factors.add(String.format("Engagement Dip: Average daily working duration is low (%.2f hours/day in the last 30 days). Might indicate disengagement.", hours));
                    recommendations.add("Hold a coaching call to review work outputs, schedule flexibility, and clarify core working hours.");
                }
            }

            // Absenteeism / Low activity
            if (daysLogged < 10) {
                score += 20;
                factors.add("Irregular Presence: High absenteeism rate (only " + daysLogged + " active workdays logged in the last 30 days).");
                recommendations.add("Check in with the employee regarding personal well-being or possible remote work challenges.");
            } else if (daysLogged < 15) {
                score += 10;
                factors.add("Slight Presence Drop: Under 15 active workdays (" + daysLogged + " days) logged in the last 30 days.");
            }
        } else {
            score += 15;
            factors.add("Attendance Gap: Zero attendance logs recorded in the last 30 days.");
            recommendations.add("Verify remote work setups or check if attendance reporting workflows are being bypassed.");
        }

        // Bound final score
        score = Math.max(5, Math.min(99, score));
        String level = "LOW";
        if (score > 70) {
            level = "HIGH";
        } else if (score >= 40) {
            level = "MEDIUM";
        }

        // Add base recommendation if list is empty
        if (recommendations.isEmpty()) {
            recommendations.add("Schedule a standard quarterly career check-in and maintain open feedback loops.");
        }

        return AttritionResponse.builder()
                .employeeId(employeeId)
                .employeeName(employee.getName())
                .department(employee.getDepartment().name())
                .riskScore(score)
                .riskLevel(level)
                .riskFactors(factors)
                .recommendations(recommendations)
                .build();
    }

    /**
     * Compute attrition summaries for all active employees.
     */
    public List<AttritionSummaryResponse> getAllPredictions() {
        List<Employee> employees = employeeRepository.findAllByStatusNot(EmployeeStatus.TERMINATED);
        List<AttritionSummaryResponse> summaries = new ArrayList<>();

        for (Employee emp : employees) {
            try {
                AttritionResponse detailed = getAttritionRisk(emp.getId());
                summaries.add(AttritionSummaryResponse.builder()
                        .employeeId(emp.getId())
                        .name(emp.getName())
                        .department(emp.getDepartment().name())
                        .designation(emp.getDesignation())
                        .riskScore(detailed.getRiskScore())
                        .riskLevel(detailed.getRiskLevel())
                        .build());
            } catch (Exception e) {
                log.error("Failed to compute risk for employee: {}", emp.getId(), e);
            }
        }
        return summaries;
    }

    private double getEmployeeAverageNetSalary(Long employeeId) {
        List<Payroll> payrolls = payrollRepository.findByEmployeeId(employeeId);
        if (payrolls.isEmpty()) {
            return 0.0;
        }
        return payrolls.stream()
                .filter(p -> p.getNetSalary() != null)
                .mapToDouble(Payroll::getNetSalary)
                .average()
                .orElse(0.0);
    }

    private double getDepartmentAverageNetSalary(Department dept, Long excludeEmployeeId) {
        List<Payroll> deptPayrolls = payrollRepository.findAll().stream()
                .filter(p -> p.getEmployee().getDepartment() == dept && !p.getEmployee().getId().equals(excludeEmployeeId))
                .collect(Collectors.toList());

        if (deptPayrolls.isEmpty()) {
            return 0.0;
        }
        return deptPayrolls.stream()
                .filter(p -> p.getNetSalary() != null)
                .mapToDouble(Payroll::getNetSalary)
                .average()
                .orElse(0.0);
    }
}
