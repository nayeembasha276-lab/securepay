package com.securepay.service;

import com.securepay.dto.LoginRequest;
import com.securepay.dto.LoginResponse;
import com.securepay.dto.RefreshTokenResponse;
import com.securepay.dto.RegisterRequest;
import com.securepay.dto.RegisterResponse;
import com.securepay.entity.User;
import com.securepay.repository.UserRepository;
import com.securepay.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService,
                "accessTokenExpiration", 900000L);
    }

    @Test
    void registerShouldReturnRegisteredUser() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Nayeem Basha");
        request.setEmail("nayeem@example.com");
        request.setPassword("secure123");

        User savedUser = User.builder()
                .id(10L)
                .fullName("Nayeem Basha")
                .email("nayeem@example.com")
                .password("encoded-password")
                .build();

        when(userRepository.existsByEmail("nayeem@example.com"))
                .thenReturn(false);
        when(passwordEncoder.encode("secure123"))
                .thenReturn("encoded-password");
        when(userRepository.save(any(User.class)))
                .thenReturn(savedUser);

        RegisterResponse response = authService.register(request);

        assertEquals(10L, response.getId());
        assertEquals("Nayeem Basha", response.getFullName());
        assertEquals("nayeem@example.com", response.getEmail());
        assertEquals("User registered successfully", response.getMessage());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void registerShouldRejectDuplicateEmail() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Nayeem Basha");
        request.setEmail("nayeem@example.com");
        request.setPassword("secure123");

        when(userRepository.existsByEmail("nayeem@example.com"))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.register(request));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals("Email already registered", exception.getReason());
        verify(passwordEncoder, never()).encode(any());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void loginShouldReturnTokensForValidCredentials() {
        LoginRequest request = new LoginRequest();
        request.setEmail("nayeem@example.com");
        request.setPassword("secure123");

        User user = User.builder()
                .id(10L)
                .fullName("Nayeem Basha")
                .email("nayeem@example.com")
                .password("encoded-password")
                .build();

        when(userRepository.findByEmail("nayeem@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secure123", "encoded-password"))
                .thenReturn(true);
        when(jwtService.generateAccessToken("nayeem@example.com"))
                .thenReturn("access-token");
        when(refreshTokenService.createRefreshToken(user))
                .thenReturn("refresh-token");

        LoginResponse response = authService.login(request);

        assertEquals("access-token", response.getAccessToken());
        assertEquals("refresh-token", response.getRefreshToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(900000L, response.getExpiresIn());
        verify(jwtService).generateAccessToken("nayeem@example.com");
        verify(refreshTokenService).createRefreshToken(user);
    }

    @Test
    void loginShouldRejectIncorrectPassword() {
        LoginRequest request = new LoginRequest();
        request.setEmail("nayeem@example.com");
        request.setPassword("wrong-password");

        User user = User.builder()
                .id(10L)
                .email("nayeem@example.com")
                .password("encoded-password")
                .build();

        when(userRepository.findByEmail("nayeem@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "encoded-password"))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(request));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        assertEquals("Invalid email or password", exception.getReason());
        verify(jwtService, never()).generateAccessToken(any());
        verify(refreshTokenService, never()).createRefreshToken(any());
    }

    @Test
    void refreshAccessTokenShouldRotateRefreshTokenSuccessfully() {
        User user = User.builder()
                .id(10L)
                .email("nayeem@example.com")
                .build();
        RefreshTokenRotation rotation =
                new RefreshTokenRotation(user, "new-refresh-token");

        when(refreshTokenService.rotateRefreshToken("old-refresh-token"))
                .thenReturn(rotation);
        when(jwtService.generateAccessToken("nayeem@example.com"))
                .thenReturn("new-access-token");

        RefreshTokenResponse response =
                authService.refreshAccessToken("old-refresh-token");

        assertEquals("new-access-token", response.getAccessToken());
        assertEquals("new-refresh-token", response.getRefreshToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(900000L, response.getExpiresIn());
        verify(refreshTokenService).rotateRefreshToken("old-refresh-token");
        verify(jwtService).generateAccessToken("nayeem@example.com");
    }

    @Test
    void refreshAccessTokenShouldRejectInvalidRefreshToken() {
        when(refreshTokenService.rotateRefreshToken("invalid-token"))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid refresh token"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.refreshAccessToken("invalid-token"));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        assertEquals("Invalid refresh token", exception.getReason());
        verify(jwtService, never()).generateAccessToken(any());
    }

    @Test
    void refreshAccessTokenShouldRejectRevokedRefreshToken() {
        when(refreshTokenService.rotateRefreshToken("revoked-token"))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Refresh token expired or revoked"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.refreshAccessToken("revoked-token"));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        assertEquals("Refresh token expired or revoked",
                exception.getReason());
        verify(jwtService, never()).generateAccessToken(any());
    }
}
