package com.project.back_end.services;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;

/**
 * Business logic for patients and their appointments.
 * Appointments are returned as AppointmentDTOs so entity internals are not exposed.
 * "future" = scheduled (status 0), "past" = completed (status 1).
 */
@org.springframework.stereotype.Service
public class PatientService {

    private static final Logger log = LoggerFactory.getLogger(PatientService.class);

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final TokenService tokenService;

    public PatientService(PatientRepository patientRepository,
                          AppointmentRepository appointmentRepository,
                          DoctorRepository doctorRepository,
                          TokenService tokenService) {
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.tokenService = tokenService;
    }

    /** @return 1 if saved, 0 on error */
    @Transactional
    public int createPatient(Patient patient) {
        try {
            patientRepository.save(patient);
            return 1;
        } catch (Exception e) {
            log.error("Error creating patient", e);
            return 0;
        }
    }

    /**
     * A patient's appointments.
     * - user "patient": only the patient in the token may read their own appointments.
     * - user "doctor": the doctor in the token sees only this patient's appointments with them.
     */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getPatientAppointment(Long patientId, String token, String user) {
        try {
            String identifier = tokenService.extractEmail(token);
            List<Appointment> appointments = appointmentRepository.findByPatientId(patientId);

            if ("patient".equals(user)) {
                Patient patient = patientRepository.findByEmail(identifier);
                if (patient == null || !Objects.equals(patient.getId(), patientId)) {
                    return error(HttpStatus.UNAUTHORIZED, "You can only view your own appointments.");
                }
            } else if ("doctor".equals(user)) {
                Doctor doctor = doctorRepository.findByEmail(identifier);
                if (doctor == null) {
                    return error(HttpStatus.UNAUTHORIZED, "Invalid doctor token.");
                }
                appointments = appointments.stream()
                        .filter(a -> Objects.equals(a.getDoctor().getId(), doctor.getId()))
                        .toList();
            } else {
                return error(HttpStatus.BAD_REQUEST, "Unknown user type.");
            }

            return appointmentsResult(appointments);
        } catch (Exception e) {
            log.error("Error fetching appointments for patient {}", patientId, e);
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error.");
        }
    }

    /** A patient's appointments by condition: "past" (completed) or "future" (scheduled). */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> filterByCondition(String condition, Long patientId) {
        Integer status = statusFor(condition);
        if (status == null) {
            return error(HttpStatus.BAD_REQUEST, "Invalid condition. Use 'past' or 'future'.");
        }
        try {
            return appointmentsResult(
                    appointmentRepository.findByPatient_IdAndStatusOrderByAppointmentTimeAsc(patientId, status));
        } catch (Exception e) {
            log.error("Error filtering appointments by condition", e);
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error.");
        }
    }

    /** A patient's appointments whose doctor name contains the text (case-insensitive). */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> filterByDoctor(String doctorName, Long patientId) {
        try {
            return appointmentsResult(appointmentRepository.filterByDoctorNameAndPatientId(doctorName, patientId));
        } catch (Exception e) {
            log.error("Error filtering appointments by doctor", e);
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error.");
        }
    }

    /** A patient's appointments by doctor name and condition ("past" / "future"). */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> filterByDoctorAndCondition(String condition, String doctorName,
                                                                          long patientId) {
        Integer status = statusFor(condition);
        if (status == null) {
            return error(HttpStatus.BAD_REQUEST, "Invalid condition. Use 'past' or 'future'.");
        }
        try {
            return appointmentsResult(
                    appointmentRepository.filterByDoctorNameAndPatientIdAndStatus(doctorName, patientId, status));
        } catch (Exception e) {
            log.error("Error filtering appointments by doctor and condition", e);
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error.");
        }
    }

    /** The patient identified by the token, as {"patient": {...}} (password is never serialized). */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getPatientDetails(String token) {
        try {
            Patient patient = patientRepository.findByEmail(tokenService.extractEmail(token));
            if (patient == null) {
                return error(HttpStatus.NOT_FOUND, "Patient not found.");
            }
            Map<String, Object> body = new HashMap<>();
            body.put("patient", patient);
            return ResponseEntity.ok(body);
        } catch (Exception e) {
            log.error("Error fetching patient details", e);
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error.");
        }
    }

    // ----- helpers -----

    /** "future" -> 0, "past" -> 1, anything else -> null. */
    private static Integer statusFor(String condition) {
        if ("future".equalsIgnoreCase(condition)) {
            return AppointmentDTO.STATUS_SCHEDULED;
        }
        if ("past".equalsIgnoreCase(condition)) {
            return AppointmentDTO.STATUS_COMPLETED;
        }
        return null;
    }

    private static ResponseEntity<Map<String, Object>> appointmentsResult(List<Appointment> appointments) {
        Map<String, Object> body = new HashMap<>();
        body.put("appointments", appointments.stream().map(PatientService::toDTO).toList());
        return ResponseEntity.ok(body);
    }

    static AppointmentDTO toDTO(Appointment a) {
        Doctor d = a.getDoctor();
        Patient p = a.getPatient();
        return new AppointmentDTO(
                a.getId(),
                d.getId(), d.getName(),
                p.getId(), p.getName(), p.getEmail(), p.getPhone(), p.getAddress(),
                a.getAppointmentTime(),
                a.getStatus());
    }

    private static ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        Map<String, Object> body = new HashMap<>();
        body.put("error", message);
        return ResponseEntity.status(status).body(body);
    }
}
