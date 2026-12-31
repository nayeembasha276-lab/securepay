package com.securepay.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransferRequest {

    @NotNull(message = "Receiver wallet ID is required")
    @Positive(message = "Receiver wallet ID must be positive")
    @Schema(description = "ID of the wallet receiving the transfer.",
            example = "42", minimum = "1",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long receiverWalletId;

    @NotNull(message = "Transfer amount is required")
    @DecimalMin(value = "0.01", message = "Transfer amount must be greater than zero")
    @Digits(integer = 17, fraction = 2,
            message = "Amount must have maximum 2 decimal places")
    @Schema(description = "Positive transfer amount, with at most two decimal "
            + "places.", example = "10.00",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal amount;
}