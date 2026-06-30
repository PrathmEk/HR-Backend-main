package com.hrbackend.auth.controller;

import com.hrbackend.auth.dto.ApiResponse;
import com.hrbackend.auth.dto.DashboardResponse;
import com.hrbackend.auth.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Dashboard controller — aggregated HR metrics.
 * Accessible by any authenticated user with employee:view permission.
 */
@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /**
     * GET /dashboard/summary — Full dashboard with all metrics.
     */
    @GetMapping("/summary")
    @PreAuthorize("hasAuthority('employee:view')")
    public ResponseEntity<ApiResponse<DashboardResponse>> getDashboardSummary() {
        DashboardResponse response = dashboardService.getDashboardSummary();
        return ResponseEntity.ok(ApiResponse.success("Dashboard summary retrieved", response));
    }
}
