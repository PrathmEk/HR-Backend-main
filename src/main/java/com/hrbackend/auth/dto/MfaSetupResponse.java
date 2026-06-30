package com.hrbackend.auth.dto;

import lombok.*;

/**
 * DTO for MFA setup response (enable MFA).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MfaSetupResponse {
    private String secret;
    private String qrCodeUri;
    private String message;
}
