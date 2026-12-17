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

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Prescription;
import com.project.back_end.services.AppointmentService;
import com.project.back_end.services.PrescriptionService;
import com.project.back_end.services.Service;

import jakarta.validation.Valid;

/**
 * REST endpoints for prescriptions, under "${api.path}prescription" ("/prescription").
 * Only the doctor of an appointment can write or read its prescription.
 */
@RestController
@RequestMapping("${api.path}prescription")
public class PrescriptionController {

    private final PrescriptionService prescriptionService;
    private final Service service;
    private final AppointmentService appointmentService;

    @Autowired
    public PrescriptionController(PrescriptionService prescriptionService,
                                  Service service,
                                  AppointmentService appointmentService) {
        this.prescriptionService = prescriptionService;
        this.service = service;
        this.appointmentService = appointmentService;
    }

    /** Saves a prescription and marks the appointment as completed. */
    @PostMapping("/{token}")
    public ResponseEntity<?> savePrescription(@Valid @RequestBody Prescription prescription,
                                              @PathVariable String token) {
        if (!isValid(token, "doctor")) {
            return unauthorized();
        }
        if (!appointmentService.isAppointmentOfDoctor(prescription.getAppointmentId(), token)) {
            return message(HttpStatus.FORBIDDEN, "You can only prescribe for your own appointments.");
        }

        ResponseEntity<Map<String, String>> result = prescriptionService.savePrescription(prescription);
        // Only complete the appointment once the prescription is actually stored.
        if (result.getStatusCode().is2xxSuccessful()) {
            appointmentService.changeStatus(prescription.getAppointmentId(), AppointmentDTO.STATUS_COMPLETED);
        }
        return result;
    }

    /** The prescription for an appointment, as {"prescription": [...]}. */
    @GetMapping("/{appointmentId}/{token}")
    public ResponseEntity<?> getPrescription(@PathVariable Long appointmentId, @PathVariable String token) {
        if (!isValid(token, "doctor")) {
            return unauthorized();
        }
        if (!appointmentService.isAppointmentOfDoctor(appointmentId, token)) {
            return message(HttpStatus.FORBIDDEN, "You can only view prescriptions for your own appointments.");
        }
        return prescriptionService.getPrescription(appointmentId);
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
