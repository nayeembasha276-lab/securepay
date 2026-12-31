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
@Schema(description = "Completed wallet transfer details.")
public class TransferResponse {

    @Schema(description = "Unique transaction ID.", example = "105")
    private Long transactionId;
    @Schema(description = "Sender wallet ID.", example = "41")
    private Long senderWalletId;
    @Schema(description = "Receiver wallet ID.", example = "42")
    private Long receiverWalletId;
    @Schema(description = "Transferred amount.", example = "10.00")
    private BigDecimal amount;
    @Schema(description = "Transaction outcome.", example = "SUCCESS")
    private String status;
    @Schema(description = "Transaction creation timestamp.",
            example = "2026-12-31T08:00:00")
    private LocalDateTime createdAt;
    @Schema(description = "Result message.",
            example = "Money transferred successfully")
    private String message;
}