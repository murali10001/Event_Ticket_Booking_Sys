package com.example.backend.email;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;

@Slf4j
@Service
public class SmtpEmailService implements EmailService {

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String verificationBaseUrl;

    public SmtpEmailService(
            JavaMailSender mailSender,
            @Value("${app.mail.from}") String fromAddress,
            @Value("${app.auth.verification-base-url:http://localhost:8080}") String verificationBaseUrl
    ) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.verificationBaseUrl = verificationBaseUrl;
    }

    @Override
    public void sendVerificationEmail(String toEmail, String verificationToken) {
        if (!StringUtils.hasText(toEmail)) {
            throw new IllegalArgumentException("Recipient email must not be blank");
        }
        if (!StringUtils.hasText(verificationToken)) {
            throw new IllegalArgumentException("Verification token must not be blank");
        }

        String verificationUrl = UriComponentsBuilder.fromUriString(verificationBaseUrl)
                .path("/api/auth/verify")
                .queryParam("token", verificationToken)
                .toUriString();

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(toEmail);
        message.setSubject("Verify your Event Ticket Booking account");
        message.setText(
                "Welcome! Please verify your email address by opening the link below:\n\n"
                        + verificationUrl
                        + "\n\nIf you did not create this account, you can ignore this email."
        );

        try {
            mailSender.send(message);
            log.info("Verification email dispatched to {}", toEmail);
        } catch (MailException ex) {
            log.error("Failed to send verification email to {}", toEmail, ex);
            throw new EmailDeliveryException("Unable to send verification email", ex);
        }
    }
}
