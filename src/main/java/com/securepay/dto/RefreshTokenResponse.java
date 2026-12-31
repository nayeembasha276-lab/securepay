package com.securepay.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(description = "Rotated access and refresh tokens.")
public class RefreshTokenResponse {

    @Schema(description = "Short-lived JWT for Authorization: Bearer requests.",
            example = "eyJ...access-token")
    private String accessToken;
    @Schema(description = "New refresh token; the submitted token is invalidated.",
            example = "eyJ...refresh-token")
    private String refreshToken;
    @Schema(description = "Authorization scheme.", example = "Bearer")
    private String tokenType;
    @Schema(description = "Access token lifetime in milliseconds.",
            example = "900000")
    private long expiresIn;
}