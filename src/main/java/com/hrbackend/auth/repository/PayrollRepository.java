package com.hrbackend.auth.repository;

import com.hrbackend.auth.entity.Payroll;
import com.hrbackend.auth.entity.PayrollStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PayrollRepository extends JpaRepository<Payroll, Long> {

    List<Payroll> findByEmployeeId(Long employeeId);

    /**
     * Prevent duplicate payroll run for same employee + month.
     */
    boolean existsByEmployeeIdAndYearAndMonth(Long employeeId, Integer year, Integer month);

    /**
     * Get payroll for a specific employee + month.
     */
    Optional<Payroll> findByEmployeeIdAndYearAndMonth(Long employeeId, Integer year, Integer month);

    /**
     * Get all payroll records for an employee (newest first).
     */
    Page<Payroll> findByEmployeeIdOrderByYearDescMonthDesc(Long employeeId, Pageable pageable);

    /**
     * Get all payrolls for a specific month (for reports) — eager-loads employee.
     */
    @Query("SELECT p FROM Payroll p JOIN FETCH p.employee WHERE p.year = :year AND p.month = :month")
    List<Payroll> findByYearAndMonth(@Param("year") Integer year, @Param("month") Integer month);

    /**
     * Get all payrolls for an employee in a year — eager-loads employee.
     */
    @Query("SELECT p FROM Payroll p JOIN FETCH p.employee WHERE p.employee.id = :empId AND p.year = :year ORDER BY p.month")
    List<Payroll> findByEmployeeIdAndYear(@Param("empId") Long employeeId, @Param("year") Integer year);

    /**
     * Count payrolls by status for a specific month.
     */
    long countByYearAndMonthAndPayrollStatus(Integer year, Integer month, PayrollStatus status);
}
