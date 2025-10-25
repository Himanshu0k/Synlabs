package com.example.synlabs.Security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

/**
 * Filter responsible for processing the JWT in the Authorization header of every request.
 * If a valid token is found, it loads the user and updates the SecurityContext.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    // Dependencies injected via constructor
    public JwtAuthenticationFilter(JwtService jwtService, UserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        // 1. Check for Authorization header
        final String authHeader = request.getHeader("Authorization");
        final String jwt;
        final String userEmail;

        // Ensure the header exists and starts with "Bearer "
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        // 2. Extract JWT
        jwt = authHeader.substring(7);

        try {
            // 3. Extract username (email) from token
            userEmail = jwtService.extractUsername(jwt);

            // 4. Check if user email is valid and authentication context is empty
            if (userEmail != null && SecurityContextHolder.getContext().getAuthentication() == null) {

                // Load UserDetails from the database using the email
                UserDetails userDetails = this.userDetailsService.loadUserByUsername(userEmail);

                // 5. Validate token
                if (jwtService.isTokenValid(jwt, userDetails)) {
                    // If valid, create an Authentication object
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null, // Credentials are not needed once authenticated via token
                            userDetails.getAuthorities()
                    );

                    // Add request details to the token
                    authToken.setDetails(
                            new WebAuthenticationDetailsSource().buildDetails(request)
                    );

                    // 6. Update Security Context
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
        } catch (Exception e) {
            // Log exception (e.g., token expired, invalid signature) and proceed with filter chain.
            // Spring Security will reject access to secured endpoints later.
            System.err.println("JWT processing failed: " + e.getMessage());
        }

        // Proceed to the next filter in the chain (e.g., SecurityConfig rules or the Controller)
        filterChain.doFilter(request, response);
    }
}
