package com.project.back_end.services;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.project.back_end.models.Prescription;
import com.project.back_end.repo.PrescriptionRepository;

/**
 * Business logic for prescriptions (stored in MongoDB). One prescription per appointment.
 */
@org.springframework.stereotype.Service
public class PrescriptionService {

    private static final Logger log = LoggerFactory.getLogger(PrescriptionService.class);

    private final PrescriptionRepository prescriptionRepository;

    public PrescriptionService(PrescriptionRepository prescriptionRepository) {
        this.prescriptionRepository = prescriptionRepository;
    }

    /**
     * Saves a prescription unless the appointment already has one.
     *
     * @return 201 on success, 400 if one already exists, 500 on error
     */
    public ResponseEntity<Map<String, String>> savePrescription(Prescription prescription) {
        Map<String, String> body = new HashMap<>();
        try {
            if (!prescriptionRepository.findByAppointmentId(prescription.getAppointmentId()).isEmpty()) {
                body.put("message", "A prescription already exists for this appointment.");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
            }
            prescriptionRepository.save(prescription);
            body.put("message", "Prescription saved.");
            return ResponseEntity.status(HttpStatus.CREATED).body(body);
        } catch (Exception e) {
            log.error("Error saving prescription for appointment {}", prescription.getAppointmentId(), e);
            body.put("message", "Internal server error while saving the prescription.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
        }
    }

    /**
     * The prescription(s) for an appointment, as {"prescription": [...]}.
     * An appointment without a prescription returns 200 with an empty list and a message,
     * which is what addPrescription.js expects.
     */
    public ResponseEntity<Map<String, Object>> getPrescription(Long appointmentId) {
        Map<String, Object> body = new HashMap<>();
        try {
            List<Prescription> prescriptions = prescriptionRepository.findByAppointmentId(appointmentId);
            body.put("prescription", prescriptions);
            if (prescriptions.isEmpty()) {
                body.put("message", "No prescription found for this appointment.");
            }
            return ResponseEntity.ok(body);
        } catch (Exception e) {
            log.error("Error fetching prescription for appointment {}", appointmentId, e);
            body.put("error", "Internal server error while fetching the prescription.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
        }
    }
}
