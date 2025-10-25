package com.example.synlabs.Model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Nested Profile Entity (Details extracted from Resume)
@Entity
@Data
@Table(name = "profiles")
@NoArgsConstructor
@AllArgsConstructor
public class Profile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Link back to the Applicant User
    @OneToOne
    @JoinColumn(name = "user_id", referencedColumnName = "id", nullable = false)
    private User applicant;

    // Resume File Address: path to the stored resume file (S3 URL or local path)
    private String resumeFileAddress;

    // Fields extracted from Third-Party API (stored as formatted strings)
    @Column(columnDefinition = "TEXT")
    private String skills;

    @Column(columnDefinition = "TEXT")
    private String education;

    @Column(columnDefinition = "TEXT")
    private String experience;

    private String name;
    private String email;
    private String phone;
}
