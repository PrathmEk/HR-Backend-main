package com.hrbackend.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttritionResponse {
    private Long employeeId;
    private String employeeName;
    private String department;
    private int riskScore; // 0-100
    private String riskLevel; // LOW, MEDIUM, HIGH
    private List<String> riskFactors;
    private List<String> recommendations;
}
