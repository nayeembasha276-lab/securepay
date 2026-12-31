package com.securepay.controller;

import com.securepay.dto.TransactionHistoryResponse;
import com.securepay.dto.TransferRequest;
import com.securepay.dto.TransferResponse;
import com.securepay.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
@Tag(name = "Transactions", description = "Transfer funds between SecurePay wallets.")
@SecurityRequirement(name = "bearerAuth")
public class TransactionController {

    private final TransactionService transactionService;

    @GetMapping
    @Operation(
            summary = "Get transaction history",
            description = "Returns a page of transactions involving the "
                    + "authenticated user's wallet, ordered newest first.")
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Transaction history returned",
                    content = @Content(schema =
                            @Schema(implementation =
                                    TransactionHistoryResponse.class))),
            @ApiResponse(responseCode = "400",
                    description = "Page must be zero or greater and size must "
                            + "be between 1 and 100"),
            @ApiResponse(responseCode = "401",
                    description = "Authentication is required"),
            @ApiResponse(responseCode = "404",
                    description = "Authenticated user or wallet was not found"),
            @ApiResponse(responseCode = "429",
                    description = "Request rate limit exceeded")
    })
    public ResponseEntity<TransactionHistoryResponse> getTransactionHistory(
            @Parameter(description = "Zero-based page index.", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of transactions per page "
                    + "(maximum 100).", example = "10")
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {

        TransactionHistoryResponse response =
                transactionService.getTransactionHistory(
                        authentication.getName(), page, size);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/transfer")
    @Operation(
            summary = "Transfer funds",
            description = "Transfers a positive amount from the authenticated "
                    + "user's wallet to a different wallet. Amounts may have "
                    + "at most two decimal places.")
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Transfer completed",
                    content = @Content(schema =
                            @Schema(implementation = TransferResponse.class))),
            @ApiResponse(responseCode = "400",
                    description = "Amount is invalid, balance is insufficient, "
                            + "or destination is the sender's own wallet"),
            @ApiResponse(responseCode = "401",
                    description = "Authentication is required"),
            @ApiResponse(responseCode = "404",
                    description = "Sender or receiver wallet was not found"),
            @ApiResponse(responseCode = "429",
                    description = "Request rate limit exceeded")
    })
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