package com.securepay.service;

import com.securepay.entity.User;

public record RefreshTokenRotation(
        User user,
        String refreshToken
         ) {
}