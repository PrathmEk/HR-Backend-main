package com.hrbackend.auth.controller;

import com.hrbackend.auth.dto.ApiResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Demo controller to demonstrate role-based access control.
 * These endpoints require authentication and specific roles.
 */
@RestController
@RequestMapping("/api")
public class DemoController {

    /**
     * GET /api/profile
     * Accessible by any authenticated user (USER, MANAGER, ADMIN).
     */
    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getProfile(Authentication authentication) {
        Map<String, Object> profile = Map.of(
                "email", authentication.getName(),
                "authorities", authentication.getAuthorities().toString(),
                "message", "Welcome! You are authenticated."
        );
        return ResponseEntity.ok(ApiResponse.success("Profile retrieved", profile));
    }

    /**
     * GET /api/manager/dashboard
     * Accessible only by MANAGER and ADMIN roles.
     */
    @GetMapping("/manager/dashboard")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, String>>> getManagerDashboard() {
        Map<String, String> data = Map.of(
                "message", "Welcome to the Manager Dashboard!",
                "access_level", "MANAGER"
        );
        return ResponseEntity.ok(ApiResponse.success("Manager dashboard accessed", data));
    }

    /**
     * GET /api/admin/dashboard
     * Accessible only by ADMIN role.
     */
    @GetMapping("/admin/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, String>>> getAdminDashboard() {
        Map<String, String> data = Map.of(
                "message", "Welcome to the Admin Dashboard!",
                "access_level", "ADMIN"
        );
        return ResponseEntity.ok(ApiResponse.success("Admin dashboard accessed", data));
    }
}
