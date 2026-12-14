package com.securepay.controller;

import com.securepay.dto.TransferRequest;
import com.securepay.dto.TransferResponse;
import com.securepay.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping("/transfer")
    public ResponseEntity<TransferResponse> transferMoney(
            @Valid @RequestBody TransferRequest request,
            Authentication authentication) {

        TransferResponse response = transactionService.transferMoney(
                authentication.getName(),
                request
        );

        return ResponseEntity.ok(response);
    }
}