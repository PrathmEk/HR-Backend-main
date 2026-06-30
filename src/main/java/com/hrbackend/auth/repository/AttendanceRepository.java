package com.hrbackend.auth.repository;

import com.hrbackend.auth.entity.Attendance;
import com.hrbackend.auth.entity.AttendanceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Repository for Attendance entity operations.
 */
@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    List<Attendance> findByEmployeeIdAndDateGreaterThanEqual(Long employeeId, LocalDate date);

    /**
     * Check if an employee already clocked in today (prevents duplicate).
     */
    boolean existsByEmployeeIdAndDate(Long employeeId, LocalDate date);

    /**
     * Find today's open attendance record (clocked in but not out).
     */
    Optional<Attendance> findByEmployeeIdAndDateAndStatus(
            Long employeeId, LocalDate date, AttendanceStatus status);

    /**
     * Get attendance history for an employee (paginated).
     */
    Page<Attendance> findByEmployeeIdOrderByDateDesc(Long employeeId, Pageable pageable);

    /**
     * Get attendance records for an employee within a date range.
     */
    @Query("SELECT a FROM Attendance a JOIN FETCH a.employee WHERE a.employee.id = :employeeId " +
            "AND a.date BETWEEN :startDate AND :endDate ORDER BY a.date DESC")
    List<Attendance> findByEmployeeIdAndDateRange(
            @Param("employeeId") Long employeeId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    /**
     * Get all attendance records for a specific date.
     */
    List<Attendance> findByDateOrderByClockInAsc(LocalDate date);

    /**
     * Calculate total hours worked by an employee in a month.
     */
    @Query("SELECT COALESCE(SUM(a.totalHours), 0) FROM Attendance a " +
            "WHERE a.employee.id = :employeeId AND a.date BETWEEN :startDate AND :endDate " +
            "AND a.status = :status")
    Double getTotalHoursInRange(
            @Param("employeeId") Long employeeId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("status") AttendanceStatus status);

    /**
     * Count attendance records for today by status (for dashboard).
     */
    long countByDateAndStatus(LocalDate date, AttendanceStatus status);

    /**
     * Count total attendance records for today.
     */
    long countByDate(LocalDate date);
}
