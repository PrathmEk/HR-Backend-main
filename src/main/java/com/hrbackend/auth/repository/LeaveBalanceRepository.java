package com.hrbackend.auth.repository;

import com.hrbackend.auth.entity.LeaveBalance;
import com.hrbackend.auth.entity.LeaveType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {

    /**
     * Find balance for a specific employee, type, and year.
     */
    Optional<LeaveBalance> findByEmployeeIdAndLeaveTypeAndYear(
            Long employeeId, LeaveType leaveType, Integer year);

    /**
     * Get all balances for an employee for a year.
     */
    List<LeaveBalance> findByEmployeeIdAndYear(Long employeeId, Integer year);
}
