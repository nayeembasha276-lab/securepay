package com.securepay.security;

import com.securepay.entity.User;
import com.securepay.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CustomUserDetailsService userDetailsService;

    @Test
    void loadUserByUsernameShouldCreateUserDetailsWithUserRole() {
        User user = User.builder()
                .email("user@example.com")
                .password("encoded-password")
                .build();
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));

        UserDetails details =
                userDetailsService.loadUserByUsername("user@example.com");

        assertEquals("user@example.com", details.getUsername());
        assertEquals("encoded-password", details.getPassword());
        assertEquals(1, details.getAuthorities().size());
        assertEquals("ROLE_USER",
                details.getAuthorities().iterator().next().getAuthority());
        verify(userRepository).findByEmail("user@example.com");
    }

    @Test
    void loadUserByUsernameShouldRejectUnknownEmail() {
        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        UsernameNotFoundException exception = assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername(
                        "missing@example.com"));

        assertEquals("User not found with email: missing@example.com",
                exception.getMessage());
    }
}
