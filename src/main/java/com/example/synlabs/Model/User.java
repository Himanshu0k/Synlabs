package com.example.synlabs.Model;
//public class User {
//}
//package com.recruitment.models;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.util.List;

@Entity
@Data
@Table(name = "users")
@NoArgsConstructor
@AllArgsConstructor
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // User Model Fields
    private String name;
    @Column(unique = true, nullable = false)
    private String email;
    private String address;

    // UserType (Applicant/Admin) must be strictly controlled
    @Enumerated(EnumType.STRING)
    private UserType userType;

    // PasswordHash: Hashed password using BCrypt
    private String passwordHash;

    private String profileHeadline;

    // Profile: One-to-One relationship
    @OneToOne(mappedBy = "applicant", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private Profile profile;

    // Utility Enum for UserType
    public enum UserType {
        Applicant,
        Admin
    }
}

