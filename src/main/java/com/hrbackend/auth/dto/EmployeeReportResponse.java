package com.hrbackend.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.util.List;
import java.util.Map;

/**
 * Employee report DTO with department/role/status distribution.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class EmployeeReportResponse {

    private long totalEmployees;
    private long activeEmployees;
    private long terminatedEmployees;

    private Map<String, Long> byDepartment;
    private Map<String, Long> byRole;
    private Map<String, Long> byStatus;

    private List<EmployeeResponse> employees;
}
