package com.securepay.service;

import com.securepay.dto.TransactionHistoryResponse;
import com.securepay.dto.TransferRequest;
import com.securepay.dto.TransferResponse;
import com.securepay.entity.Transaction;
import com.securepay.entity.User;
import com.securepay.entity.Wallet;
import com.securepay.repository.TransactionRepository;
import com.securepay.repository.UserRepository;
import com.securepay.repository.WalletRepository;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
    void getTransactionHistoryShouldReturnPaginatedTransactions() {
        User user = User.builder().id(10L).email("user@example.com").build();
        Wallet wallet = Wallet.builder().id(25L).user(user).build();
        Wallet senderWallet = Wallet.builder().id(30L).build();
        Wallet receiverWallet = Wallet.builder().id(40L).build();
        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 31, 9, 0);
        Transaction first = Transaction.builder()
                .id(100L)
                .senderWallet(senderWallet)
                .receiverWallet(wallet)
                .amount(new BigDecimal("12.50"))
                .status("SUCCESS")
                .createdAt(createdAt)
                .build();
        Transaction second = Transaction.builder()
                .id(101L)
                .senderWallet(wallet)
                .receiverWallet(receiverWallet)
                .amount(new BigDecimal("4.25"))
                .status("SUCCESS")
                .createdAt(createdAt.minusMinutes(1))
                .build();
        PageRequest expectedPageable = PageRequest.of(
                1, 2, Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")));
        PageImpl<Transaction> transactionPage =
                new PageImpl<>(List.of(first, second), expectedPageable, 5);

        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(walletRepository.findByUserId(10L))
                .thenReturn(Optional.of(wallet));
        when(transactionRepository.findWalletTransactions(
                eq(25L), any(Pageable.class)))
                .thenReturn(transactionPage);

        TransactionHistoryResponse response =
                transactionService.getTransactionHistory(
                        "user@example.com", 1, 2);

        assertEquals(2, response.getContent().size());
        assertEquals(100L, response.getContent().get(0).getTransactionId());
        assertEquals(30L, response.getContent().get(0).getSenderWalletId());
        assertEquals(25L,
                response.getContent().get(0).getReceiverWalletId());
        assertEquals(new BigDecimal("12.50"),
                response.getContent().get(0).getAmount());
        assertEquals("SUCCESS", response.getContent().get(0).getStatus());
        assertEquals(createdAt, response.getContent().get(0).getCreatedAt());
        assertEquals(101L, response.getContent().get(1).getTransactionId());
        assertEquals(25L, response.getContent().get(1).getSenderWalletId());
        assertEquals(40L,
                response.getContent().get(1).getReceiverWalletId());
        assertEquals(1, response.getPage());
        assertEquals(2, response.getSize());
        assertEquals(5L, response.getTotalElements());
        assertEquals(3, response.getTotalPages());
        assertFalse(response.isLast());

        ArgumentCaptor<Pageable> pageableCaptor =
                ArgumentCaptor.forClass(Pageable.class);
        verify(transactionRepository).findWalletTransactions(
                eq(25L), pageableCaptor.capture());
        assertEquals(expectedPageable, pageableCaptor.getValue());
        verify(userRepository).findByEmail("user@example.com");
        verify(walletRepository).findByUserId(10L);
    }

    @Test
    void getTransactionHistoryShouldReturnEmptyPage() {
        User user = User.builder().id(10L).email("user@example.com").build();
        Wallet wallet = Wallet.builder().id(25L).user(user).build();
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(walletRepository.findByUserId(10L))
                .thenReturn(Optional.of(wallet));
        when(transactionRepository.findWalletTransactions(
                eq(25L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(
                        List.of(), PageRequest.of(2, 10), 0));

        TransactionHistoryResponse response =
                transactionService.getTransactionHistory(
                        "user@example.com", 2, 10);

        assertEquals(List.of(), response.getContent());
        assertEquals(2, response.getPage());
        assertEquals(10, response.getSize());
        assertEquals(0L, response.getTotalElements());
        assertEquals(0, response.getTotalPages());
        assertTrue(response.isLast());
        verify(transactionRepository).findWalletTransactions(
                eq(25L), any(Pageable.class));
    }

    @Test
    void getTransactionHistoryShouldRejectNegativePage() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.getTransactionHistory(
                        "user@example.com", -1, 10));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(userRepository, never()).findByEmail(any());
    }

    @Test
    void getTransactionHistoryShouldRejectInvalidSize() {
        ResponseStatusException zeroSizeException = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.getTransactionHistory(
                        "user@example.com", 0, 0));
        ResponseStatusException excessiveSizeException = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.getTransactionHistory(
                        "user@example.com", 0, 101));

        assertEquals(HttpStatus.BAD_REQUEST,
                zeroSizeException.getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                excessiveSizeException.getStatusCode());
        verify(userRepository, never()).findByEmail(any());
    }

    @Test
    void getTransactionHistoryShouldReturn404WhenUserNotFound() {
        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.getTransactionHistory(
                        "missing@example.com", 0, 10));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(walletRepository, never()).findByUserId(any());
        verify(transactionRepository, never())
                .findWalletTransactions(any(), any(Pageable.class));
    }

    @Test
    void getTransactionHistoryShouldReturn404WhenWalletNotFound() {
        User user = User.builder().id(10L).email("user@example.com").build();
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(walletRepository.findByUserId(10L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.getTransactionHistory(
                        "user@example.com", 0, 10));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(transactionRepository, never())
                .findWalletTransactions(any(), any(Pageable.class));
    }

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
