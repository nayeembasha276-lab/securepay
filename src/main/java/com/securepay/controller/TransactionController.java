package com.securepay.controller;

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