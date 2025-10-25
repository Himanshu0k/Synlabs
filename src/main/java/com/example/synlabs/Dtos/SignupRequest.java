package com.example.synlabs.Dtos;

import com.example.synlabs.Model.User.UserType;
import lombok.Data;

/**
 * Data Transfer Object for user sign-up requests (POST /signup).
 * Used to receive user credentials and initial profile information.
 */
@Data
public class SignupRequest {
    private String name;
    private String email;
    private String password;
    private UserType userType; // Must be "Admin" or "Applicant"
    private String profileHeadline;
    private String address;
}

