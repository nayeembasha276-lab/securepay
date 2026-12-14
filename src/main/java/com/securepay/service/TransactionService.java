package com.securepay.service;

import com.securepay.dto.TransferRequest;
import com.securepay.dto.TransferResponse;
import com.securepay.entity.Transaction;
import com.securepay.entity.Wallet;
import com.securepay.repository.TransactionRepository;
import com.securepay.repository.UserRepository;
import com.securepay.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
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

    @Transactional
    public TransferResponse transferMoney(String senderEmail, TransferRequest request) {

        var senderUser = userRepository.findByEmail(senderEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sender not found"));

        Wallet senderWallet = walletRepository.findByUserId(senderUser.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sender wallet not found"));

        Long senderId = senderWallet.getId();
        Long receiverId = request.getReceiverWalletId();

        if (senderId.equals(receiverId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot transfer money to your own wallet");
        }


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

        BigDecimal amount = request.getAmount();

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid transfer amount");
        }

        if (senderWallet.getBalance().compareTo(amount) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Insufficient wallet balance");
        }


        senderWallet.setBalance(senderWallet.getBalance().subtract(amount));


        receiverWallet.setBalance(receiverWallet.getBalance().add(amount));

        walletRepository.save(senderWallet);
        walletRepository.save(receiverWallet);


        Transaction transaction = Transaction.builder()
                .senderWallet(senderWallet)
                .receiverWallet(receiverWallet)
                .amount(amount)
                .status("SUCCESS")
                .build();

        Transaction savedTransaction = transactionRepository.save(transaction);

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