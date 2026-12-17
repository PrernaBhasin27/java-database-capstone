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

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Patient;
import com.project.back_end.services.AppointmentService;
import com.project.back_end.services.Service;

import jakarta.validation.Valid;

/**
 * REST endpoints for appointments, under "/appointments".
 * Doctors list their appointments; patients book, update and cancel their own.
 */
@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final Service service;

    @Autowired
    public AppointmentController(AppointmentService appointmentService, Service service) {
        this.appointmentService = appointmentService;
        this.service = service;
    }

    /**
     * A doctor's appointments on a date (yyyy-MM-dd), optionally filtered by patient name
     * ("null" = no filter). Returns {"appointments": [...]}.
     */
    @GetMapping("/{date}/{patientName}/{token}")
    public ResponseEntity<?> getAppointments(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                             @PathVariable String patientName,
                                             @PathVariable String token) {
        if (!isValid(token, "doctor")) {
            return unauthorized();
        }
        return ResponseEntity.ok(appointmentService.getAppointment(patientName, date, token));
    }

    /**
     * Books an appointment for the patient in the token. The patient in the request body
     * is ignored, so a patient can only book for themselves.
     */
    @PostMapping("/{token}")
    public ResponseEntity<?> bookAppointment(@Valid @RequestBody Appointment appointment,
                                                               @PathVariable String token) {
        if (!isValid(token, "patient")) {
            return unauthorized();
        }
        Patient patient = appointmentService.patientFromToken(token);
        if (patient == null) {
            return unauthorized();
        }
        appointment.setPatient(patient);
        appointment.setStatus(AppointmentDTO.STATUS_SCHEDULED);

        int availability = service.validateAppointment(appointment);
        if (availability == -1) {
            return message(HttpStatus.BAD_REQUEST, "Invalid doctor ID.");
        }
        if (availability == 0) {
            return message(HttpStatus.CONFLICT, "Appointment already booked for the given time or doctor not available.");
        }

        return appointmentService.bookAppointment(appointment) == 1
                ? message(HttpStatus.CREATED, "Appointment booked successfully.")
                : message(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to book the appointment.");
    }

    /** Changes the doctor/time of the token patient's own scheduled appointment. */
    @PutMapping("/{token}")
    public ResponseEntity<?> updateAppointment(@RequestBody Appointment appointment,
                                                                 @PathVariable String token) {
        if (!isValid(token, "patient")) {
            return unauthorized();
        }
        return appointmentService.updateAppointment(appointment, token);
    }

    /** Cancels the token patient's own appointment. */
    @DeleteMapping("/{id}/{token}")
    public ResponseEntity<?> cancelAppointment(@PathVariable long id,
                                                                 @PathVariable String token) {
        if (!isValid(token, "patient")) {
            return unauthorized();
        }
        return appointmentService.cancelAppointment(id, token);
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
