package com.example.backend.auth.dto;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresInMs,
        String email,
        String fullName,
        String role
) {
}
