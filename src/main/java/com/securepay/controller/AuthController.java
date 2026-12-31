package com.securepay.controller;

import com.securepay.dto.*;
import com.securepay.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(
            summary = "Register a SecurePay user",
            description = "Creates a user account. The email must be unique and "
                    + "the password must contain at least eight characters.")
    @ApiResponses({
            @ApiResponse(responseCode = "201",
                    description = "User registered",
                    content = @Content(schema =
                            @Schema(implementation = RegisterResponse.class))),
            @ApiResponse(responseCode = "400",
                    description = "Request validation failed"),
            @ApiResponse(responseCode = "409",
                    description = "Email is already registered"),
            @ApiResponse(responseCode = "429",
                    description = "Request rate limit exceeded")
    })
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        RegisterResponse response = authService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/login")
    @Operation(
            summary = "Log in",
            description = "Authenticates the supplied credentials and returns "
                    + "a short-lived access token and refresh token.")
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Authentication succeeded",
                    content = @Content(schema =
                            @Schema(implementation = LoginResponse.class))),
            @ApiResponse(responseCode = "400",
                    description = "Request validation failed"),
            @ApiResponse(responseCode = "401",
                    description = "Email or password is invalid"),
            @ApiResponse(responseCode = "429",
                    description = "Request rate limit exceeded")
    })
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        LoginResponse response = authService.login(request);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    @Operation(
            summary = "Refresh access token",
            description = "Rotates a valid refresh token and returns a new "
                    + "access token and refresh token.")
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Tokens rotated successfully",
                    content = @Content(schema =
                            @Schema(implementation =
                                    RefreshTokenResponse.class))),
            @ApiResponse(responseCode = "400",
                    description = "Request validation failed"),
            @ApiResponse(responseCode = "401",
                    description = "Refresh token is invalid, expired, or revoked"),
            @ApiResponse(responseCode = "429",
                    description = "Request rate limit exceeded")
    })
    public ResponseEntity<RefreshTokenResponse> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request) {

        RefreshTokenResponse response =
                authService.refreshAccessToken(request.getRefreshToken());

        return ResponseEntity.ok(response);
    }
}
