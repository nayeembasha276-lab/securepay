package com.securepay.controller;

import com.securepay.dto.TopUpRequest;
import com.securepay.dto.WalletResponse;
import com.securepay.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/wallets")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @PostMapping
    public ResponseEntity<WalletResponse> createWallet(
            Authentication authentication) {

        WalletResponse response =
                walletService.createWallet(authentication.getName());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/balance")
    public ResponseEntity<WalletResponse> getWalletBalance(
            Authentication authentication) {

        WalletResponse response =
                walletService.getWalletBalance(authentication.getName());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/top-up")
    public ResponseEntity<WalletResponse> topUpWallet(
            @Valid @RequestBody TopUpRequest request,
            Authentication authentication) {

        WalletResponse response = walletService.topUpWallet(
                authentication.getName(),
                request.getAmount()
        );

        return ResponseEntity.ok(response);
    }
}