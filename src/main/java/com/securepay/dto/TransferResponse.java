package com.securepay.dto;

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
public class TransferResponse {

    private Long transactionId;
    private Long senderWalletId;
    private Long receiverWalletId;
    private BigDecimal amount;
    private String status;
    private LocalDateTime createdAt;
    private String message;
}