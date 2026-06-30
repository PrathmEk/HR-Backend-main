package com.hrbackend.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

/**
 * DTO for refresh token request.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RefreshTokenRequest {

    @NotBlank(message = "Refresh token is required")
    private String refreshToken;
}
