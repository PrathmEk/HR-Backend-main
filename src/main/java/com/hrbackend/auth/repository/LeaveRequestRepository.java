package com.hrbackend.auth.repository;

import com.hrbackend.auth.entity.LeaveRequest;
import com.hrbackend.auth.entity.LeaveStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    List<LeaveRequest> findByEmployeeId(Long employeeId);

    /**
     * Get all leave requests for an employee (paginated, newest first).
     */
    Page<LeaveRequest> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId, Pageable pageable);

    /**
     * Get leave requests by status (for ADMIN/MANAGER to see pending).
     */
    Page<LeaveRequest> findByStatusOrderByCreatedAtDesc(LeaveStatus status, Pageable pageable);

    /**
     * Check for overlapping leave requests to prevent duplicates.
     */
    @Query("SELECT COUNT(lr) > 0 FROM LeaveRequest lr WHERE lr.employee.id = :empId " +
            "AND lr.status NOT IN (:excluded) " +
            "AND lr.startDate <= :endDate AND lr.endDate >= :startDate")
    boolean hasOverlappingLeave(@Param("empId") Long employeeId,
                                @Param("startDate") LocalDate startDate,
                                @Param("endDate") LocalDate endDate,
                                @Param("excluded") List<LeaveStatus> excludedStatuses);

    /**
     * Get all leaves for an employee in a year.
     */
    List<LeaveRequest> findByEmployeeIdAndStatusAndStartDateBetween(
            Long employeeId, LeaveStatus status, LocalDate yearStart, LocalDate yearEnd);

    /**
     * Count leaves by status (for dashboard).
     */
    long countByStatus(LeaveStatus status);

    /**
     * Count leaves by status and creation date range (for dashboard monthly stats).
     */
    long countByStatusAndCreatedAtBetween(LeaveStatus status,
                                           java.time.LocalDateTime startDateTime,
                                           java.time.LocalDateTime endDateTime);
}
