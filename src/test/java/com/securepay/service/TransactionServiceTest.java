package com.securepay.service;

import com.securepay.dto.TransferRequest;
import com.securepay.dto.TransferResponse;
import com.securepay.entity.Transaction;
import com.securepay.entity.User;
import com.securepay.entity.Wallet;
import com.securepay.repository.TransactionRepository;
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
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TransactionService transactionService;

    @Test
    void transferMoneyShouldCompleteSuccessfulPeerToPeerTransfer() {
        User senderUser = User.builder()
                .id(10L)
                .email("sender@example.com")
                .build();
        Wallet senderWallet = Wallet.builder()
                .id(1L)
                .user(senderUser)
                .balance(new BigDecimal("500.00"))
                .build();
        Wallet receiverWallet = Wallet.builder()
                .id(2L)
                .balance(new BigDecimal("100.00"))
                .build();
        TransferRequest request =
                new TransferRequest(2L, new BigDecimal("125.50"));
        LocalDateTime createdAt = LocalDateTime.now();
        Transaction savedTransaction = Transaction.builder()
                .id(30L)
                .senderWallet(senderWallet)
                .receiverWallet(receiverWallet)
                .amount(new BigDecimal("125.50"))
                .status("SUCCESS")
                .createdAt(createdAt)
                .build();

        when(userRepository.findByEmail("sender@example.com"))
                .thenReturn(Optional.of(senderUser));
        when(walletRepository.findByUserId(10L))
                .thenReturn(Optional.of(senderWallet));
        when(walletRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(senderWallet));
        when(walletRepository.findByIdForUpdate(2L))
                .thenReturn(Optional.of(receiverWallet));
        when(walletRepository.save(senderWallet))
                .thenReturn(senderWallet);
        when(walletRepository.save(receiverWallet))
                .thenReturn(receiverWallet);
        when(transactionRepository.save(any(Transaction.class)))
                .thenReturn(savedTransaction);

        TransferResponse response = transactionService.transferMoney(
                "sender@example.com", request);

        assertEquals(30L, response.getTransactionId());
        assertEquals(1L, response.getSenderWalletId());
        assertEquals(2L, response.getReceiverWalletId());
        assertEquals(new BigDecimal("125.50"), response.getAmount());
        assertEquals("SUCCESS", response.getStatus());
        assertEquals(createdAt, response.getCreatedAt());
        assertEquals("Money transferred successfully",
                response.getMessage());
        assertEquals(new BigDecimal("374.50"), senderWallet.getBalance());
        assertEquals(new BigDecimal("225.50"), receiverWallet.getBalance());

        verify(userRepository).findByEmail("sender@example.com");
        verify(walletRepository).findByUserId(10L);
        verify(walletRepository).findByIdForUpdate(1L);
        verify(walletRepository).findByIdForUpdate(2L);
        verify(walletRepository).save(senderWallet);
        verify(walletRepository).save(receiverWallet);
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    void transferMoneyShouldRejectInsufficientSenderBalance() {
        User senderUser = User.builder()
                .id(10L)
                .email("sender@example.com")
                .build();
        Wallet senderWallet = Wallet.builder()
                .id(1L)
                .user(senderUser)
                .balance(new BigDecimal("50.00"))
                .build();
        Wallet receiverWallet = Wallet.builder()
                .id(2L)
                .balance(new BigDecimal("100.00"))
                .build();
        TransferRequest request =
                new TransferRequest(2L, new BigDecimal("75.00"));

        when(userRepository.findByEmail("sender@example.com"))
                .thenReturn(Optional.of(senderUser));
        when(walletRepository.findByUserId(10L))
                .thenReturn(Optional.of(senderWallet));
        when(walletRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(senderWallet));
        when(walletRepository.findByIdForUpdate(2L))
                .thenReturn(Optional.of(receiverWallet));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.transferMoney(
                        "sender@example.com", request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Insufficient wallet balance", exception.getReason());
        assertEquals(new BigDecimal("50.00"), senderWallet.getBalance());
        assertEquals(new BigDecimal("100.00"), receiverWallet.getBalance());
        verify(walletRepository, never()).save(any(Wallet.class));
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void transferMoneyShouldRejectWhenSenderWalletNotFound() {
        User senderUser = User.builder()
                .id(10L)
                .email("sender@example.com")
                .build();
        TransferRequest request =
                new TransferRequest(2L, new BigDecimal("75.00"));

        when(userRepository.findByEmail("sender@example.com"))
                .thenReturn(Optional.of(senderUser));
        when(walletRepository.findByUserId(10L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.transferMoney(
                        "sender@example.com", request));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Sender wallet not found", exception.getReason());
        verify(walletRepository, never()).findByIdForUpdate(any());
        verify(walletRepository, never()).save(any(Wallet.class));
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void transferMoneyShouldRejectWhenReceiverWalletNotFound() {
        User senderUser = User.builder()
                .id(10L)
                .email("sender@example.com")
                .build();
        Wallet senderWallet = Wallet.builder()
                .id(1L)
                .user(senderUser)
                .balance(new BigDecimal("500.00"))
                .build();
        TransferRequest request =
                new TransferRequest(2L, new BigDecimal("75.00"));

        when(userRepository.findByEmail("sender@example.com"))
                .thenReturn(Optional.of(senderUser));
        when(walletRepository.findByUserId(10L))
                .thenReturn(Optional.of(senderWallet));
        when(walletRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(senderWallet));
        when(walletRepository.findByIdForUpdate(2L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.transferMoney(
                        "sender@example.com", request));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Receiver wallet not found", exception.getReason());
        verify(walletRepository).findByIdForUpdate(1L);
        verify(walletRepository).findByIdForUpdate(2L);
        verify(walletRepository, never()).save(any(Wallet.class));
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void transferMoneyShouldPreventTransferToSameWallet() {
        User senderUser = User.builder()
                .id(10L)
                .email("sender@example.com")
                .build();
        Wallet senderWallet = Wallet.builder()
                .id(1L)
                .user(senderUser)
                .balance(new BigDecimal("500.00"))
                .build();
        TransferRequest request =
                new TransferRequest(1L, new BigDecimal("75.00"));

        when(userRepository.findByEmail("sender@example.com"))
                .thenReturn(Optional.of(senderUser));
        when(walletRepository.findByUserId(10L))
                .thenReturn(Optional.of(senderWallet));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.transferMoney(
                        "sender@example.com", request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Cannot transfer money to your own wallet",
                exception.getReason());
        verify(walletRepository, never()).findByIdForUpdate(any());
        verify(walletRepository, never()).save(any(Wallet.class));
        verify(transactionRepository, never()).save(any(Transaction.class));
    }

    @Test
    void transferMoneyShouldPersistTransactionRecord() {
        User senderUser = User.builder()
                .id(10L)
                .email("sender@example.com")
                .build();
        Wallet senderWallet = Wallet.builder()
                .id(1L)
                .user(senderUser)
                .balance(new BigDecimal("300.00"))
                .build();
        Wallet receiverWallet = Wallet.builder()
                .id(2L)
                .balance(new BigDecimal("50.00"))
                .build();
        TransferRequest request =
                new TransferRequest(2L, new BigDecimal("25.25"));

        when(userRepository.findByEmail("sender@example.com"))
                .thenReturn(Optional.of(senderUser));
        when(walletRepository.findByUserId(10L))
                .thenReturn(Optional.of(senderWallet));
        when(walletRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(senderWallet));
        when(walletRepository.findByIdForUpdate(2L))
                .thenReturn(Optional.of(receiverWallet));
        when(walletRepository.save(senderWallet))
                .thenReturn(senderWallet);
        when(walletRepository.save(receiverWallet))
                .thenReturn(receiverWallet);
        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(invocation -> {
                    Transaction transaction = invocation.getArgument(0);
                    assertEquals(senderWallet,
                            transaction.getSenderWallet());
                    assertEquals(receiverWallet,
                            transaction.getReceiverWallet());
                    assertEquals(new BigDecimal("25.25"),
                            transaction.getAmount());
                    assertEquals("SUCCESS", transaction.getStatus());
                    transaction.setId(40L);
                    return transaction;
                });

        TransferResponse response = transactionService.transferMoney(
                "sender@example.com", request);

        assertEquals(40L, response.getTransactionId());
        assertEquals("SUCCESS", response.getStatus());
        verify(walletRepository).save(senderWallet);
        verify(walletRepository).save(receiverWallet);
        verify(transactionRepository).save(any(Transaction.class));
    }
}
