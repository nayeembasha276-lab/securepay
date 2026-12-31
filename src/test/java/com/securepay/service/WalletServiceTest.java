package com.securepay.service;

import com.securepay.dto.WalletResponse;
import com.securepay.entity.User;
import com.securepay.entity.Wallet;
import com.securepay.repository.UserRepository;
import com.securepay.repository.WalletRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private WalletService walletService;

    @Test
    void createWalletShouldCreateWalletSuccessfully() {
        User user = User.builder()
                .id(10L)
                .email("nayeem@example.com")
                .build();
        LocalDateTime createdAt = LocalDateTime.now();
        Wallet savedWallet = Wallet.builder()
                .id(20L)
                .user(user)
                .balance(BigDecimal.ZERO)
                .createdAt(createdAt)
                .build();

        when(userRepository.findByEmail("nayeem@example.com"))
                .thenReturn(Optional.of(user));
        when(walletRepository.findByUserId(10L))
                .thenReturn(Optional.empty());
        when(walletRepository.save(any(Wallet.class)))
                .thenReturn(savedWallet);

        WalletResponse response =
                walletService.createWallet("nayeem@example.com");

        assertEquals(20L, response.getWalletId());
        assertEquals(BigDecimal.ZERO, response.getBalance());
        assertEquals(createdAt, response.getCreatedAt());
        assertEquals("Wallet created successfully", response.getMessage());
        verify(userRepository).findByEmail("nayeem@example.com");
        verify(walletRepository).findByUserId(10L);
        verify(walletRepository).save(any(Wallet.class));
    }

    @Test
    void createWalletShouldRejectDuplicateWallet() {
        User user = User.builder()
                .id(10L)
                .email("nayeem@example.com")
                .build();
        Wallet existingWallet = Wallet.builder()
                .id(20L)
                .user(user)
                .balance(BigDecimal.ZERO)
                .build();

        when(userRepository.findByEmail("nayeem@example.com"))
                .thenReturn(Optional.of(user));
        when(walletRepository.findByUserId(10L))
                .thenReturn(Optional.of(existingWallet));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> walletService.createWallet("nayeem@example.com"));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals("Wallet already exists", exception.getReason());
        verify(walletRepository, never()).save(any(Wallet.class));
    }

    @Test
    void createWalletShouldRejectUnknownUser() {
        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> walletService.createWallet("missing@example.com"));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("User not found", exception.getReason());
        verify(walletRepository, never()).findByUserId(any());
        verify(walletRepository, never()).save(any(Wallet.class));
    }

    @Test
    void getWalletBalanceShouldRetrieveWalletSuccessfully() {
        User user = User.builder()
                .id(10L)
                .email("nayeem@example.com")
                .build();
        LocalDateTime createdAt = LocalDateTime.now();
        Wallet wallet = Wallet.builder()
                .id(20L)
                .user(user)
                .balance(new BigDecimal("125.50"))
                .createdAt(createdAt)
                .build();

        when(userRepository.findByEmail("nayeem@example.com"))
                .thenReturn(Optional.of(user));
        when(walletRepository.findByUserId(10L))
                .thenReturn(Optional.of(wallet));

        WalletResponse response =
                walletService.getWalletBalance("nayeem@example.com");

        assertEquals(20L, response.getWalletId());
        assertEquals(new BigDecimal("125.50"), response.getBalance());
        assertEquals(createdAt, response.getCreatedAt());
        assertEquals("Wallet balance retrieved successfully",
                response.getMessage());
        verify(userRepository).findByEmail("nayeem@example.com");
        verify(walletRepository).findByUserId(10L);
    }

    @Test
    void getWalletBalanceShouldRejectMissingWallet() {
        User user = User.builder()
                .id(10L)
                .email("nayeem@example.com")
                .build();

        when(userRepository.findByEmail("nayeem@example.com"))
                .thenReturn(Optional.of(user));
        when(walletRepository.findByUserId(10L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> walletService.getWalletBalance("nayeem@example.com"));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Wallet not found", exception.getReason());
        verify(walletRepository).findByUserId(10L);
        verify(walletRepository, never()).save(any(Wallet.class));
    }

    @Test
    void topUpWalletShouldAddAmountSuccessfully() {
        User user = User.builder()
                .id(10L)
                .email("nayeem@example.com")
                .build();
        LocalDateTime createdAt = LocalDateTime.now();
        Wallet wallet = Wallet.builder()
                .id(20L)
                .user(user)
                .balance(new BigDecimal("100.00"))
                .createdAt(createdAt)
                .build();

        when(userRepository.findByEmail("nayeem@example.com"))
                .thenReturn(Optional.of(user));
        when(walletRepository.findByUserIdForUpdate(10L))
                .thenReturn(Optional.of(wallet));
        when(walletRepository.save(wallet))
                .thenReturn(wallet);

        WalletResponse response = walletService.topUpWallet(
                "nayeem@example.com",
                new BigDecimal("25.50"));

        assertEquals(20L, response.getWalletId());
        assertEquals(new BigDecimal("125.50"), response.getBalance());
        assertEquals(createdAt, response.getCreatedAt());
        assertEquals("Wallet topped up successfully", response.getMessage());
        verify(walletRepository).findByUserIdForUpdate(10L);
        verify(walletRepository).save(wallet);
    }

    @Test
    void topUpWalletShouldRejectInvalidAmount() {
        ResponseStatusException nullAmountException = assertThrows(
                ResponseStatusException.class,
                () -> walletService.topUpWallet(
                        "nayeem@example.com", null));
        assertEquals(HttpStatus.BAD_REQUEST,
                nullAmountException.getStatusCode());
        assertEquals("Top-up amount must be greater than zero",
                nullAmountException.getReason());

        ResponseStatusException zeroAmountException = assertThrows(
                ResponseStatusException.class,
                () -> walletService.topUpWallet(
                        "nayeem@example.com", BigDecimal.ZERO));
        assertEquals(HttpStatus.BAD_REQUEST,
                zeroAmountException.getStatusCode());
        assertEquals("Top-up amount must be greater than zero",
                zeroAmountException.getReason());

        ResponseStatusException scaleException = assertThrows(
                ResponseStatusException.class,
                () -> walletService.topUpWallet(
                        "nayeem@example.com", new BigDecimal("10.001")));
        assertEquals(HttpStatus.BAD_REQUEST,
                scaleException.getStatusCode());
        assertEquals("Top-up amount cannot have more than 2 decimal places",
                scaleException.getReason());

        verify(userRepository, never()).findByEmail(any());
        verify(walletRepository, never()).findByUserIdForUpdate(any());
        verify(walletRepository, never()).save(any(Wallet.class));
    }

    @Test
    void topUpWalletShouldRejectMissingWallet() {
        User user = User.builder()
                .id(10L)
                .email("nayeem@example.com")
                .build();

        when(userRepository.findByEmail("nayeem@example.com"))
                .thenReturn(Optional.of(user));
        when(walletRepository.findByUserIdForUpdate(10L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> walletService.topUpWallet(
                        "nayeem@example.com",
                        new BigDecimal("25.50")));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Wallet not found", exception.getReason());
        verify(walletRepository).findByUserIdForUpdate(10L);
        verify(walletRepository, never()).save(any(Wallet.class));
    }
}
