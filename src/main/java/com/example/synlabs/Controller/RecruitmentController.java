package com.example.synlabs.Controller;

import com.example.synlabs.Dtos.AuthResponse;
import com.example.synlabs.Dtos.JobCreationRequest;
import com.example.synlabs.Dtos.LoginRequest;
import com.example.synlabs.Dtos.SignupRequest;
import com.example.synlabs.Model.Job;
import com.example.synlabs.Model.Profile;
import com.example.synlabs.Model.User;
import com.example.synlabs.Model.User.UserType;
import com.example.synlabs.Repository.JobRepository;
import com.example.synlabs.Repository.UserRepository;
import com.example.synlabs.Security.JwtService;
import com.example.synlabs.Services.ResumeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.Principal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * REST controller for the Recruitment Management System.
 * Implements all core APIs, with authentication handled via JWT and Spring Security.
 */
@RestController
@RequestMapping("/")
public class RecruitmentController {

    private final ResumeService resumeService;
    private final UserRepository userRepository;
    private final JobRepository jobRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    // All necessary dependencies injected via constructor
    public RecruitmentController(
            ResumeService resumeService,
            UserRepository userRepository,
            JobRepository jobRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService) {
        this.resumeService = resumeService;
        this.userRepository = userRepository;
        this.jobRepository = jobRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    // --- AUTHENTICATION APIs ---

    /**
     * POST /signup : Create a profile on the system.
     */
    @PostMapping("/signup")
    public ResponseEntity<String> signup(@RequestBody SignupRequest request) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            return new ResponseEntity<>("User with email " + request.getEmail() + " already exists.", HttpStatus.BAD_REQUEST);
        }

        // 1. Hash password and create new User
        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword())); // Hashing the password
        user.setUserType(request.getUserType());
        user.setProfileHeadline(request.getProfileHeadline());
        user.setAddress(request.getAddress());

        // 2. Save User to database
        userRepository.save(user);

        return new ResponseEntity<>("User " + request.getEmail() + " created successfully.", HttpStatus.CREATED);
    }

    /**
     * POST /login : Authenticate users and return a JWT token.
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request) {
        try {
            // 1. Authenticate user credentials using the AuthenticationManager
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );

            // 2. Load UserDetails and generate JWT token if successful
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            String token = jwtService.generateToken(userDetails);

            return ResponseEntity.ok(new AuthResponse(token, "Login successful."));

        } catch (Exception e) {
            // Catch AuthenticationException if credentials are bad
            return new ResponseEntity<>(new AuthResponse(null, "Invalid credentials or user not found."), HttpStatus.UNAUTHORIZED);
        }
    }

    // --- APPLICANT APIS ---

    /**
     * POST /uploadResume : Authenticated API for uploading resume files (PDF or DOCX).
     * Security is handled by SecurityConfig (Role: Applicant).
     * @param principal The currently authenticated user's details, automatically injected by Spring Security.
     */
    @PostMapping("/uploadResume")
    public ResponseEntity<String> uploadResume(Principal principal, @RequestPart("file") MultipartFile file) {
        // Retrieve the full User object from the database using the authenticated email
        User applicant = userRepository.findByEmail(principal.getName()).orElseThrow(
                () -> new UsernameNotFoundException("Authenticated user not found.")
        );

        String contentType = file.getContentType();
        if (contentType == null || (!contentType.endsWith("pdf") && !contentType.endsWith("docx"))) {
            return new ResponseEntity<>("Invalid file format. Only PDF and DOCX are allowed.", HttpStatus.BAD_REQUEST);
        }

        // --- 1. Save File Temporarily (In production, upload to S3/GCS) ---
        File tempFile;
        try {
            Path tempDir = Files.createTempDirectory("resumes");
            tempFile = tempDir.resolve(UUID.randomUUID().toString() + "_" + file.getOriginalFilename()).toFile();
            file.transferTo(tempFile);
        } catch (IOException e) {
            System.err.println("File upload failed: " + e.getMessage());
            return new ResponseEntity<>("File upload failed.", HttpStatus.INTERNAL_SERVER_ERROR);
        }

        // --- 2. Process Resume (Call Third-Party API) ---
        resumeService.processResume(applicant, tempFile);

        return ResponseEntity.ok("Resume uploaded and processing initiated. Profile data updated.");
    }

    /**
     * GET /jobs : Authenticated API for fetching job openings.
     * Security is handled by SecurityConfig (Role: Admin or Applicant).
     */
    @GetMapping("/jobs")
    public ResponseEntity<List<Job>> getJobOpenings(Principal principal) {
        List<Job> activeJobs = jobRepository.findAll();
        return ResponseEntity.ok(activeJobs);
    }

    /**
     * GET /jobs/apply?job_id={job_id} : Authenticated API for applying to a particular job.
     * Security is handled by SecurityConfig (Role: Applicant).
     * @param principal The currently authenticated user's details.
     */
    @GetMapping("/jobs/apply")
    public ResponseEntity<String> applyToJob(Principal principal, @RequestParam Long job_id) {
        User applicant = userRepository.findByEmail(principal.getName()).orElseThrow(
                () -> new UsernameNotFoundException("Authenticated user not found.")
        );

        Optional<Job> jobOptional = jobRepository.findById(job_id);
        if (jobOptional.isEmpty()) {
            return new ResponseEntity<>("Job not found with ID: " + job_id, HttpStatus.NOT_FOUND);
        }
        Job job = jobOptional.get();

        // Add applicant to the job's applicants Set and save
        job.addApplicant(applicant);
        jobRepository.save(job);

        return ResponseEntity.ok("Application submitted successfully for Job ID: " + job_id);
    }

    // --- ADMIN APIS ---

    /**
     * POST /admin/job : Authenticated API for creating job openings.
     * Security is handled by SecurityConfig (Role: Admin).
     * @param principal The currently authenticated admin user.
     */
    @PostMapping("/admin/job")
    public ResponseEntity<Job> createJob(Principal principal, @RequestBody JobCreationRequest request) {
        User admin = userRepository.findByEmail(principal.getName()).orElseThrow(
                () -> new UsernameNotFoundException("Authenticated user not found.")
        );

        Job newJob = new Job();
        newJob.setTitle(request.getTitle());
        newJob.setDescription(request.getDescription());
        newJob.setCompanyName(request.getCompanyName());
        newJob.setPostedBy(admin);

        // Save the Job entity
        Job savedJob = jobRepository.save(newJob);

        return new ResponseEntity<>(savedJob, HttpStatus.CREATED);
    }

    /**
     * GET /admin/job/{job_id} : Authenticated API for fetching job details and applicants.
     * Security is handled by SecurityConfig (Role: Admin).
     */
    @GetMapping("/admin/job/{job_id}")
    public ResponseEntity<Job> getJobDetails(Principal principal, @PathVariable Long job_id) {
        Optional<Job> jobOptional = jobRepository.findById(job_id);
        if (jobOptional.isEmpty()) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }

        return ResponseEntity.ok(jobOptional.get());
    }

    /**
     * GET /admin/applicants : Authenticated API for fetching a list of all users.
     * Security is handled by SecurityConfig (Role: Admin).
     */
    @GetMapping("/admin/applicants")
    public ResponseEntity<List<User>> getAllApplicants(Principal principal) {
        List<User> applicants = userRepository.findAll().stream()
                .filter(u -> u.getUserType() == UserType.Applicant)
                .toList();

        return ResponseEntity.ok(applicants);
    }

    /**
     * GET /admin/applicant/{applicant_id} : Authenticated API for fetching extracted data of an applicant.
     * Security is handled by SecurityConfig (Role: Admin).
     */
    @GetMapping("/admin/applicant/{applicant_id}")
    public ResponseEntity<Profile> getApplicantData(Principal principal, @PathVariable Long applicant_id) {

        Optional<User> userOptional = userRepository.findById(applicant_id);
        if (userOptional.isEmpty() || userOptional.get().getUserType() != UserType.Applicant) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }

        Profile profile = userOptional.get().getProfile();

        if (profile == null) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }

        return ResponseEntity.ok(profile);
    }
}
