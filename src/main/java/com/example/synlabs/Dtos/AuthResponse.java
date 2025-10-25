package com.example.synlabs.Dtos;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * Data Transfer Object for the successful authentication response (POST /login).
 * Carries the generated JWT token back to the client.
 */
@Data
@AllArgsConstructor
public class AuthResponse {
    private String token;
    private String message;
}

