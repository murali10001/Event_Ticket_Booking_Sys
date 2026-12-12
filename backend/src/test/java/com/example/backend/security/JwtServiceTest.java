package com.example.backend.security;

import com.example.backend.user.Role;
import com.example.backend.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String TEST_SECRET = "test-only-jwt-secret-key-at-least-32-bytes-long-123456";

    @Test
    void generateAndValidateToken_succeedsForMatchingUser() {
        JwtService jwtService = new JwtService(TEST_SECRET, 3600000L);
        User user = User.builder()
                .id(42L)
                .email("alice@example.com")
                .passwordHash("hashed")
                .role(Role.ADMIN)
                .emailVerified(true)
                .build();

        String token = jwtService.generateToken(user);

        assertThat(jwtService.extractEmail(token)).isEqualTo("alice@example.com");
        assertThat(jwtService.extractRole(token)).isEqualTo("ADMIN");

        UserDetails userDetails = new org.springframework.security.core.userdetails.User(
                "alice@example.com",
                "hashed",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
        );
        assertThat(jwtService.isTokenValid(token, userDetails)).isTrue();
    }

    @Test
    void isTokenValid_returnsFalseForDifferentUserOrTamperedToken() {
        JwtService jwtService = new JwtService(TEST_SECRET, 3600000L);
        User user = User.builder()
                .id(1L)
                .email("alice@example.com")
                .passwordHash("hashed")
                .role(Role.USER)
                .emailVerified(true)
                .build();

        String token = jwtService.generateToken(user);

        UserDetails otherUser = new org.springframework.security.core.userdetails.User(
                "bob@example.com",
                "hashed",
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );

        assertThat(jwtService.isTokenValid(token, otherUser)).isFalse();
        assertThat(jwtService.isTokenValid(token + "tamper", otherUser)).isFalse();
    }

    @Test
    void constructor_rejectsShortSecret() {
        assertThatThrownBy(() -> new JwtService("too-short", 3600000L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
    }
}
