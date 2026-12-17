package com.project.back_end.services;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * Issues and verifies JWTs (HMAC-SHA, signed with jwt.secret).
 * The token's subject identifies the user: the username for admins, the email for doctors and patients.
 */
@Component
public class TokenService {

    private static final long SEVEN_DAYS_MS = 7L * 24 * 60 * 60 * 1000;

    private final AdminRepository adminRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final SecretKey signingKey;

    public TokenService(AdminRepository adminRepository,
                        DoctorRepository doctorRepository,
                        PatientRepository patientRepository,
                        @Value("${jwt.secret}") String secret) {
        this.adminRepository = adminRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.signingKey = getSigningKey(secret);
    }

    /** HMAC key from the configured secret (must be at least 32 bytes for HS256). */
    private static SecretKey getSigningKey(String secret) {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /** A signed token for the given identifier (email or admin username), valid for 7 days. */
    public String generateToken(String identifier) {
        Date now = new Date();
        return Jwts.builder()
                .subject(identifier)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + SEVEN_DAYS_MS))
                .signWith(signingKey)
                .compact();
    }

    /**
     * The identifier (subject) stored in the token, after verifying its signature and expiry.
     *
     * @throws io.jsonwebtoken.JwtException if the token is invalid, tampered with or expired
     */
    public String extractEmail(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    /**
     * True if the token is valid and its subject is an existing user of the given role
     * ("admin", "doctor" or "patient"); false otherwise, including on any parsing error.
     */
    public boolean validateToken(String token, String user) {
        try {
            String identifier = extractEmail(token);
            return switch (user) {
                case "admin" -> adminRepository.findByUsername(identifier) != null;
                case "doctor" -> doctorRepository.findByEmail(identifier) != null;
                case "patient" -> patientRepository.findByEmail(identifier) != null;
                default -> false;
            };
        } catch (Exception e) {
            return false;
        }
    }
}
