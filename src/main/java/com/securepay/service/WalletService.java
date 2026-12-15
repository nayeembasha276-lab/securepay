package com.securepay.service;

import com.securepay.dto.WalletResponse;
import com.securepay.entity.User;
import com.securepay.entity.Wallet;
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
public class WalletService {

    private final WalletRepository walletRepository;
    private final UserRepository userRepository;

    @Transactional
    public WalletResponse createWallet(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"
                ));

        if (walletRepository.findByUserId(user.getId()).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Wallet already exists"
            );
        }

        Wallet wallet = Wallet.builder()
                .user(user)
                .balance(BigDecimal.ZERO)
                .build();

        Wallet savedWallet = walletRepository.save(wallet);

        return WalletResponse.builder()
                .walletId(savedWallet.getId())
                .balance(savedWallet.getBalance())
                .createdAt(savedWallet.getCreatedAt())
                .message("Wallet created successfully")
                .build();
    }

    @Transactional(readOnly = true)
    public WalletResponse getWalletBalance(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"
                ));

        Wallet wallet = walletRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Wallet not found"
                ));

        return WalletResponse.builder()
                .walletId(wallet.getId())
                .balance(wallet.getBalance())
                .createdAt(wallet.getCreatedAt())
                .message("Wallet balance retrieved successfully")
                .build();
    }

    @Transactional
    public WalletResponse topUpWallet(String email, BigDecimal amount) {

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Top-up amount must be greater than zero"
            );
        }

        if (amount.stripTrailingZeros().scale() > 2) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Top-up amount cannot have more than 2 decimal places"
            );
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"
                ));

        Wallet wallet = walletRepository.findByUserIdForUpdate(user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Wallet not found"
                ));

        wallet.setBalance(wallet.getBalance().add(amount));

        Wallet updatedWallet = walletRepository.save(wallet);

        return WalletResponse.builder()
                .walletId(updatedWallet.getId())
                .balance(updatedWallet.getBalance())
                .createdAt(updatedWallet.getCreatedAt())
                .message("Wallet topped up successfully")
                .build();
    }
}