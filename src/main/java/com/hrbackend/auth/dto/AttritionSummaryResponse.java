package com.hrbackend.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttritionSummaryResponse {
    private Long employeeId;
    private String name;
    private String department;
    private String designation;
    private int riskScore;
    private String riskLevel;
}
