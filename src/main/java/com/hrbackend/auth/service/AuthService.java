package com.hrbackend.auth.service;

import com.hrbackend.auth.dto.*;
import com.hrbackend.auth.entity.BlacklistedToken;
import com.hrbackend.auth.entity.RefreshToken;
import com.hrbackend.auth.entity.Role;
import com.hrbackend.auth.entity.User;
import com.hrbackend.auth.exception.AuthException;
import com.hrbackend.auth.exception.TokenExpiredException;
import com.hrbackend.auth.repository.BlacklistedTokenRepository;
import com.hrbackend.auth.repository.RefreshTokenRepository;
import com.hrbackend.auth.repository.UserRepository;
import com.hrbackend.auth.security.JwtTokenProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.UUID;

/**
 * Core authentication service handling registration, login, logout,
 * refresh tokens, MFA (TOTP), forgot password, and reset password.
 */
@Service
@Transactional
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final int MAX_ACTIVE_REFRESH_TOKENS = 5;

    private final UserRepository userRepository;
    private final BlacklistedTokenRepository blacklistedTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthenticationManager authenticationManager;
    private final EmailService emailService;
    private final TotpService totpService;

    @Value("${jwt.refresh-expiration:604800000}") // 7 days default
    private long refreshTokenExpirationMs;

    public AuthService(UserRepository userRepository,
                       BlacklistedTokenRepository blacklistedTokenRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider,
                       AuthenticationManager authenticationManager,
                       EmailService emailService,
                       TotpService totpService) {
        this.userRepository = userRepository;
        this.blacklistedTokenRepository = blacklistedTokenRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.authenticationManager = authenticationManager;
        this.emailService = emailService;
        this.totpService = totpService;
    }

    // ==================== Registration ====================

    /**
     * Register a new user account.
     */
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new AuthException("Email is already registered: " + request.getEmail());
        }

        Role role = Role.USER;
        if (request.getRole() != null && !request.getRole().isBlank()) {
            try {
                role = Role.valueOf(request.getRole().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new AuthException("Invalid role: " + request.getRole() + ". Valid roles: USER, MANAGER, ADMIN");
            }
        }

        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail().toLowerCase().trim())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(role)
                .build();

        user = userRepository.save(user);
        log.info("User registered successfully: {}", user.getEmail());

        return buildAuthResponse(user);
    }

    // ==================== Login ====================

    /**
     * Authenticate user and return JWT.
     * If MFA is enabled, returns mfaRequired=true with a temporary mfaToken.
     */
    public AuthResponse login(LoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getEmail().toLowerCase().trim(),
                            request.getPassword()
                    )
            );

            User user = (User) authentication.getPrincipal();

            // If MFA is enabled, return partial response
            if (user.isMfaEnabled()) {
                String mfaToken = jwtTokenProvider.generateToken(user); // short-lived
                log.info("MFA required for user: {}", user.getEmail());
                return AuthResponse.builder()
                        .mfaRequired(true)
                        .email(user.getEmail())
                        .token(mfaToken) // temp token for MFA verification
                        .type("Bearer")
                        .build();
            }

            log.info("User logged in successfully: {}", user.getEmail());
            return buildAuthResponse(user);

        } catch (BadCredentialsException e) {
            throw new AuthException("Invalid email or password");
        }
    }

    // ==================== MFA ====================

    /**
     * Enable MFA for the current user. Returns the TOTP secret and QR URI.
     */
    public MfaSetupResponse enableMfa(String email) {
        User user = findUserByEmail(email);

        if (user.isMfaEnabled()) {
            throw new AuthException("MFA is already enabled for this account");
        }

        String secret = totpService.generateSecret();
        user.setMfaSecret(secret);
        userRepository.save(user);

        String qrUri = totpService.generateQrCodeUri(secret, email);
        log.info("MFA setup initiated for user: {}", email);

        return MfaSetupResponse.builder()
                .secret(secret)
                .qrCodeUri(qrUri)
                .message("Scan the QR code in your authenticator app, then verify with POST /auth/mfa/confirm")
                .build();
    }

    /**
     * Confirm MFA setup by verifying a TOTP code.
     */
    public AuthResponse confirmMfa(String email, String code) {
        User user = findUserByEmail(email);

        if (user.getMfaSecret() == null) {
            throw new AuthException("MFA not set up. Call POST /auth/mfa/setup first");
        }

        if (!totpService.verifyCode(user.getMfaSecret(), code)) {
            throw new AuthException("Invalid TOTP code. Please try again");
        }

        user.setMfaEnabled(true);
        userRepository.save(user);
        log.info("MFA enabled successfully for user: {}", email);

        return buildAuthResponse(user);
    }

    /**
     * Verify TOTP code during MFA login.
     */
    public AuthResponse verifyMfa(MfaVerifyRequest request) {
        // Validate the temporary MFA token
        if (!jwtTokenProvider.isTokenValid(request.getMfaToken())) {
            throw new AuthException("MFA token is invalid or expired");
        }

        String tokenEmail = jwtTokenProvider.extractUsername(request.getMfaToken());
        if (!tokenEmail.equals(request.getEmail().toLowerCase().trim())) {
            throw new AuthException("MFA token does not match the email");
        }

        User user = findUserByEmail(request.getEmail());

        if (!user.isMfaEnabled()) {
            throw new AuthException("MFA is not enabled for this account");
        }

        if (!totpService.verifyCode(user.getMfaSecret(), request.getCode())) {
            throw new AuthException("Invalid TOTP code");
        }

        // Blacklist the temp MFA token
        blacklistToken(request.getMfaToken());

        log.info("MFA verified successfully for user: {}", user.getEmail());
        return buildAuthResponse(user);
    }

    /**
     * Disable MFA for a user.
     */
    public void disableMfa(String email, String code) {
        User user = findUserByEmail(email);

        if (!user.isMfaEnabled()) {
            throw new AuthException("MFA is not enabled for this account");
        }

        if (!totpService.verifyCode(user.getMfaSecret(), code)) {
            throw new AuthException("Invalid TOTP code");
        }

        user.setMfaEnabled(false);
        user.setMfaSecret(null);
        userRepository.save(user);
        log.info("MFA disabled for user: {}", email);
    }

    // ==================== Refresh Token ====================

    /**
     * Refresh the access token using a valid refresh token.
     * Implements token rotation: old refresh token is revoked, new one issued.
     */
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(request.getRefreshToken())
                .orElseThrow(() -> new AuthException("Invalid refresh token"));

        if (refreshToken.isRevoked()) {
            // Possible token theft — revoke ALL tokens for this user
            refreshTokenRepository.revokeAllByUserId(refreshToken.getUser().getId());
            log.warn("Reuse of revoked refresh token detected for user: {}", refreshToken.getUser().getEmail());
            throw new AuthException("Refresh token has been revoked. All sessions invalidated for security");
        }

        if (refreshToken.isExpired()) {
            throw new TokenExpiredException("Refresh token has expired. Please log in again");
        }

        // Revoke old refresh token (rotation)
        refreshToken.setRevoked(true);
        refreshTokenRepository.save(refreshToken);

        User user = refreshToken.getUser();
        log.info("Token refreshed for user: {}", user.getEmail());

        return buildAuthResponse(user);
    }

    // ==================== Logout ====================

    /**
     * Logout user by blacklisting the JWT token and revoking refresh tokens.
     */
    public void logout(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new AuthException("Invalid authorization header");
        }

        String token = authHeader.substring(7);

        if (!jwtTokenProvider.isTokenValid(token)) {
            throw new AuthException("Invalid or expired token");
        }

        if (blacklistedTokenRepository.existsByToken(token)) {
            throw new AuthException("Token is already invalidated");
        }

        blacklistToken(token);

        // Also revoke all refresh tokens for this user
        String email = jwtTokenProvider.extractUsername(token);
        User user = findUserByEmail(email);
        int revoked = refreshTokenRepository.revokeAllByUserId(user.getId());

        log.info("User logged out: {} ({} refresh tokens revoked)", email, revoked);
    }

    // ==================== Password Reset ====================

    /**
     * Generate and send a password reset token via email.
     */
    public void forgotPassword(ForgotPasswordRequest request) {
        User user = userRepository.findByEmail(request.getEmail().toLowerCase().trim())
                .orElseThrow(() -> new AuthException("No account found with email: " + request.getEmail()));

        String resetToken = UUID.randomUUID().toString();
        user.setResetToken(resetToken);
        user.setResetTokenExpiry(LocalDateTime.now().plusMinutes(30));
        userRepository.save(user);

        emailService.sendPasswordResetEmail(user.getEmail(), user.getName(), resetToken);
        log.info("Password reset token generated for user: {}", user.getEmail());
    }

    /**
     * Reset user password using the reset token.
     */
    public void resetPassword(ResetPasswordRequest request) {
        User user = userRepository.findByResetToken(request.getToken())
                .orElseThrow(() -> new AuthException("Invalid reset token"));

        if (user.getResetTokenExpiry() == null || user.getResetTokenExpiry().isBefore(LocalDateTime.now())) {
            user.setResetToken(null);
            user.setResetTokenExpiry(null);
            userRepository.save(user);
            throw new TokenExpiredException("Password reset token has expired. Please request a new one.");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setResetToken(null);
        user.setResetTokenExpiry(null);
        userRepository.save(user);

        // Revoke all refresh tokens on password change
        refreshTokenRepository.revokeAllByUserId(user.getId());

        log.info("Password reset successful for user: {}", user.getEmail());
    }

    // ==================== Private Helpers ====================

    private AuthResponse buildAuthResponse(User user) {
        String accessToken = jwtTokenProvider.generateToken(user);
        RefreshToken refreshToken = createRefreshToken(user);

        return AuthResponse.builder()
                .token(accessToken)
                .refreshToken(refreshToken.getToken())
                .type("Bearer")
                .email(user.getEmail())
                .name(user.getName())
                .role(user.getRole().name())
                .expiresIn(jwtTokenProvider.getExpirationMs() / 1000)
                .build();
    }

    private RefreshToken createRefreshToken(User user) {
        // Limit active refresh tokens per user
        long activeCount = refreshTokenRepository.countActiveByUserId(user.getId(), LocalDateTime.now());
        if (activeCount >= MAX_ACTIVE_REFRESH_TOKENS) {
            refreshTokenRepository.revokeAllByUserId(user.getId());
            log.info("Max refresh tokens reached for user {}, all revoked", user.getEmail());
        }

        LocalDateTime expiryDate = LocalDateTime.now()
                .plusSeconds(refreshTokenExpirationMs / 1000);

        RefreshToken refreshToken = RefreshToken.builder()
                .token(UUID.randomUUID().toString())
                .user(user)
                .expiryDate(expiryDate)
                .build();

        return refreshTokenRepository.save(refreshToken);
    }

    private void blacklistToken(String token) {
        Date expiry = jwtTokenProvider.extractExpiration(token);
        LocalDateTime expiryLdt = Instant.ofEpochMilli(expiry.getTime())
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();

        BlacklistedToken blacklistedToken = BlacklistedToken.builder()
                .token(token)
                .expiryDate(expiryLdt)
                .build();

        blacklistedTokenRepository.save(blacklistedToken);
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmail(email.toLowerCase().trim())
                .orElseThrow(() -> new AuthException("User not found: " + email));
    }
}
