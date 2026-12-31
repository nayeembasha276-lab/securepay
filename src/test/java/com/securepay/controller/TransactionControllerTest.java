package com.securepay.controller;

import com.securepay.config.SecurityConfig;
import com.securepay.dto.TransactionHistoryItemResponse;
import com.securepay.dto.TransactionHistoryResponse;
import com.securepay.dto.TransferRequest;
import com.securepay.dto.TransferResponse;
import com.securepay.security.CustomUserDetailsService;
import com.securepay.security.JwtService;
import com.securepay.service.TransactionService;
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
import java.util.List;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TransactionController.class)
@Import(SecurityConfig.class)
class TransactionControllerTest {

    private static final String EMAIL = "sender@example.com";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransactionService transactionService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    @WithMockUser(username = EMAIL)
    void transactionHistoryShouldReturnPaginatedTransactions()
            throws Exception {
        TransactionHistoryItemResponse item =
                TransactionHistoryItemResponse.builder()
                        .transactionId(40L)
                        .senderWalletId(10L)
                        .receiverWalletId(20L)
                        .amount(new BigDecimal("25.50"))
                        .status("SUCCESS")
                        .createdAt(LocalDateTime.of(2026, 12, 20, 12, 0))
                        .build();
        TransactionHistoryResponse response =
                TransactionHistoryResponse.builder()
                        .content(List.of(item))
                        .page(0)
                        .size(10)
                        .totalElements(1)
                        .totalPages(1)
                        .last(true)
                        .build();
        when(transactionService.getTransactionHistory(EMAIL, 0, 10))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/transactions?page=0&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].transactionId").value(40))
                .andExpect(jsonPath("$.content[0].senderWalletId").value(10))
                .andExpect(jsonPath("$.content[0].receiverWalletId").value(20))
                .andExpect(jsonPath("$.content[0].amount").value(25.50))
                .andExpect(jsonPath("$.content[0].status").value("SUCCESS"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.last").value(true));

        verify(transactionService).getTransactionHistory(EMAIL, 0, 10);
    }

    @Test
    @WithMockUser(username = EMAIL)
    void transactionHistoryShouldUseDefaultPaginationParameters()
            throws Exception {
        when(transactionService.getTransactionHistory(EMAIL, 0, 10))
                .thenReturn(TransactionHistoryResponse.builder()
                        .content(List.of())
                        .page(0)
                        .size(10)
                        .totalElements(0)
                        .totalPages(0)
                        .last(true)
                        .build());

        mockMvc.perform(get("/api/v1/transactions"))
                .andExpect(status().isOk());

        verify(transactionService).getTransactionHistory(EMAIL, 0, 10);
    }

    @Test
    @WithMockUser(username = EMAIL)
    void transactionHistoryShouldAcceptExplicitPaginationParameters()
            throws Exception {
        when(transactionService.getTransactionHistory(EMAIL, 2, 5))
                .thenReturn(TransactionHistoryResponse.builder()
                        .content(List.of())
                        .page(2)
                        .size(5)
                        .totalElements(0)
                        .totalPages(0)
                        .last(true)
                        .build());

        mockMvc.perform(get("/api/v1/transactions?page=2&size=5"))
                .andExpect(status().isOk());

        verify(transactionService).getTransactionHistory(EMAIL, 2, 5);
    }

    @Test
    void transactionHistoryShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/transactions?page=0&size=10"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(transactionService);
    }

    @Test
    @WithMockUser(username = EMAIL)
    void transferShouldReturnSuccessfulTransaction() throws Exception {
        TransferResponse response = TransferResponse.builder()
                .transactionId(40L)
                .senderWalletId(10L)
                .receiverWalletId(20L)
                .amount(new BigDecimal("25.50"))
                .status("SUCCESS")
                .createdAt(LocalDateTime.of(2026, 12, 20, 12, 0))
                .message("Money transferred successfully")
                .build();

        when(transactionService.transferMoney(
                org.mockito.ArgumentMatchers.eq(EMAIL),
                org.mockito.ArgumentMatchers.any(TransferRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/transactions/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "receiverWalletId": 20,
                                  "amount": 25.50
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionId").value(40))
                .andExpect(jsonPath("$.senderWalletId").value(10))
                .andExpect(jsonPath("$.receiverWalletId").value(20))
                .andExpect(jsonPath("$.amount").value(25.50))
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.message")
                        .value("Money transferred successfully"));

        verify(transactionService).transferMoney(
                org.mockito.ArgumentMatchers.eq(EMAIL),
                argThat(request ->
                        request.getReceiverWalletId().equals(20L)
                                && request.getAmount().compareTo(
                                new BigDecimal("25.50")) == 0));
    }

    @Test
    @WithMockUser(username = EMAIL)
    void transferShouldRejectInvalidRequest() throws Exception {
        mockMvc.perform(post("/api/v1/transactions/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "receiverWalletId": 0,
                                  "amount": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.messages.receiverWalletId")
                        .value("Receiver wallet ID must be positive"))
                .andExpect(jsonPath("$.messages.amount")
                        .value("Transfer amount must be greater than zero"));

        verifyNoInteractions(transactionService);
    }

    @Test
    @WithMockUser(username = EMAIL)
    void transferShouldReturnBadRequestForInsufficientBalance()
            throws Exception {
        when(transactionService.transferMoney(
                org.mockito.ArgumentMatchers.eq(EMAIL),
                org.mockito.ArgumentMatchers.any(TransferRequest.class)))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Insufficient wallet balance"));

        mockMvc.perform(post("/api/v1/transactions/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "receiverWalletId": 20,
                                  "amount": 25.50
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Insufficient wallet balance"));

        verify(transactionService).transferMoney(
                org.mockito.ArgumentMatchers.eq(EMAIL),
                org.mockito.ArgumentMatchers.any(TransferRequest.class));
    }

    @Test
    void transferShouldRequireAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/transactions/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "receiverWalletId": 20,
                                  "amount": 25.50
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Authentication required"));

        verifyNoInteractions(transactionService);
    }
}
