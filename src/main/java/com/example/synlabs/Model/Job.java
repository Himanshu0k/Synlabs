package com.example.synlabs.Model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Data
@Table(name = "jobs")
@NoArgsConstructor
@AllArgsConstructor
public class Job {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    @Column(columnDefinition = "TEXT")
    private String description;
    private String companyName;

    // PostedOn: datetime
    private LocalDateTime postedOn = LocalDateTime.now();

    // TotalApplications: int (can be derived or maintained for performance)
    private int totalApplications = 0;

    // PostedBy: Link to the Admin User who created the job
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "posted_by_user_id", nullable = false)
    private User postedBy;

    // Applicants: Many-to-Many relationship to track who applied
    @ManyToMany
    @JoinTable(
            name = "job_applicants",
            joinColumns = @JoinColumn(name = "job_id"),
            inverseJoinColumns = @JoinColumn(name = "applicant_id")
    )
    private Set<User> applicants = new HashSet<>();

    public void addApplicant(User applicant) {
        this.applicants.add(applicant);
        this.totalApplications++;
    }
}
