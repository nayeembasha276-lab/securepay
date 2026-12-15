package com.securepay.security;

import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private static final int MAX_REQUESTS = 100;
    private static final long WINDOW_MS = 60_000;

    private final ObjectMapper objectMapper;

    private final ConcurrentHashMap<String, Counter> counters =
            new ConcurrentHashMap<>();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return HttpMethod.OPTIONS.matches(request.getMethod());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String key = getClientKey(request);

        long now = System.currentTimeMillis();
        long currentWindow = now / WINDOW_MS;

        Counter counter = counters.computeIfAbsent(
                key, k -> new Counter(currentWindow)
        );

        synchronized (counter) {

            if (counter.window != currentWindow) {
                counter.window = currentWindow;
                counter.count = 0;
            }

            counter.count++;

            int remaining = Math.max(
                    0, MAX_REQUESTS - counter.count
            );

            long resetSeconds =
                    ((currentWindow + 1) * WINDOW_MS - now + 999) / 1000;

            response.setHeader(
                    "X-RateLimit-Limit",
                    String.valueOf(MAX_REQUESTS)
            );

            response.setHeader(
                    "X-RateLimit-Remaining",
                    String.valueOf(remaining)
            );

            response.setHeader(
                    "X-RateLimit-Reset",
                    String.valueOf(resetSeconds)
            );

            if (counter.count > MAX_REQUESTS) {

                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");

                Map<String, Object> error = new LinkedHashMap<>();
                error.put("timestamp", LocalDateTime.now());
                error.put("status", 429);
                error.put("error", "Too Many Requests");
                error.put("message", "Rate limit exceeded");

                objectMapper.writeValue(response.getWriter(), error);

                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private String getClientKey(HttpServletRequest request) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null
                && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof UserDetails user) {

            return "USER:" + user.getUsername();
        }

        return "IP:" + request.getRemoteAddr();
    }

    private static class Counter {

        private long window;
        private int count;

        Counter(long window) {
            this.window = window;
        }
    }
}