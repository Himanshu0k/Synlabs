package com.example.synlabs.Repository;

import com.example.synlabs.Model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

/**
 * Repository interface for managing User entities.
 * Extends JpaRepository to inherit standard CRUD operations.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Custom method to find a User by their email address.
     * This is crucial for authentication, as the email is used as the username.
     * Spring Data JPA automatically generates the query for this method name.
     *
     * @param email The email address of the user.
     * @return An Optional containing the User if found, or empty otherwise.
     */
    Optional<User> findByEmail(String email);

    // Other basic CRUD methods (save, findById, findAll, delete) are inherited.
}

