package com.securepay.entity;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityLifecycleTest {

    @Test
    void userPrePersistShouldSetCreationTime() {
        User user = new User();

        user.onCreate();

        assertNotNull(user.getCreatedAt());
        assertTrue(!user.getCreatedAt().isAfter(LocalDateTime.now()));
    }

    @Test
    void walletPrePersistShouldInitializeNullBalanceAndCreationTime() {
        Wallet wallet = new Wallet();

        wallet.onCreate();

        assertEquals(BigDecimal.ZERO, wallet.getBalance());
        assertNotNull(wallet.getCreatedAt());
    }

    @Test
    void walletPrePersistShouldPreserveProvidedBalance() {
        Wallet wallet = Wallet.builder()
                .balance(new BigDecimal("24.50"))
                .build();

        wallet.onCreate();

        assertEquals(new BigDecimal("24.50"), wallet.getBalance());
        assertNotNull(wallet.getCreatedAt());
    }

    @Test
    void transactionPrePersistShouldSetCreationTime() {
        Transaction transaction = new Transaction();

        transaction.onCreate();

        assertNotNull(transaction.getCreatedAt());
    }

    @Test
    void refreshTokenPrePersistShouldSetCreationTime() {
        RefreshToken token = new RefreshToken();

        token.onCreate();

        assertNotNull(token.getCreatedAt());
        assertTrue(!token.getCreatedAt().isAfter(Instant.now()));
    }
}
