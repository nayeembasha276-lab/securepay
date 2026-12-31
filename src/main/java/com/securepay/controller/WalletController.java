package com.securepay.controller;

import com.securepay.dto.TopUpRequest;
import com.securepay.dto.WalletResponse;
import com.securepay.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/wallets")
@RequiredArgsConstructor
@Tag(name = "Wallets", description = "Create and manage the authenticated user's wallet.")
@SecurityRequirement(name = "bearerAuth")
public class WalletController {

    private final WalletService walletService;

    @PostMapping
    @Operation(
            summary = "Create a wallet",
            description = "Creates a wallet for the authenticated user. Each "
                    + "user can have one wallet.")
    @ApiResponses({
            @ApiResponse(responseCode = "201",
                    description = "Wallet created",
                    content = @Content(schema =
                            @Schema(implementation = WalletResponse.class))),
            @ApiResponse(responseCode = "401",
                    description = "Authentication is required"),
            @ApiResponse(responseCode = "404",
                    description = "User account was not found"),
            @ApiResponse(responseCode = "409",
                    description = "User already has a wallet"),
            @ApiResponse(responseCode = "429",
                    description = "Request rate limit exceeded")
    })
    public ResponseEntity<WalletResponse> createWallet(
            Authentication authentication) {

        WalletResponse response =
                walletService.createWallet(authentication.getName());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/balance")
    @Operation(
            summary = "Get wallet balance",
            description = "Returns the authenticated user's wallet and current balance.")
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Wallet balance returned",
                    content = @Content(schema =
                            @Schema(implementation = WalletResponse.class))),
            @ApiResponse(responseCode = "401",
                    description = "Authentication is required"),
            @ApiResponse(responseCode = "404",
                    description = "User or wallet was not found"),
            @ApiResponse(responseCode = "429",
                    description = "Request rate limit exceeded")
    })
    public ResponseEntity<WalletResponse> getWalletBalance(
            Authentication authentication) {

        WalletResponse response =
                walletService.getWalletBalance(authentication.getName());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/top-up")
    @Operation(
            summary = "Top up wallet",
            description = "Adds a positive amount with at most two decimal "
                    + "places to the authenticated user's wallet.")
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Wallet topped up",
                    content = @Content(schema =
                            @Schema(implementation = WalletResponse.class))),
            @ApiResponse(responseCode = "400",
                    description = "Amount is invalid"),
            @ApiResponse(responseCode = "401",
                    description = "Authentication is required"),
            @ApiResponse(responseCode = "404",
                    description = "User or wallet was not found"),
            @ApiResponse(responseCode = "429",
                    description = "Request rate limit exceeded")
    })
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