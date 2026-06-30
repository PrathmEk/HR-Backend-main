package com.hrbackend.auth.controller;

import com.hrbackend.auth.dto.ApiResponse;
import com.hrbackend.auth.dto.AttritionResponse;
import com.hrbackend.auth.dto.AttritionSummaryResponse;
import com.hrbackend.auth.service.AttritionPredictionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/employees")
public class AttritionController {

    private static final Logger log = LoggerFactory.getLogger(AttritionController.class);

    private final AttritionPredictionService attritionPredictionService;

    public AttritionController(AttritionPredictionService attritionPredictionService) {
        this.attritionPredictionService = attritionPredictionService;
    }

    /**
     * GET /employees/{id}/attrition-risk — Detailed attrition analysis for an employee.
     * Access: Authenticated users with employee:view permission.
     */
    @GetMapping("/{id}/attrition-risk")
    @PreAuthorize("hasAuthority('employee:view')")
    public ResponseEntity<ApiResponse<AttritionResponse>> getAttritionRisk(@PathVariable Long id) {
        log.info("Requesting attrition risk analysis for employee ID: {}", id);
        AttritionResponse response = attritionPredictionService.getAttritionRisk(id);
        return ResponseEntity.ok(ApiResponse.success("Attrition risk analysis completed", response));
    }

    /**
     * GET /employees/attrition-predictions — Attrition predictions for all active employees.
     * Access: Authenticated users with employee:view permission.
     */
    @GetMapping("/attrition-predictions")
    @PreAuthorize("hasAuthority('employee:view')")
    public ResponseEntity<ApiResponse<List<AttritionSummaryResponse>>> getAllPredictions() {
        log.info("Requesting attrition predictions for all active employees");
        List<AttritionSummaryResponse> response = attritionPredictionService.getAllPredictions();
        return ResponseEntity.ok(ApiResponse.success("Attrition summaries retrieved", response));
    }
}
