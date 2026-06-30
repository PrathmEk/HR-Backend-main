package com.hrbackend.auth.controller;

import com.hrbackend.auth.dto.*;
import com.hrbackend.auth.service.EmployeeService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for Employee management.
 * 
 * Access Control:
 * - CREATE / DELETE: ADMIN only
 * - UPDATE: ADMIN or MANAGER
 * - READ: Any authenticated user
 * - TEAM: MANAGER or ADMIN
 */
@RestController
@RequestMapping("/employees")
public class EmployeeController {

    private static final Logger log = LoggerFactory.getLogger(EmployeeController.class);

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    /**
     * POST /employees — Create a new employee.
     * Access: ADMIN only.
     */
    @PostMapping
    @PreAuthorize("hasAuthority('employee:create')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> createEmployee(
            @Valid @RequestBody EmployeeRequest request) {
        log.info("Create employee request: {}", request.getEmail());
        EmployeeResponse response = employeeService.createEmployee(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.created("Employee created successfully", response));
    }

    /**
     * GET /employees — List all employees with search + pagination.
     * Access: Any authenticated user.
     * 
     * Query params:
     *   - search: search term (name, email, department, role, designation)
     *   - department: filter by department
     *   - page: page number (default 0)
     *   - size: page size (default 10)
     *   - sortBy: sort field (default "name")
     *   - sortDir: asc or desc (default "asc")
     */
    @GetMapping
    @PreAuthorize("hasAuthority('employee:view')")
    public ResponseEntity<ApiResponse<PagedResponse<EmployeeResponse>>> getAllEmployees(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String department,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {

        log.info("Get employees — search: {}, dept: {}, page: {}, size: {}", search, department, page, size);
        PagedResponse<EmployeeResponse> response = employeeService.getAllEmployees(
                search, department, page, size, sortBy, sortDir);
        return ResponseEntity.ok(ApiResponse.success("Employees retrieved", response));
    }

    /**
     * GET /employees/{id} — Get employee by ID.
     * Access: Any authenticated user.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('employee:view')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> getEmployeeById(@PathVariable Long id) {
        log.info("Get employee by ID: {}", id);
        EmployeeResponse response = employeeService.getEmployeeById(id);
        return ResponseEntity.ok(ApiResponse.success("Employee retrieved", response));
    }

    /**
     * PUT /employees/{id} — Update an employee.
     * Access: ADMIN or MANAGER.
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('employee:update')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> updateEmployee(
            @PathVariable Long id,
            @Valid @RequestBody EmployeeUpdateRequest request) {
        log.info("Update employee ID: {}", id);
        EmployeeResponse response = employeeService.updateEmployee(id, request);
        return ResponseEntity.ok(ApiResponse.success("Employee updated successfully", response));
    }

    /**
     * DELETE /employees/{id} — Soft delete an employee.
     * Access: ADMIN only.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('employee:delete')")
    public ResponseEntity<ApiResponse<Void>> deleteEmployee(@PathVariable Long id) {
        log.info("Delete employee ID: {}", id);
        employeeService.deleteEmployee(id);
        return ResponseEntity.ok(ApiResponse.success("Employee deleted successfully"));
    }

    /**
     * GET /employees/team/{managerId} — Get direct reports of a manager.
     * Access: MANAGER or ADMIN.
     */
    @GetMapping("/team/{managerId}")
    @PreAuthorize("hasAuthority('employee:view')")
    public ResponseEntity<ApiResponse<PagedResponse<EmployeeResponse>>> getTeam(
            @PathVariable Long managerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        log.info("Get team for manager ID: {}", managerId);
        PagedResponse<EmployeeResponse> response = employeeService.getTeamByManagerId(managerId, page, size);
        return ResponseEntity.ok(ApiResponse.success("Team members retrieved", response));
    }
}
