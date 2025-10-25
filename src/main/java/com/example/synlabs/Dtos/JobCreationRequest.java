package com.example.synlabs.Dtos;

import lombok.Data;

/**
 * Data Transfer Object for creating a new job opening (POST /admin/job).
 */
@Data
public class JobCreationRequest {
    private String title;
    private String description;
    private String companyName;
}

