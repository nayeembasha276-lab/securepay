package com.securepay.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TopUpRequest {

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Top-up amount must be greater than zero")
    @Digits(integer = 17, fraction = 2,
            message = "Amount must have maximum 2 decimal places")
    @Schema(description = "Positive top-up amount, with at most two decimal "
            + "places.", example = "25.50",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal amount;
}