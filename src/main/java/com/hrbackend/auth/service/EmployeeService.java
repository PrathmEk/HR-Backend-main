package com.hrbackend.auth.service;

import com.hrbackend.auth.dto.*;
import com.hrbackend.auth.entity.*;
import com.hrbackend.auth.exception.AuthException;
import com.hrbackend.auth.repository.EmployeeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service layer for Employee management operations.
 */
@Service
@Transactional
public class EmployeeService {

    private static final Logger log = LoggerFactory.getLogger(EmployeeService.class);

    private final EmployeeRepository employeeRepository;

    public EmployeeService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    /**
     * Create a new employee.
     */
    public EmployeeResponse createEmployee(EmployeeRequest request) {
        // Check for duplicate email
        if (employeeRepository.existsByEmail(request.getEmail().toLowerCase().trim())) {
            throw new AuthException("Employee with email already exists: " + request.getEmail());
        }

        // Parse role
        Role role = parseRole(request.getRole());

        // Parse department
        Department department = parseDepartment(request.getDepartment());

        // Resolve manager
        Employee manager = null;
        if (request.getManagerId() != null) {
            manager = employeeRepository.findByIdAndStatusNot(request.getManagerId(), EmployeeStatus.TERMINATED)
                    .orElseThrow(() -> new AuthException("Manager not found with ID: " + request.getManagerId()));
        }

        // Build entity
        Employee employee = Employee.builder()
                .name(request.getName())
                .email(request.getEmail().toLowerCase().trim())
                .role(role)
                .department(department)
                .manager(manager)
                .phone(request.getPhone())
                .designation(request.getDesignation())
                .status(EmployeeStatus.ACTIVE)
                .build();

        employee = employeeRepository.save(employee);
        log.info("Employee created: {} (ID: {})", employee.getName(), employee.getId());

        return mapToResponse(employee);
    }

    /**
     * Get employee by ID (excludes soft-deleted).
     */
    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeById(Long id) {
        Employee employee = findActiveEmployee(id);
        return mapToResponse(employee);
    }

    /**
     * Get all employees with pagination, search, and filtering.
     */
    @Transactional(readOnly = true)
    public PagedResponse<EmployeeResponse> getAllEmployees(
            String search, String department, int page, int size, String sortBy, String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Employee> employeePage;

        if (search != null && !search.isBlank()) {
            // Search mode
            employeePage = employeeRepository.searchEmployees(search.trim(), EmployeeStatus.TERMINATED, pageable);
        } else if (department != null && !department.isBlank()) {
            // Filter by department
            Department dept = parseDepartment(department);
            employeePage = employeeRepository.findByDepartmentAndStatusNot(
                    dept, EmployeeStatus.TERMINATED, pageable);
        } else {
            // All active employees
            employeePage = employeeRepository.findByStatusNot(EmployeeStatus.TERMINATED, pageable);
        }

        return mapToPagedResponse(employeePage);
    }

    /**
     * Get team members (direct reports) for a manager.
     */
    @Transactional(readOnly = true)
    public PagedResponse<EmployeeResponse> getTeamByManagerId(Long managerId, int page, int size) {
        // Verify manager exists
        findActiveEmployee(managerId);

        Pageable pageable = PageRequest.of(page, size, Sort.by("name").ascending());
        Page<Employee> teamPage = employeeRepository.findByManagerIdAndStatusNot(
                managerId, EmployeeStatus.TERMINATED, pageable);

        return mapToPagedResponse(teamPage);
    }

    /**
     * Update an existing employee.
     */
    public EmployeeResponse updateEmployee(Long id, EmployeeUpdateRequest request) {
        Employee employee = findActiveEmployee(id);

        // Check email uniqueness (excluding current employee)
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            String newEmail = request.getEmail().toLowerCase().trim();
            if (!newEmail.equals(employee.getEmail())
                    && employeeRepository.existsByEmailAndIdNot(newEmail, id)) {
                throw new AuthException("Email already in use by another employee: " + newEmail);
            }
            employee.setEmail(newEmail);
        }

        // Update fields
        if (request.getName() != null && !request.getName().isBlank()) {
            employee.setName(request.getName());
        }
        if (request.getRole() != null && !request.getRole().isBlank()) {
            employee.setRole(parseRole(request.getRole()));
        }
        if (request.getDepartment() != null && !request.getDepartment().isBlank()) {
            employee.setDepartment(parseDepartment(request.getDepartment()));
        }
        if (request.getPhone() != null) {
            employee.setPhone(request.getPhone());
        }
        if (request.getDesignation() != null) {
            employee.setDesignation(request.getDesignation());
        }

        // Update manager
        if (request.getManagerId() != null) {
            if (request.getManagerId().equals(id)) {
                throw new AuthException("Employee cannot be their own manager");
            }
            Employee manager = employeeRepository.findByIdAndStatusNot(
                    request.getManagerId(), EmployeeStatus.TERMINATED)
                    .orElseThrow(() -> new AuthException("Manager not found with ID: " + request.getManagerId()));
            employee.setManager(manager);
        }

        employee = employeeRepository.save(employee);
        log.info("Employee updated: {} (ID: {})", employee.getName(), employee.getId());

        return mapToResponse(employee);
    }

    /**
     * Soft delete an employee (set status to TERMINATED).
     */
    public void deleteEmployee(Long id) {
        Employee employee = findActiveEmployee(id);
        employee.setStatus(EmployeeStatus.TERMINATED);
        employeeRepository.save(employee);
        log.info("Employee soft-deleted: {} (ID: {})", employee.getName(), employee.getId());
    }

    // ==================== Private Helpers ====================

    /**
     * Find an active (non-terminated) employee by ID.
     */
    private Employee findActiveEmployee(Long id) {
        return employeeRepository.findByIdAndStatusNot(id, EmployeeStatus.TERMINATED)
                .orElseThrow(() -> new AuthException("Employee not found with ID: " + id));
    }

    /**
     * Parse role string to Role enum with validation.
     */
    private Role parseRole(String roleStr) {
        try {
            return Role.valueOf(roleStr.toUpperCase().trim());
        } catch (IllegalArgumentException e) {
            throw new AuthException("Invalid role: " + roleStr + ". Valid values: USER, MANAGER, ADMIN");
        }
    }

    /**
     * Parse department string to Department enum with validation.
     */
    private Department parseDepartment(String deptStr) {
        try {
            return Department.valueOf(deptStr.toUpperCase().trim());
        } catch (IllegalArgumentException e) {
            throw new AuthException("Invalid department: " + deptStr
                    + ". Valid values: ENGINEERING, HUMAN_RESOURCES, FINANCE, MARKETING, SALES, OPERATIONS, SUPPORT, MANAGEMENT, OTHER");
        }
    }

    /**
     * Map Employee entity to EmployeeResponse DTO.
     */
    private EmployeeResponse mapToResponse(Employee employee) {
        return EmployeeResponse.builder()
                .id(employee.getId())
                .name(employee.getName())
                .email(employee.getEmail())
                .role(employee.getRole().name())
                .department(employee.getDepartment().name())
                .status(employee.getStatus().name())
                .phone(employee.getPhone())
                .designation(employee.getDesignation())
                .managerId(employee.getManager() != null ? employee.getManager().getId() : null)
                .managerName(employee.getManager() != null ? employee.getManager().getName() : null)
                .createdAt(employee.getCreatedAt())
                .updatedAt(employee.getUpdatedAt())
                .build();
    }

    /**
     * Map a Page of Employee entities to PagedResponse.
     */
    private PagedResponse<EmployeeResponse> mapToPagedResponse(Page<Employee> page) {
        return PagedResponse.<EmployeeResponse>builder()
                .content(page.getContent().stream().map(this::mapToResponse).toList())
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .first(page.isFirst())
                .last(page.isLast())
                .build();
    }
}
