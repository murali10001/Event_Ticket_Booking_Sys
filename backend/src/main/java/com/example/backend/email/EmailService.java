package com.example.backend.email;

public interface EmailService {

    void sendVerificationEmail(String toEmail, String verificationToken);
}
