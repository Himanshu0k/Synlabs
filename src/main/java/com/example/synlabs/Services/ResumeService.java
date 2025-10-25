package com.example.synlabs.Services;

import com.example.synlabs.Model.User;
import com.example.synlabs.Model.Profile;
import com.example.synlabs.Repository.ProfileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ResumeService {

    private final RestTemplate restTemplate;
    private final ProfileRepository profileRepository;

    // IMPORTANT: Replace this with your actual API key!
    @Value("${apilayer.resume.apikey:0bWeisRWoLj3UdXt3MXMSMWptYFIpQfS}")
    private String apiKey;

    private static final String API_URL = "https://api.apilayer.com/resume_parser/upload";

    public ResumeService(RestTemplate restTemplate, ProfileRepository profileRepository) {
        this.restTemplate = restTemplate;
        this.profileRepository = profileRepository;
    }

    // This method handles the file upload and parsing
    public Profile processResume(User applicant, File resumeFile) {
        // 1. Build Request Headers
        HttpHeaders headers = new HttpHeaders();
        // Note: Content-Type is set automatically by RestTemplate when using MultiValueMap
        headers.set("apikey", apiKey);

        // 2. Build Request Body (Multipart/form-data simulation)
        // File must be sent as binary data, so we use a FileSystemResource
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new FileSystemResource(resumeFile));

        // 3. Create HTTP Entity
        HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

        try {
            // 4. Send API Request
            ResponseEntity<Map> response = restTemplate.exchange(
                    API_URL,
                    HttpMethod.POST,
                    requestEntity,
                    Map.class
            );

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return saveExtractedData(applicant, resumeFile.getAbsolutePath(), response.getBody());
            } else {
                // Handle API error (e.g., throw a custom exception or log it)
                System.err.println("Resume API failed with status: " + response.getStatusCode());
                return null;
            }
        } catch (Exception e) {
            System.err.println("Error calling Resume API: " + e.getMessage());
            // Log exception and return a profile with null extracted data
            return saveInitialProfile(applicant, resumeFile.getAbsolutePath());
        }
    }

    // Helper method to parse JSON and store data in the Profile
    private Profile saveExtractedData(User applicant, String fileAddress, Map<String, Object> responseData) {
        // Use default profile or create a new one
        Profile profile = applicant.getProfile() != null ? applicant.getProfile() : new Profile();
        profile.setApplicant(applicant);
        profile.setResumeFileAddress(fileAddress);

        // Extract fields exactly as requested (store as formatted strings)
        profile.setName((String) responseData.get("name"));
        profile.setEmail((String) responseData.get("email"));
        profile.setPhone((String) responseData.get("phone"));

        // Process complex fields (Skills, Experience, Education) into single strings
        // Skills (List of Strings) -> Comma separated string
        List<String> skillsList = (List<String>) responseData.getOrDefault("skills", List.of());
        profile.setSkills(String.join(", ", skillsList));

        // Experience and Education (List of Objects) -> Formatted string
        profile.setExperience(formatListOfMaps(
                (List<Map<String, Object>>) responseData.getOrDefault("experience", List.of()), "name"));

        profile.setEducation(formatListOfMaps(
                (List<Map<String, Object>>) responseData.getOrDefault("education", List.of()), "name"));

        // Save the updated profile (will update if one exists, or insert new)
        return profileRepository.save(profile);
    }

    private Profile saveInitialProfile(User applicant, String fileAddress) {
        Profile profile = applicant.getProfile() != null ? applicant.getProfile() : new Profile();
        profile.setApplicant(applicant);
        profile.setResumeFileAddress(fileAddress);
        // All other fields remain null/empty if API failed
        return profileRepository.save(profile);
    }

    // Generic formatter for lists of objects (like education/experience)
    private String formatListOfMaps(List<Map<String, Object>> list, String key) {
        return list.stream()
                .map(item -> (String) item.getOrDefault(key, "N/A"))
                .collect(Collectors.joining("; "));
    }
}

