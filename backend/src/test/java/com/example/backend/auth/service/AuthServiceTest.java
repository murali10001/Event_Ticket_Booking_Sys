package com.example.backend.auth.service;

import com.example.backend.auth.dto.AuthResponse;
import com.example.backend.auth.dto.LoginRequest;
import com.example.backend.auth.dto.MessageResponse;
import com.example.backend.auth.dto.RegisterRequest;
import com.example.backend.auth.exception.AuthenticationFailedException;
import com.example.backend.auth.exception.EmailNotVerifiedException;
import com.example.backend.email.EmailService;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.DuplicateResourceException;
import com.example.backend.security.JwtService;
import com.example.backend.user.Role;
import com.example.backend.user.User;
import com.example.backend.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private JwtService jwtService;

    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthService(userRepository, passwordEncoder, emailService, jwtService, 60L);
    }

    @Test
    void register_hashesPasswordSavesUserAndSendsVerificationEmail() {
        when(userRepository.existsByEmailIgnoreCase("user@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(1L);
            return u;
        });

        MessageResponse response = authService.register(
                new RegisterRequest("  USER@Example.com ", "Secret123!", "  Jane Doe ", 25, "+1-555-0100")
        );

        assertThat(response.message()).contains("Registration successful");

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User saved = userCaptor.getValue();

        assertThat(saved.getEmail()).isEqualTo("user@example.com");
        assertThat(saved.getFullName()).isEqualTo("Jane Doe");
        assertThat(saved.getAge()).isEqualTo(25);
        assertThat(saved.getPhoneNumber()).isEqualTo("+1-555-0100");
        assertThat(saved.getPasswordHash()).isNotEqualTo("Secret123!");
        assertThat(passwordEncoder.matches("Secret123!", saved.getPasswordHash())).isTrue();
        assertThat(saved.getRole()).isEqualTo(Role.USER);
        assertThat(saved.isEmailVerified()).isFalse();
        assertThat(saved.getVerificationToken()).isNotBlank();
        assertThat(saved.getVerificationTokenExpiry()).isAfter(Instant.now());

        verify(emailService).sendVerificationEmail("user@example.com", saved.getVerificationToken());
    }

    @Test
    void register_duplicateEmail_throwsDuplicateResourceException() {
        when(userRepository.existsByEmailIgnoreCase("user@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("user@example.com", "Secret123!", "Jane Doe", 25, "+1-555-0100")
        ))
                .isInstanceOf(DuplicateResourceException.class);
        verifyNoInteractions(emailService);
    }

    @Test
    void verifyEmail_validToken_marksUserVerifiedAndClearsToken() {
        User user = User.builder()
                .id(1L)
                .email("user@example.com")
                .passwordHash("hash")
                .role(Role.USER)
                .emailVerified(false)
                .verificationToken("valid-token")
                .verificationTokenExpiry(Instant.now().plus(30, ChronoUnit.MINUTES))
                .build();
        when(userRepository.findByVerificationToken("valid-token")).thenReturn(Optional.of(user));

        MessageResponse response = authService.verifyEmail("valid-token");

        assertThat(response.message()).contains("Email verified successfully");
        assertThat(user.isEmailVerified()).isTrue();
        assertThat(user.getVerificationToken()).isNull();
        assertThat(user.getVerificationTokenExpiry()).isNull();
        verify(userRepository).save(user);
    }

    @Test
    void verifyEmail_expiredToken_throwsBadRequestException() {
        User user = User.builder()
                .id(1L)
                .email("user@example.com")
                .passwordHash("hash")
                .emailVerified(false)
                .verificationToken("expired-token")
                .verificationTokenExpiry(Instant.now().minus(5, ChronoUnit.MINUTES))
                .build();
        when(userRepository.findByVerificationToken("expired-token")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.verifyEmail("expired-token"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("expired");
    }

    @Test
    void login_unverifiedUser_throwsEmailNotVerifiedException() {
        User user = User.builder()
                .id(1L)
                .email("user@example.com")
                .passwordHash(passwordEncoder.encode("Secret123!"))
                .role(Role.USER)
                .emailVerified(false)
                .build();
        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("user@example.com", "Secret123!")))
                .isInstanceOf(EmailNotVerifiedException.class);
        verifyNoInteractions(jwtService);
    }

    @Test
    void login_wrongPassword_throwsAuthenticationFailedException() {
        User user = User.builder()
                .id(1L)
                .email("user@example.com")
                .passwordHash(passwordEncoder.encode("Secret123!"))
                .role(Role.USER)
                .emailVerified(true)
                .build();
        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("user@example.com", "WrongPass!")))
                .isInstanceOf(AuthenticationFailedException.class);
        verifyNoInteractions(jwtService);
    }

    @Test
    void login_verifiedUser_returnsJwtAuthResponse() {
        User user = User.builder()
                .id(1L)
                .email("user@example.com")
                .passwordHash(passwordEncoder.encode("Secret123!"))
                .role(Role.USER)
                .emailVerified(true)
                .build();
        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(eq(user))).thenReturn("jwt-token");
        when(jwtService.getExpirationMs()).thenReturn(3600000L);

        AuthResponse response = authService.login(new LoginRequest("user@example.com", "Secret123!"));

        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresInMs()).isEqualTo(3600000L);
        assertThat(response.email()).isEqualTo("user@example.com");
        assertThat(response.role()).isEqualTo("USER");
    }
}
