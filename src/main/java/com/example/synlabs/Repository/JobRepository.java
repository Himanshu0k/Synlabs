package com.example.synlabs.Repository;

import com.example.synlabs.Model.Job;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository interface for managing Job entities.
 * Extends JpaRepository to inherit standard CRUD operations for jobs.
 */
public interface JobRepository extends JpaRepository<Job, Long> {

    // Spring Data JPA automatically provides methods like:
    // Job save(Job job)
    // Optional<Job> findById(Long id)
    // List<Job> findAll()
    // void delete(Job job)

    // Custom query methods can be added here if needed,
    // e.g., List<Job> findByCompanyName(String companyName);
}

