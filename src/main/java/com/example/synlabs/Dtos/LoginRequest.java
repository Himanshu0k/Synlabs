package com.example.synlabs.Dtos;

import lombok.Data;

/**
 * Data Transfer Object for user login requests (POST /login).
 * Used to receive the user's email and password credentials for authentication.
 */
@Data
public class LoginRequest {
    private String email;
    private String password;
}
