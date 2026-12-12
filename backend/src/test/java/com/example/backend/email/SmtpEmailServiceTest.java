package com.example.backend.email;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class SmtpEmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    private SmtpEmailService emailService;

    @BeforeEach
    void setUp() {
        emailService = new SmtpEmailService(mailSender, "no-reply@example.test", "http://localhost:8080");
    }

    @Test
    void sendVerificationEmail_dispatchesMessageWithVerificationLink() {
        emailService.sendVerificationEmail("user@example.com", "token-123");

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());

        SimpleMailMessage sent = captor.getValue();
        assertThat(sent.getFrom()).isEqualTo("no-reply@example.test");
        assertThat(sent.getTo()).containsExactly("user@example.com");
        assertThat(sent.getSubject()).contains("Verify");
        assertThat(sent.getText()).contains("http://localhost:8080/api/auth/verify?token=token-123");
    }

    @Test
    void sendVerificationEmail_whenMailSenderFails_throwsEmailDeliveryException() {
        doThrow(new MailSendException("SMTP down")).when(mailSender).send(any(SimpleMailMessage.class));

        assertThatThrownBy(() -> emailService.sendVerificationEmail("user@example.com", "token-123"))
                .isInstanceOf(EmailDeliveryException.class)
                .hasMessageContaining("Unable to send verification email");
    }

    @Test
    void sendVerificationEmail_blankRecipientOrToken_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> emailService.sendVerificationEmail(" ", "token-123"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> emailService.sendVerificationEmail("user@example.com", " "))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(mailSender);
    }
}
