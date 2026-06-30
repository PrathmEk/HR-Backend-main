package com.hrbackend.auth.repository;

import com.hrbackend.auth.entity.Department;
import com.hrbackend.auth.entity.Employee;
import com.hrbackend.auth.entity.EmployeeStatus;
import com.hrbackend.auth.entity.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Employee CRUD, search, and org hierarchy queries.
 */
@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    /**
     * Find employee by ID only if not soft-deleted.
     */
    Optional<Employee> findByIdAndStatusNot(Long id, EmployeeStatus status);

    /**
     * Check if email is already in use.
     */
    boolean existsByEmail(String email);

    /**
     * Check if email is used by another employee (for updates).
     */
    boolean existsByEmailAndIdNot(String email, Long id);

    /**
     * Get all active employees (excludes soft-deleted).
     */
    Page<Employee> findByStatusNot(EmployeeStatus status, Pageable pageable);

    /**
     * Search employees by name, email, department, or role.
     * Excludes TERMINATED employees.
     */
    @Query("SELECT e FROM Employee e WHERE e.status <> :excluded AND ("
            + "LOWER(e.name) LIKE LOWER(CONCAT('%', :search, '%')) OR "
            + "LOWER(e.email) LIKE LOWER(CONCAT('%', :search, '%')) OR "
            + "LOWER(CAST(e.department AS string)) LIKE LOWER(CONCAT('%', :search, '%')) OR "
            + "LOWER(CAST(e.role AS string)) LIKE LOWER(CONCAT('%', :search, '%')) OR "
            + "LOWER(e.designation) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Employee> searchEmployees(@Param("search") String search,
                                   @Param("excluded") EmployeeStatus excluded,
                                   Pageable pageable);

    /**
     * Get all employees managed by a specific manager (direct reports).
     */
    Page<Employee> findByManagerIdAndStatusNot(Long managerId, EmployeeStatus status, Pageable pageable);

    /**
     * Get all employees in a specific department.
     */
    Page<Employee> findByDepartmentAndStatusNot(Department department, EmployeeStatus status, Pageable pageable);

    /**
     * Get all employees with a specific role.
     */
    List<Employee> findByRoleAndStatusNot(Role role, EmployeeStatus status);

    /**
     * Find employee by email (active only).
     */
    Optional<Employee> findByEmailAndStatusNot(String email, EmployeeStatus status);

    /**
     * Get all active employees as a list (for reports).
     */
    @Query("SELECT e FROM Employee e WHERE e.status <> :status ORDER BY e.name")
    List<Employee> findAllByStatusNot(@Param("status") EmployeeStatus status);

    /**
     * Get all employees in a department as a list (for reports).
     */
    @Query("SELECT e FROM Employee e WHERE e.department = :dept AND e.status <> :status ORDER BY e.name")
    List<Employee> findAllByDepartmentAndStatusNot(@Param("dept") Department department,
                                                    @Param("status") EmployeeStatus status);

    /**
     * Count by status.
     */
    long countByStatus(EmployeeStatus status);
}
