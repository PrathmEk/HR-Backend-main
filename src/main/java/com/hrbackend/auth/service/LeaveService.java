package com.hrbackend.auth.service;

import com.hrbackend.auth.dto.*;
import com.hrbackend.auth.entity.*;
import com.hrbackend.auth.exception.AuthException;
import com.hrbackend.auth.repository.EmployeeRepository;
import com.hrbackend.auth.repository.LeaveBalanceRepository;
import com.hrbackend.auth.repository.LeaveRequestRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class LeaveService {

    private static final Logger log = LoggerFactory.getLogger(LeaveService.class);

    // Default leave allocations per year
    private static final int CASUAL_LEAVES = 12;
    private static final int SICK_LEAVES = 10;
    private static final int EARNED_LEAVES = 15;

    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final EmployeeRepository employeeRepository;

    public LeaveService(LeaveRequestRepository leaveRequestRepository,
                        LeaveBalanceRepository leaveBalanceRepository,
                        EmployeeRepository employeeRepository) {
        this.leaveRequestRepository = leaveRequestRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.employeeRepository = employeeRepository;
    }

    /**
     * Apply for leave.
     */
    public LeaveResponse applyLeave(LeaveApplyRequest request) {
        Employee employee = findActiveEmployee(request.getEmployeeId());

        // Parse leave type
        LeaveType leaveType = parseLeaveType(request.getLeaveType());

        // Validate dates
        if (request.getStartDate().isAfter(request.getEndDate())) {
            throw new AuthException("Start date cannot be after end date");
        }
        if (request.getStartDate().isBefore(LocalDate.now())) {
            throw new AuthException("Cannot apply leave for past dates");
        }

        // Check for overlapping leaves
        if (leaveRequestRepository.hasOverlappingLeave(
                request.getEmployeeId(), request.getStartDate(), request.getEndDate(),
                List.of(LeaveStatus.REJECTED, LeaveStatus.CANCELLED))) {
            throw new AuthException("You already have a leave request overlapping with these dates");
        }

        // Initialize balance if not exists, then check balance
        int year = request.getStartDate().getYear();
        LeaveBalance balance = getOrCreateBalance(employee, leaveType, year);

        int totalDays = (int) (request.getEndDate().toEpochDay() - request.getStartDate().toEpochDay()) + 1;

        if (balance.getRemaining() < totalDays) {
            throw new AuthException("Insufficient leave balance. Available: "
                    + balance.getRemaining() + " days, Requested: " + totalDays + " days");
        }

        // Create leave request
        LeaveRequest leaveRequest = LeaveRequest.builder()
                .employee(employee)
                .leaveType(leaveType)
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .reason(request.getReason())
                .status(LeaveStatus.PENDING)
                .build();

        leaveRequest = leaveRequestRepository.save(leaveRequest);
        log.info("Leave applied: {} ({} days) for employee {}",
                leaveType, leaveRequest.getTotalDays(), employee.getName());

        return mapToResponse(leaveRequest);
    }

    /**
     * Get all leave requests for an employee.
     */
    @Transactional(readOnly = true)
    public PagedResponse<LeaveResponse> getMyLeaves(Long employeeId, int page, int size) {
        findActiveEmployee(employeeId);

        Pageable pageable = PageRequest.of(page, size);
        Page<LeaveRequest> leavePage = leaveRequestRepository
                .findByEmployeeIdOrderByCreatedAtDesc(employeeId, pageable);

        return PagedResponse.<LeaveResponse>builder()
                .content(leavePage.getContent().stream().map(this::mapToResponse).toList())
                .page(leavePage.getNumber())
                .size(leavePage.getSize())
                .totalElements(leavePage.getTotalElements())
                .totalPages(leavePage.getTotalPages())
                .first(leavePage.isFirst())
                .last(leavePage.isLast())
                .build();
    }

    /**
     * Get all pending leave requests (for ADMIN/MANAGER).
     */
    @Transactional(readOnly = true)
    public PagedResponse<LeaveResponse> getPendingLeaves(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<LeaveRequest> leavePage = leaveRequestRepository
                .findByStatusOrderByCreatedAtDesc(LeaveStatus.PENDING, pageable);

        return PagedResponse.<LeaveResponse>builder()
                .content(leavePage.getContent().stream().map(this::mapToResponse).toList())
                .page(leavePage.getNumber())
                .size(leavePage.getSize())
                .totalElements(leavePage.getTotalElements())
                .totalPages(leavePage.getTotalPages())
                .first(leavePage.isFirst())
                .last(leavePage.isLast())
                .build();
    }

    /**
     * Approve a leave request. Deducts from balance.
     */
    public LeaveResponse approveLeave(Long leaveId, Long approverId, String remarks) {
        LeaveRequest leaveRequest = findLeaveRequest(leaveId);

        if (leaveRequest.getStatus() != LeaveStatus.PENDING) {
            throw new AuthException("Leave request is already " + leaveRequest.getStatus());
        }

        // Deduct from balance
        LeaveBalance balance = getOrCreateBalance(
                leaveRequest.getEmployee(),
                leaveRequest.getLeaveType(),
                leaveRequest.getStartDate().getYear());

        if (balance.getRemaining() < leaveRequest.getTotalDays()) {
            throw new AuthException("Insufficient balance to approve. Available: "
                    + balance.getRemaining() + ", Required: " + leaveRequest.getTotalDays());
        }

        balance.setTotalUsed(balance.getTotalUsed() + leaveRequest.getTotalDays());
        leaveBalanceRepository.save(balance);

        // Update leave request
        leaveRequest.setStatus(LeaveStatus.APPROVED);
        leaveRequest.setApprovedBy(approverId);
        leaveRequest.setAdminRemarks(remarks);

        leaveRequest = leaveRequestRepository.save(leaveRequest);
        log.info("Leave ID {} approved by {}", leaveId, approverId);

        return mapToResponse(leaveRequest);
    }

    /**
     * Reject a leave request.
     */
    public LeaveResponse rejectLeave(Long leaveId, Long rejectedBy, String remarks) {
        LeaveRequest leaveRequest = findLeaveRequest(leaveId);

        if (leaveRequest.getStatus() != LeaveStatus.PENDING) {
            throw new AuthException("Leave request is already " + leaveRequest.getStatus());
        }

        leaveRequest.setStatus(LeaveStatus.REJECTED);
        leaveRequest.setApprovedBy(rejectedBy);
        leaveRequest.setAdminRemarks(remarks);

        leaveRequest = leaveRequestRepository.save(leaveRequest);
        log.info("Leave ID {} rejected by {}", leaveId, rejectedBy);

        return mapToResponse(leaveRequest);
    }

    /**
     * Cancel a pending leave request (by the employee).
     */
    public LeaveResponse cancelLeave(Long leaveId, Long employeeId) {
        LeaveRequest leaveRequest = findLeaveRequest(leaveId);

        if (!leaveRequest.getEmployee().getId().equals(employeeId)) {
            throw new AuthException("You can only cancel your own leave requests");
        }

        if (leaveRequest.getStatus() == LeaveStatus.APPROVED) {
            // Refund balance
            LeaveBalance balance = getOrCreateBalance(
                    leaveRequest.getEmployee(),
                    leaveRequest.getLeaveType(),
                    leaveRequest.getStartDate().getYear());
            balance.setTotalUsed(Math.max(0, balance.getTotalUsed() - leaveRequest.getTotalDays()));
            leaveBalanceRepository.save(balance);
        }

        if (leaveRequest.getStatus() == LeaveStatus.REJECTED) {
            throw new AuthException("Cannot cancel a rejected leave request");
        }

        leaveRequest.setStatus(LeaveStatus.CANCELLED);
        leaveRequest = leaveRequestRepository.save(leaveRequest);
        log.info("Leave ID {} cancelled by employee {}", leaveId, employeeId);

        return mapToResponse(leaveRequest);
    }

    /**
     * Get leave balance for an employee.
     */
    @Transactional
    public LeaveBalanceResponse getLeaveBalance(Long employeeId, int year) {
        Employee employee = findActiveEmployee(employeeId);

        // Ensure balances exist
        getOrCreateBalance(employee, LeaveType.CASUAL, year);
        getOrCreateBalance(employee, LeaveType.SICK, year);
        getOrCreateBalance(employee, LeaveType.EARNED, year);

        List<LeaveBalance> balances = leaveBalanceRepository.findByEmployeeIdAndYear(employeeId, year);

        List<LeaveBalanceResponse.BalanceDetail> details = balances.stream()
                .map(b -> LeaveBalanceResponse.BalanceDetail.builder()
                        .leaveType(b.getLeaveType().name())
                        .totalAllocated(b.getTotalAllocated())
                        .totalUsed(b.getTotalUsed())
                        .remaining(b.getRemaining())
                        .build())
                .toList();

        return LeaveBalanceResponse.builder()
                .employeeId(employeeId)
                .employeeName(employee.getName())
                .year(year)
                .balances(details)
                .build();
    }

    // ==================== Private Helpers ====================

    private Employee findActiveEmployee(Long employeeId) {
        return employeeRepository.findByIdAndStatusNot(employeeId, EmployeeStatus.TERMINATED)
                .orElseThrow(() -> new AuthException("Employee not found with ID: " + employeeId));
    }

    private LeaveRequest findLeaveRequest(Long leaveId) {
        return leaveRequestRepository.findById(leaveId)
                .orElseThrow(() -> new AuthException("Leave request not found with ID: " + leaveId));
    }

    private LeaveType parseLeaveType(String type) {
        try {
            return LeaveType.valueOf(type.toUpperCase().trim());
        } catch (IllegalArgumentException e) {
            throw new AuthException("Invalid leave type: " + type + ". Valid: CASUAL, SICK, EARNED");
        }
    }

    private LeaveBalance getOrCreateBalance(Employee employee, LeaveType type, int year) {
        return leaveBalanceRepository.findByEmployeeIdAndLeaveTypeAndYear(
                employee.getId(), type, year)
                .orElseGet(() -> {
                    int allocation = switch (type) {
                        case CASUAL -> CASUAL_LEAVES;
                        case SICK -> SICK_LEAVES;
                        case EARNED -> EARNED_LEAVES;
                    };
                    LeaveBalance balance = LeaveBalance.builder()
                            .employee(employee)
                            .leaveType(type)
                            .year(year)
                            .totalAllocated(allocation)
                            .totalUsed(0)
                            .build();
                    return leaveBalanceRepository.save(balance);
                });
    }

    private LeaveResponse mapToResponse(LeaveRequest lr) {
        return LeaveResponse.builder()
                .id(lr.getId())
                .employeeId(lr.getEmployee().getId())
                .employeeName(lr.getEmployee().getName())
                .leaveType(lr.getLeaveType().name())
                .startDate(lr.getStartDate())
                .endDate(lr.getEndDate())
                .totalDays(lr.getTotalDays())
                .status(lr.getStatus().name())
                .reason(lr.getReason())
                .adminRemarks(lr.getAdminRemarks())
                .approvedBy(lr.getApprovedBy())
                .createdAt(lr.getCreatedAt())
                .updatedAt(lr.getUpdatedAt())
                .build();
    }
}
