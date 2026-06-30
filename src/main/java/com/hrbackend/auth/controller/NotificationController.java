package com.hrbackend.auth.controller;

import com.hrbackend.auth.dto.*;
import com.hrbackend.auth.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for Notification / Email management.
 * Send email: ADMIN only
 * View logs: ADMIN/MANAGER
 */
@RestController
@RequestMapping("/notify")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /**
     * POST /notify/email — Send a custom email notification.
     * ADMIN only.
     */
    @PostMapping("/email")
    @PreAuthorize("hasAuthority('notification:send')")
    public ResponseEntity<ApiResponse<String>> sendEmail(
            @Valid @RequestBody EmailRequest request) {
        notificationService.sendEmail(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.<String>builder()
                        .status(202)
                        .message("Email queued for delivery")
                        .data("Email will be sent to: " + request.getTo())
                        .timestamp(java.time.LocalDateTime.now())
                        .build());
    }

    /**
     * POST /notify/test — Send a test email to verify SMTP config.
     * ADMIN only.
     */
    @PostMapping("/test")
    @PreAuthorize("hasAuthority('notification:send')")
    public ResponseEntity<ApiResponse<String>> sendTestEmail(@RequestParam String to) {
        EmailRequest request = EmailRequest.builder()
                .to(to)
                .subject("HR Backend - Test Email")
                .body("<h2>✅ SMTP Configuration Working!</h2><p>This is a test email from HR Backend.</p>")
                .emailType("TEST")
                .build();
        notificationService.sendEmail(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.<String>builder()
                        .status(202)
                        .message("Test email queued")
                        .data("Sending test to: " + to)
                        .timestamp(java.time.LocalDateTime.now())
                        .build());
    }

    /**
     * GET /notify/logs — Get all email logs.
     * ADMIN only.
     */
    @GetMapping("/logs")
    @PreAuthorize("hasAuthority('notification:view_logs')")
    public ResponseEntity<ApiResponse<PagedResponse<EmailLogResponse>>> getLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PagedResponse<EmailLogResponse> response = notificationService.getAllLogs(page, size);
        return ResponseEntity.ok(ApiResponse.success("Email logs retrieved", response));
    }

    /**
     * GET /notify/logs/recipient?email=x@y.com — Get logs by recipient.
     * ADMIN only.
     */
    @GetMapping("/logs/recipient")
    @PreAuthorize("hasAuthority('notification:view_logs')")
    public ResponseEntity<ApiResponse<PagedResponse<EmailLogResponse>>> getLogsByRecipient(
            @RequestParam String email,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PagedResponse<EmailLogResponse> response = notificationService.getLogsByRecipient(email, page, size);
        return ResponseEntity.ok(ApiResponse.success("Email logs for " + email, response));
    }
}
