package com.hrbackend.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

/**
 * DTO for verifying TOTP code during MFA login.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MfaVerifyRequest {

    @NotBlank(message = "Email is required")
    private String email;

    @NotBlank(message = "TOTP code is required")
    private String code;

    /**
     * Temporary token issued after password verification (pre-MFA).
     */
    @NotBlank(message = "MFA token is required")
    private String mfaToken;
}
