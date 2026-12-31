package com.securepay.controller;

import com.securepay.dto.LoginRequest;
import com.securepay.dto.LoginResponse;
import com.securepay.dto.RefreshTokenResponse;
import com.securepay.dto.RegisterRequest;
import com.securepay.dto.RegisterResponse;
import com.securepay.config.SecurityConfig;
import com.securepay.security.CustomUserDetailsService;
import com.securepay.security.JwtService;
import com.securepay.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuthController.class,
        excludeAutoConfiguration = {})
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void registerShouldReturnCreated() throws Exception {
        RegisterResponse response = RegisterResponse.builder()
                .id(10L)
                .fullName("Nayeem Basha")
                .email("nayeem@example.com")
                .message("User registered successfully")
                .build();

        when(authService.register(any(RegisterRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content("""
                                {
                                  "fullName": "Nayeem Basha",
                                  "email": "nayeem@example.com",
                                  "password": "secure123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.fullName").value("Nayeem Basha"))
                .andExpect(jsonPath("$.email").value("nayeem@example.com"))
                .andExpect(jsonPath("$.message")
                        .value("User registered successfully"));

        verify(authService).register(any(RegisterRequest.class));
    }

    @Test
    void registerShouldReturnConflictForDuplicateEmail() throws Exception {
        when(authService.register(any(RegisterRequest.class)))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Email already registered"));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content("""
                                {
                                  "fullName": "Nayeem Basha",
                                  "email": "nayeem@example.com",
                                  "password": "secure123"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value("Email already registered"));

        verify(authService).register(any(RegisterRequest.class));
    }

    @Test
    void loginShouldReturnOk() throws Exception {
        LoginResponse response = LoginResponse.builder()
                .accessToken("access-token")
                .refreshToken("refresh-token")
                .tokenType("Bearer")
                .expiresIn(900000L)
                .build();

        when(authService.login(any(LoginRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content("""
                                {
                                  "email": "nayeem@example.com",
                                  "password": "secure123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-token"))
                .andExpect(jsonPath("$.refreshToken").value("refresh-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900000));

        verify(authService).login(any(LoginRequest.class));
    }

    @Test
    void loginShouldReturnUnauthorizedForInvalidCredentials()
            throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid email or password"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType("application/json")
                        .content("""
                                {
                                  "email": "nayeem@example.com",
                                  "password": "wrong-password"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message")
                        .value("Invalid email or password"));

        verify(authService).login(any(LoginRequest.class));
    }

    @Test
    void refreshShouldReturnOk() throws Exception {
        RefreshTokenResponse response = RefreshTokenResponse.builder()
                .accessToken("new-access-token")
                .refreshToken("new-refresh-token")
                .tokenType("Bearer")
                .expiresIn(900000L)
                .build();

        when(authService.refreshAccessToken("old-refresh-token"))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType("application/json")
                        .content("""
                                {
                                  "refreshToken": "old-refresh-token"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken")
                        .value("new-access-token"))
                .andExpect(jsonPath("$.refreshToken")
                        .value("new-refresh-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900000));

        verify(authService).refreshAccessToken("old-refresh-token");
    }

    @Test
    void refreshShouldReturnUnauthorizedForInvalidToken()
            throws Exception {
        when(authService.refreshAccessToken("invalid-token"))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid refresh token"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType("application/json")
                        .content("""
                                {
                                  "refreshToken": "invalid-token"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message")
                        .value("Invalid refresh token"));

        verify(authService).refreshAccessToken("invalid-token");
    }

    @Test
    void refreshShouldReturnUnauthorizedForExpiredOrRevokedToken()
            throws Exception {
        when(authService.refreshAccessToken("expired-token"))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Refresh token expired or revoked"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType("application/json")
                        .content("""
                                {
                                  "refreshToken": "expired-token"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message")
                        .value("Refresh token expired or revoked"));

        verify(authService).refreshAccessToken("expired-token");
    }

    @Test
    void registerShouldReturnBadRequestForValidationErrors()
            throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType("application/json")
                        .content("""
                                {
                                  "fullName": "",
                                  "email": "not-an-email",
                                  "password": "short"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.messages.fullName")
                        .value("Full name is required"))
                .andExpect(jsonPath("$.messages.email")
                        .value("Enter a valid email address"))
                .andExpect(jsonPath("$.messages.password")
                        .value("Password must contain at least 8 characters"));
    }

    @Test
    void refreshShouldReturnBadRequestForBlankRefreshToken()
            throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType("application/json")
                        .content("""
                                {
                                  "refreshToken": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.messages.refreshToken")
                        .value("Refresh token is required"));
    }
}
