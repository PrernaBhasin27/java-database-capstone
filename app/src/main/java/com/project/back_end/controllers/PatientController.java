package com.project.back_end.controllers;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Patient;
import com.project.back_end.services.PatientService;
import com.project.back_end.services.Service;

import jakarta.validation.Valid;

/**
 * REST endpoints for patients, under "${api.path}patient" ("/patient").
 */
@RestController
@RequestMapping("${api.path}patient")
public class PatientController {

    private final PatientService patientService;
    private final Service service;

    @Autowired
    public PatientController(PatientService patientService, Service service) {
        this.patientService = patientService;
        this.service = service;
    }

    /** The logged-in patient's details, as {"patient": {...}}. */
    @GetMapping("/{token}")
    public ResponseEntity<?> getPatient(@PathVariable String token) {
        if (!isValid(token, "patient")) {
            return unauthorized();
        }
        return patientService.getPatientDetails(token);
    }

    /** Patient sign-up. Rejected if a patient with the same email or phone already exists. */
    @PostMapping
    public ResponseEntity<?> createPatient(@Valid @RequestBody Patient patient) {
        if (!service.validatePatient(patient)) {
            return message(HttpStatus.CONFLICT, "A patient with this email or phone number already exists.");
        }
        return patientService.createPatient(patient) == 1
                ? message(HttpStatus.CREATED, "Signup successful.")
                : message(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error.");
    }

    /** Patient login. Body: {"email": "...", "password": "..."}. Returns {"token": ...} on success. */
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@Valid @RequestBody Login login) {
        return service.validatePatientLogin(login);
    }

    /**
     * A patient's appointments, as {"appointments": [...]}.
     * {user} is "patient" (own appointments) or "doctor" (that doctor's appointments with the patient).
     */
    @GetMapping("/{id}/{user}/{token}")
    public ResponseEntity<?> getPatientAppointment(@PathVariable Long id,
                                                   @PathVariable String user,
                                                   @PathVariable String token) {
        if (!isValid(token, user)) {
            return unauthorized();
        }
        return patientService.getPatientAppointment(id, token, user);
    }

    /** Filters the token patient's appointments by condition ("past"/"future") and doctor name; "null" = no filter. */
    @GetMapping("/filter/{condition}/{name}/{token}")
    public ResponseEntity<?> filterPatientAppointment(@PathVariable String condition,
                                                      @PathVariable String name,
                                                      @PathVariable String token) {
        if (!isValid(token, "patient")) {
            return unauthorized();
        }
        return service.filterPatient(condition, name, token);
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
