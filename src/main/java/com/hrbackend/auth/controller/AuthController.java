package com.hrbackend.auth.controller;

import com.hrbackend.auth.dto.*;
import com.hrbackend.auth.service.AuthService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for authentication endpoints.
 * All endpoints under /auth/** are publicly accessible.
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    // ==================== Core Auth ====================

    /**
     * POST /auth/register — Register a new user account.
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        log.info("Registration request for email: {}", request.getEmail());
        AuthResponse authResponse = authService.register(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.created("User registered successfully", authResponse));
    }

    /**
     * POST /auth/login — Authenticate user and return JWT + refresh token.
     * If MFA is enabled, returns mfaRequired=true.
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        log.info("Login request for email: {}", request.getEmail());
        AuthResponse authResponse = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success("Login successful", authResponse));
    }

    /**
     * POST /auth/refresh — Get a new access token using a refresh token.
     * Implements token rotation for security.
     */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        log.info("Token refresh request");
        AuthResponse authResponse = authService.refreshToken(request);
        return ResponseEntity.ok(ApiResponse.success("Token refreshed successfully", authResponse));
    }

    /**
     * POST /auth/logout — Invalidate the JWT + all refresh tokens.
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(@RequestHeader("Authorization") String authHeader) {
        log.info("Logout request received");
        authService.logout(authHeader);
        return ResponseEntity.ok(ApiResponse.success("Logged out successfully"));
    }

    // ==================== MFA (TOTP) ====================

    /**
     * POST /auth/mfa/setup — Generate TOTP secret for MFA setup.
     * Requires authentication. Returns the secret and QR code URI.
     */
    @PostMapping("/mfa/setup")
    public ResponseEntity<ApiResponse<MfaSetupResponse>> setupMfa(Authentication auth) {
        log.info("MFA setup request for user: {}", auth.getName());
        MfaSetupResponse response = authService.enableMfa(auth.getName());
        return ResponseEntity.ok(ApiResponse.success("MFA setup initiated", response));
    }

    /**
     * POST /auth/mfa/confirm — Confirm MFA setup with a TOTP code.
     * Enables MFA after successful code verification.
     */
    @PostMapping("/mfa/confirm")
    public ResponseEntity<ApiResponse<AuthResponse>> confirmMfa(
            Authentication auth,
            @RequestParam String code) {
        log.info("MFA confirm request for user: {}", auth.getName());
        AuthResponse response = authService.confirmMfa(auth.getName(), code);
        return ResponseEntity.ok(ApiResponse.success("MFA enabled successfully", response));
    }

    /**
     * POST /auth/mfa/verify — Verify TOTP code during MFA login.
     */
    @PostMapping("/mfa/verify")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyMfa(@Valid @RequestBody MfaVerifyRequest request) {
        log.info("MFA verify request for email: {}", request.getEmail());
        AuthResponse response = authService.verifyMfa(request);
        return ResponseEntity.ok(ApiResponse.success("MFA verification successful", response));
    }

    /**
     * POST /auth/mfa/disable — Disable MFA (requires valid TOTP code).
     */
    @PostMapping("/mfa/disable")
    public ResponseEntity<ApiResponse<Void>> disableMfa(
            Authentication auth,
            @RequestParam String code) {
        log.info("MFA disable request for user: {}", auth.getName());
        authService.disableMfa(auth.getName(), code);
        return ResponseEntity.ok(ApiResponse.success("MFA disabled successfully"));
    }

    // ==================== Password Reset ====================

    /**
     * POST /auth/forgot-password — Send a password reset token via email.
     */
    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        log.info("Forgot password request for email: {}", request.getEmail());
        authService.forgotPassword(request);
        return ResponseEntity.ok(ApiResponse.success(
                "If an account exists with this email, a password reset link has been sent."));
    }

    /**
     * POST /auth/reset-password — Reset password using the reset token.
     */
    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        log.info("Password reset request received");
        authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.success("Password has been reset successfully"));
    }
}
