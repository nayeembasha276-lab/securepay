package com.securepay.service;

import com.securepay.entity.RefreshToken;
import com.securepay.entity.User;
import com.securepay.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @InjectMocks
    private RefreshTokenService refreshTokenService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                refreshTokenService, "refreshTokenExpiration", 60_000L);
    }

    @Test
    void createRefreshTokenShouldPersistOnlyHashedToken() {
        User user = User.builder().id(1L).email("user@example.com").build();
        ArgumentCaptor<RefreshToken> tokenCaptor =
                ArgumentCaptor.forClass(RefreshToken.class);

        String rawToken = refreshTokenService.createRefreshToken(user);

        verify(refreshTokenRepository).save(tokenCaptor.capture());
        RefreshToken persisted = tokenCaptor.getValue();
        assertNotNull(rawToken);
        assertNotEquals(rawToken, persisted.getTokenHash());
        assertEquals(refreshTokenService.hashToken(rawToken),
                persisted.getTokenHash());
        assertEquals(user, persisted.getUser());
        assertFalse(persisted.isRevoked());
        assertTrue(persisted.getExpiresAt().isAfter(Instant.now()));
    }

    @Test
    void rotateRefreshTokenShouldRevokeOldTokenAndIssueReplacement() {
        String rawToken = "existing-refresh-token";
        User user = User.builder().id(1L).email("user@example.com").build();
        RefreshToken existing = RefreshToken.builder()
                .user(user)
                .tokenHash(refreshTokenService.hashToken(rawToken))
                .expiresAt(Instant.now().plusSeconds(60))
                .revoked(false)
                .build();
        when(refreshTokenRepository.findByTokenHash(existing.getTokenHash()))
                .thenReturn(Optional.of(existing));

        RefreshTokenRotation rotation =
                refreshTokenService.rotateRefreshToken(rawToken);

        ArgumentCaptor<RefreshToken> tokenCaptor =
                ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository, times(2)).save(tokenCaptor.capture());
        assertTrue(existing.isRevoked());
        assertEquals(user, rotation.user());
        assertNotEquals(rawToken, rotation.refreshToken());
        assertEquals(existing, tokenCaptor.getAllValues().get(0));
        RefreshToken replacement = tokenCaptor.getAllValues().get(1);
        assertFalse(replacement.isRevoked());
        assertEquals(refreshTokenService.hashToken(rotation.refreshToken()),
                replacement.getTokenHash());
    }

    @Test
    void rotateRefreshTokenShouldRejectUnknownToken() {
        when(refreshTokenRepository.findByTokenHash(
                refreshTokenService.hashToken("unknown")))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> refreshTokenService.rotateRefreshToken("unknown"));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        assertEquals("Invalid refresh token", exception.getReason());
        verify(refreshTokenRepository, times(0)).save(any());
    }

    @Test
    void rotateRefreshTokenShouldRejectRevokedToken() {
        assertRotationRejectedFor(RefreshToken.builder()
                .tokenHash(refreshTokenService.hashToken("revoked"))
                .expiresAt(Instant.now().plusSeconds(60))
                .revoked(true)
                .build(), "revoked");
    }

    @Test
    void rotateRefreshTokenShouldRejectExpiredToken() {
        assertRotationRejectedFor(RefreshToken.builder()
                .tokenHash(refreshTokenService.hashToken("expired"))
                .expiresAt(Instant.now().minusSeconds(1))
                .revoked(false)
                .build(), "expired");
    }

    @Test
    void hashTokenShouldBeDeterministicAndOneWaySized() {
        String firstHash = refreshTokenService.hashToken("sample-token");

        assertEquals(firstHash,
                refreshTokenService.hashToken("sample-token"));
        assertEquals(64, firstHash.length());
        assertNotEquals("sample-token", firstHash);
    }

    private void assertRotationRejectedFor(
            RefreshToken storedToken, String rawToken) {
        when(refreshTokenRepository.findByTokenHash(storedToken.getTokenHash()))
                .thenReturn(Optional.of(storedToken));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> refreshTokenService.rotateRefreshToken(rawToken));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        assertEquals("Refresh token expired or revoked", exception.getReason());
        verify(refreshTokenRepository, times(0)).save(any());
    }
}
