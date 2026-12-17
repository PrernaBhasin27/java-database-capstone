package com.project.back_end.controllers;

import java.time.LocalDate;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Doctor;
import com.project.back_end.services.DoctorService;
import com.project.back_end.services.Service;

import jakarta.validation.Valid;

/**
 * REST endpoints for doctors, under "${api.path}doctor" ("/doctor").
 * Listing and filtering are public (patients browse without logging in);
 * adding, updating and deleting doctors require an admin token.
 */
@RestController
@RequestMapping("${api.path}doctor")
public class DoctorController {

    private final DoctorService doctorService;
    private final Service service;

    @Autowired
    public DoctorController(DoctorService doctorService, Service service) {
        this.doctorService = doctorService;
        this.service = service;
    }

    /** Free time slots of a doctor on a date (yyyy-MM-dd). Token must be valid for {user}. */
    @GetMapping("/availability/{user}/{doctorId}/{date}/{token}")
    public ResponseEntity<?> getDoctorAvailability(@PathVariable String user,
                                                   @PathVariable Long doctorId,
                                                   @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                                   @PathVariable String token) {
        if (!isValid(token, user)) {
            return unauthorized();
        }
        return ResponseEntity.ok(Map.of("availability", doctorService.getDoctorAvailability(doctorId, date)));
    }

    /** All doctors, as {"doctors": [...]}. */
    @GetMapping
    public ResponseEntity<?> getDoctors() {
        return ResponseEntity.ok(Map.of("doctors", doctorService.getDoctors()));
    }

    /** Adds a doctor (admin only). */
    @PostMapping("/{token}")
    public ResponseEntity<?> saveDoctor(@Valid @RequestBody Doctor doctor, @PathVariable String token) {
        if (!isValid(token, "admin")) {
            return unauthorized();
        }
        return switch (doctorService.saveDoctor(doctor)) {
            case 1 -> message(HttpStatus.CREATED, "Doctor added successfully.");
            case -1 -> message(HttpStatus.CONFLICT, "A doctor with this email already exists.");
            default -> message(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to add the doctor.");
        };
    }

    /** Doctor login. Body: {"email": "...", "password": "..."}. Returns {"token": ...} on success. */
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> doctorLogin(@Valid @RequestBody Login login) {
        return doctorService.validateDoctor(login);
    }

    /** Updates a doctor (admin only). */
    @PutMapping("/{token}")
    public ResponseEntity<?> updateDoctor(@Valid @RequestBody Doctor doctor, @PathVariable String token) {
        if (!isValid(token, "admin")) {
            return unauthorized();
        }
        return switch (doctorService.updateDoctor(doctor)) {
            case 1 -> message(HttpStatus.OK, "Doctor updated successfully.");
            case -1 -> message(HttpStatus.NOT_FOUND, "Doctor not found.");
            default -> message(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to update the doctor.");
        };
    }

    /** Deletes a doctor and their appointments (admin only). */
    @DeleteMapping("/{id}/{token}")
    public ResponseEntity<?> deleteDoctor(@PathVariable long id, @PathVariable String token) {
        if (!isValid(token, "admin")) {
            return unauthorized();
        }
        return switch (doctorService.deleteDoctor(id)) {
            case 1 -> message(HttpStatus.OK, "Doctor deleted successfully.");
            case -1 -> message(HttpStatus.NOT_FOUND, "Doctor not found.");
            default -> message(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to delete the doctor.");
        };
    }

    /**
     * Filters doctors by name, time ("AM"/"PM") and specialty; "null" means "no filter".
     * Returns {"doctors": [...]}.
     */
    @GetMapping("/filter/{name}/{time}/{speciality}")
    public ResponseEntity<?> filter(@PathVariable String name,
                                    @PathVariable String time,
                                    @PathVariable String speciality) {
        return ResponseEntity.ok(service.filterDoctor(name, speciality, time));
    }

    // ----- helpers -----

    private boolean isValid(String token, String role) {
        return service.validateToken(token, role).getStatusCode().is2xxSuccessful();
    }

    private static ResponseEntity<Map<String, String>> unauthorized() {
        return message(HttpStatus.UNAUTHORIZED, "Invalid or expired token.");
    }

    private static ResponseEntity<Map<String, String>> message(HttpStatus status, String text) {
        return ResponseEntity.status(status).body(Map.of("message", text));
    }
}
