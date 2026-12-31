package com.securepay.security;

import tools.jackson.databind.ObjectMapper;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Writer;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private CustomUserDetailsService userDetailsService;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private FilterChain filterChain;

    @InjectMocks
    private JwtAuthenticationFilter filter;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void missingAuthorizationHeaderShouldContinueUnauthenticated() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(objectMapper, never()).writeValue(any(Writer.class), any());
    }

    @Test
    void malformedAuthorizationHeaderShouldRejectRequest() throws Exception {
        MockHttpServletRequest request = requestWithHeader("Basic abc");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        assertEquals(401, response.getStatus());
        assertTrue(MediaType.APPLICATION_JSON.isCompatibleWith(
                MediaType.parseMediaType(response.getContentType())));
        verify(filterChain, never()).doFilter(any(), any());
        verifyUnauthorizedJson();
    }

    @Test
    void blankBearerTokenShouldRejectRequest() throws Exception {
        MockHttpServletRequest request = requestWithHeader("Bearer   ");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        assertEquals(401, response.getStatus());
        verifyUnauthorizedJson();
    }

    @Test
    void validTokenShouldEstablishAuthentication() throws Exception {
        MockHttpServletRequest request = requestWithHeader("Bearer token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        UserDetails details = User.withUsername("user@example.com")
                .password("encoded")
                .authorities("ROLE_USER")
                .build();
        when(jwtService.extractEmail("token")).thenReturn("user@example.com");
        when(userDetailsService.loadUserByUsername("user@example.com"))
                .thenReturn(details);
        when(jwtService.isTokenValid("token", "user@example.com"))
                .thenReturn(true);

        filter.doFilter(request, response, filterChain);

        assertEquals(details, SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void invalidTokenShouldRejectRequestAndClearContext() throws Exception {
        MockHttpServletRequest request = requestWithHeader("Bearer token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(jwtService.extractEmail("token")).thenReturn("user@example.com");
        when(userDetailsService.loadUserByUsername("user@example.com"))
                .thenReturn(User.withUsername("user@example.com")
                        .password("encoded").authorities("ROLE_USER").build());
        when(jwtService.isTokenValid("token", "user@example.com"))
                .thenReturn(false);

        filter.doFilter(request, response, filterChain);

        assertEquals(401, response.getStatus());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain, never()).doFilter(any(), any());
        verifyUnauthorizedJson();
    }

    @Test
    void tokenWithoutEmailShouldRejectRequest() throws Exception {
        MockHttpServletRequest request = requestWithHeader("Bearer token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(jwtService.extractEmail("token")).thenReturn(null);

        filter.doFilter(request, response, filterChain);

        assertEquals(401, response.getStatus());
        verify(userDetailsService, never()).loadUserByUsername(any());
        verifyUnauthorizedJson();
    }

    @Test
    void jwtParsingFailureShouldRejectRequest() throws Exception {
        MockHttpServletRequest request = requestWithHeader("Bearer token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(jwtService.extractEmail("token"))
                .thenThrow(new JwtException("invalid token"));

        filter.doFilter(request, response, filterChain);

        assertEquals(401, response.getStatus());
        verify(filterChain, never()).doFilter(any(), any());
        verifyUnauthorizedJson();
    }

    @Test
    void missingUserShouldRejectRequest() throws Exception {
        MockHttpServletRequest request = requestWithHeader("Bearer token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(jwtService.extractEmail("token")).thenReturn("missing@example.com");
        when(userDetailsService.loadUserByUsername("missing@example.com"))
                .thenThrow(new org.springframework.security.core.userdetails
                        .UsernameNotFoundException("missing"));

        filter.doFilter(request, response, filterChain);

        assertEquals(401, response.getStatus());
        verify(filterChain, never()).doFilter(any(), any());
        verifyUnauthorizedJson();
    }

    @Test
    void existingAuthenticationShouldNotReloadUserOrRevalidateToken()
            throws Exception {
        MockHttpServletRequest request = requestWithHeader("Bearer token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        UsernamePasswordAuthenticationToken existing =
                UsernamePasswordAuthenticationToken.authenticated(
                        "already-authenticated", null, java.util.List.of());
        SecurityContextHolder.getContext().setAuthentication(existing);
        when(jwtService.extractEmail("token")).thenReturn("user@example.com");

        filter.doFilter(request, response, filterChain);

        assertEquals(existing, SecurityContextHolder.getContext()
                .getAuthentication());
        verify(userDetailsService, never()).loadUserByUsername(any());
        verify(jwtService, never()).isTokenValid(any(), any());
        verify(filterChain).doFilter(request, response);
    }

    private MockHttpServletRequest requestWithHeader(String value) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", value);
        return request;
    }

    private void verifyUnauthorizedJson() throws Exception {
        verify(objectMapper).writeValue(any(Writer.class),
                argThat(value -> value instanceof Map<?, ?> map
                        && Integer.valueOf(401).equals(map.get("status"))
                        && "Unauthorized".equals(map.get("error"))));
    }
}
