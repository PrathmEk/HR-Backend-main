package com.hrbackend.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

/**
 * DTO for JWT authentication response.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuthResponse {

    private String token;
    private String refreshToken;
    private String type;
    private String email;
    private String name;
    private String role;
    private long expiresIn;

    // MFA
    private Boolean mfaRequired;
    private String mfaSecret;     // Only returned during MFA setup
    private String mfaQrCodeUri;  // Only returned during MFA setup
}
