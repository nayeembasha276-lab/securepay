package com.securepay.controller;

import com.securepay.config.SecurityConfig;
import com.securepay.dto.WalletResponse;
import com.securepay.security.CustomUserDetailsService;
import com.securepay.security.JwtService;
import com.securepay.service.WalletService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = WalletController.class)
@Import(SecurityConfig.class)
class WalletControllerTest {

    private static final String EMAIL = "wallet-user@example.com";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WalletService walletService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    @WithMockUser(username = EMAIL)
    void createWalletShouldReturnCreatedWallet() throws Exception {
        when(walletService.createWallet(EMAIL))
                .thenReturn(walletResponse(12L, "0.00",
                        "Wallet created successfully"));

        mockMvc.perform(post("/api/v1/wallets"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.walletId").value(12))
                .andExpect(jsonPath("$.balance").value(0.0))
                .andExpect(jsonPath("$.message")
                        .value("Wallet created successfully"));

        verify(walletService).createWallet(EMAIL);
    }

    @Test
    @WithMockUser(username = EMAIL)
    void getWalletBalanceShouldReturnBalance() throws Exception {
        when(walletService.getWalletBalance(EMAIL))
                .thenReturn(walletResponse(12L, "145.75",
                        "Wallet balance retrieved successfully"));

        mockMvc.perform(get("/api/v1/wallets/balance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId").value(12))
                .andExpect(jsonPath("$.balance").value(145.75))
                .andExpect(jsonPath("$.message")
                        .value("Wallet balance retrieved successfully"));

        verify(walletService).getWalletBalance(EMAIL);
    }

    @Test
    @WithMockUser(username = EMAIL)
    void topUpShouldReturnUpdatedWallet() throws Exception {
        when(walletService.topUpWallet(EMAIL, new BigDecimal("25.50")))
                .thenReturn(walletResponse(12L, "171.25",
                        "Wallet topped up successfully"));

        mockMvc.perform(post("/api/v1/wallets/top-up")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "amount": 25.50
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId").value(12))
                .andExpect(jsonPath("$.balance").value(171.25))
                .andExpect(jsonPath("$.message")
                        .value("Wallet topped up successfully"));

        verify(walletService).topUpWallet(EMAIL, new BigDecimal("25.50"));
    }

    @Test
    @WithMockUser(username = EMAIL)
    void topUpShouldRejectInvalidAmount() throws Exception {
        mockMvc.perform(post("/api/v1/wallets/top-up")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "amount": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.messages.amount")
                        .value("Top-up amount must be greater than zero"));

        verifyNoInteractions(walletService);
    }

    @Test
    void walletEndpointsShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/wallets/balance"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Authentication required"));

        verifyNoInteractions(walletService);
    }

    @Test
    @WithMockUser(username = EMAIL)
    void createWalletShouldReturnConflictForDuplicateWallet()
            throws Exception {
        when(walletService.createWallet(EMAIL))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.CONFLICT, "Wallet already exists"));

        mockMvc.perform(post("/api/v1/wallets"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value("Wallet already exists"));

        verify(walletService).createWallet(EMAIL);
    }

    private WalletResponse walletResponse(
            Long walletId, String balance, String message) {
        return WalletResponse.builder()
                .walletId(walletId)
                .balance(new BigDecimal(balance))
                .createdAt(LocalDateTime.of(2026, 12, 20, 12, 0))
                .message(message)
                .build();
    }
}
