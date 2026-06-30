package com.hrbackend.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.util.List;

/**
 * DTO for leave balance responses.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LeaveBalanceResponse {

    private Long employeeId;
    private String employeeName;
    private Integer year;
    private List<BalanceDetail> balances;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BalanceDetail {
        private String leaveType;
        private Integer totalAllocated;
        private Integer totalUsed;
        private Integer remaining;
    }
}
