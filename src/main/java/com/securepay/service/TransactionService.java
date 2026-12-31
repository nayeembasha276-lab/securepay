package com.securepay.service;

import com.securepay.dto.TransactionHistoryItemResponse;
import com.securepay.dto.TransactionHistoryResponse;
import com.securepay.dto.TransferRequest;
import com.securepay.dto.TransferResponse;
import com.securepay.entity.Transaction;
import com.securepay.entity.Wallet;
import com.securepay.repository.TransactionRepository;
import com.securepay.repository.UserRepository;
import com.securepay.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final WalletRepository walletRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public TransactionHistoryResponse getTransactionHistory(
            String userEmail,
            int page,
            int size) {

        if (page < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Page must be zero or greater");
        }

        if (size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page size must be between 1 and 100");
        }

        var user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        Wallet wallet = walletRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Wallet not found"));

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")));

        Page<Transaction> transactions =
                transactionRepository.findWalletTransactions(
                        wallet.getId(), pageable);

        return TransactionHistoryResponse.builder()
                .content(transactions.getContent().stream()
                        .map(transaction -> TransactionHistoryItemResponse
                                .builder()
                                .transactionId(transaction.getId())
                                .senderWalletId(
                                        transaction.getSenderWallet().getId())
                                .receiverWalletId(
                                        transaction.getReceiverWallet().getId())
                                .amount(transaction.getAmount())
                                .status(transaction.getStatus())
                                .createdAt(transaction.getCreatedAt())
                                .build())
                        .toList())
                .page(transactions.getNumber())
                .size(transactions.getSize())
                .totalElements(transactions.getTotalElements())
                .totalPages(transactions.getTotalPages())
                .last(transactions.isLast())
                .build();
    }

    @Transactional
    public TransferResponse transferMoney(
            String senderEmail,
            TransferRequest request) {

        // Validate request
        if (request == null || request.getReceiverWalletId() == null
                || request.getReceiverWalletId() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid receiver wallet ID");
        }

        BigDecimal amount = request.getAmount();

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid transfer amount");
        }

        if (amount.stripTrailingZeros().scale() > 2) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transfer amount cannot have more than 2 decimal places");
        }

        // Find sender
        var senderUser = userRepository.findByEmail(senderEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sender not found"));

        Wallet senderWallet = walletRepository.findByUserId(senderUser.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sender wallet not found"));

        Long senderId = senderWallet.getId();
        Long receiverId = request.getReceiverWalletId();

        // Prevent self-transfer
        if (senderId.equals(receiverId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot transfer money to your own wallet");
        }

        // Lock wallets in ascending ID order
        Wallet firstWallet;
        Wallet secondWallet;

        if (senderId < receiverId) {

            firstWallet = walletRepository.findByIdForUpdate(senderId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Sender wallet not found"));

            secondWallet = walletRepository.findByIdForUpdate(receiverId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Receiver wallet not found"));

        } else {

            firstWallet = walletRepository.findByIdForUpdate(receiverId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Receiver wallet not found"));

            secondWallet = walletRepository.findByIdForUpdate(senderId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Sender wallet not found"));
        }

        senderWallet = senderId.equals(firstWallet.getId())
                ? firstWallet : secondWallet;

        Wallet receiverWallet = receiverId.equals(firstWallet.getId())
                ? firstWallet : secondWallet;

        // Check balance
        if (senderWallet.getBalance().compareTo(amount) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Insufficient wallet balance");
        }

        // Debit sender
        senderWallet.setBalance(
                senderWallet.getBalance().subtract(amount));

        // Credit receiver
        receiverWallet.setBalance(
                receiverWallet.getBalance().add(amount));

        walletRepository.save(senderWallet);
        walletRepository.save(receiverWallet);

        // Save transaction record
        Transaction transaction = Transaction.builder()
                .senderWallet(senderWallet)
                .receiverWallet(receiverWallet)
                .amount(amount)
                .status("SUCCESS")
                .build();

        Transaction savedTransaction =
                transactionRepository.save(transaction);

        return TransferResponse.builder()
                .transactionId(savedTransaction.getId())
                .senderWalletId(senderId)
                .receiverWalletId(receiverId)
                .amount(amount)
                .status(savedTransaction.getStatus())
                .createdAt(savedTransaction.getCreatedAt())
                .message("Money transferred successfully")
                .build();
    }
}