package com.securepay.dto;

import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class RefreshTokenRequest {

    @NotBlank(message = "Refresh token is required")
    @Schema(description = "Refresh token returned by login or a previous "
            + "refresh request.", example = "eyJ...refresh-token",
            writeOnly = true, requiredMode = Schema.RequiredMode.REQUIRED)
    private String refreshToken;
}