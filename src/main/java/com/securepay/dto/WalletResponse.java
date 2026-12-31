package com.securepay.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Wallet details and current balance.")
public class WalletResponse {

    @Schema(description = "Wallet ID.", example = "42")
    private Long walletId;

    @Schema(description = "Current wallet balance.", example = "125.50")
    private BigDecimal balance;

    @Schema(description = "Wallet creation timestamp.",
            example = "2026-12-31T08:00:00")
    private LocalDateTime createdAt;

    @Schema(description = "Result message.",
            example = "Wallet balance retrieved successfully")
    private String message;
}