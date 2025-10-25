package com.example.synlabs.Repository;

import com.example.synlabs.Model.Profile;
import com.example.synlabs.Model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

/**
 * Repository interface for managing Profile entities.
 * The Profile holds all the resume-parsed data for an Applicant.
 * Extends JpaRepository to inherit standard CRUD operations.
 */
public interface ProfileRepository extends JpaRepository<Profile, Long> {

    /**
     * Custom method to find a Profile associated with a specific User.
     * This is useful because every User (who is an Applicant) has one Profile.
     *
     * @param applicant The User object (Applicant) whose profile is sought.
     * @return An Optional containing the Profile if found, or empty otherwise.
     */
    Optional<Profile> findByApplicant(User applicant);

    // Other basic CRUD methods (save, findById, findAll, delete) are inherited.
}
