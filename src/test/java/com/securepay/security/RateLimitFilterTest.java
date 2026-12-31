package com.securepay.security;

import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;

import java.io.Writer;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RateLimitFilterTest {

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private FilterChain filterChain;

    @InjectMocks
    private RateLimitFilter filter;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void requestWithinLimitShouldPassAndSetRateLimitHeaders() throws Exception {
        MockHttpServletRequest request = requestFrom("192.0.2.1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        assertEquals("100", response.getHeader("X-RateLimit-Limit"));
        assertEquals("99", response.getHeader("X-RateLimit-Remaining"));
        assertEquals(200, response.getStatus());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void requestBeyondLimitShouldBeRejectedWithoutCallingChain()
            throws Exception {
        for (int i = 0; i < 100; i++) {
            filter.doFilter(requestFrom("192.0.2.2"),
                    new MockHttpServletResponse(), filterChain);
        }
        MockHttpServletResponse limitedResponse =
                new MockHttpServletResponse();

        filter.doFilter(requestFrom("192.0.2.2"), limitedResponse, filterChain);

        assertEquals(429, limitedResponse.getStatus());
        assertEquals("0",
                limitedResponse.getHeader("X-RateLimit-Remaining"));
        verify(filterChain, times(100)).doFilter(any(), any());
        verify(objectMapper).writeValue(any(Writer.class),
                argThat(value -> value instanceof Map<?, ?> map
                        && Integer.valueOf(429).equals(map.get("status"))
                        && "Too Many Requests".equals(map.get("error"))));
    }

    @Test
    void authenticatedUsersShouldHaveIndependentRateLimitKeys()
            throws Exception {
        MockHttpServletResponse anonymousResponse =
                new MockHttpServletResponse();
        filter.doFilter(requestFrom("192.0.2.3"), anonymousResponse, filterChain);

        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        User.withUsername("user@example.com").password("x")
                                .authorities("ROLE_USER").build(),
                        null,
                        List.of()));

        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(requestFrom("192.0.2.3"), response, filterChain);

        assertEquals("99",
                anonymousResponse.getHeader("X-RateLimit-Remaining"));
        assertEquals("99",
                response.getHeader("X-RateLimit-Remaining"));
        verify(filterChain, times(2)).doFilter(any(), any());
    }

    @Test
    void optionsRequestShouldBypassRateLimiting() throws Exception {
        MockHttpServletRequest request = requestFrom("192.0.2.4");
        request.setMethod("OPTIONS");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        verify(filterChain, times(1)).doFilter(request, response);
        org.junit.jupiter.api.Assertions.assertNull(
                response.getHeader("X-RateLimit-Limit"));
    }

    private MockHttpServletRequest requestFrom(String address) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(address);
        return request;
    }
}
