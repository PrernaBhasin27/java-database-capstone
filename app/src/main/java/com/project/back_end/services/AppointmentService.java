package com.project.back_end.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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
 * Business logic for booking, updating, cancelling and listing appointments.
 * The caller (AppointmentController) validates the token's role first; this service
 * additionally checks that the patient in the token owns the appointment being changed.
 */
@org.springframework.stereotype.Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final Service service;
    private final TokenService tokenService;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              Service service,
                              TokenService tokenService,
                              PatientRepository patientRepository,
                              DoctorRepository doctorRepository) {
        this.appointmentRepository = appointmentRepository;
        this.service = service;
        this.tokenService = tokenService;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
    }

    /**
     * Saves a new appointment. The controller checks doctor availability beforehand
     * with Service.validateAppointment.
     *
     * @return 1 if saved, 0 if saving failed
     */
    @Transactional
    public int bookAppointment(Appointment appointment) {
        try {
            appointmentRepository.save(appointment);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Changes the doctor and/or time of a scheduled appointment owned by the patient in the token.
     */
    @Transactional
    public ResponseEntity<Map<String, String>> updateAppointment(Appointment appointment, String token) {
        if (appointment == null || appointment.getId() == null) {
            return message(HttpStatus.BAD_REQUEST, "message", "Appointment ID is required.");
        }

        // 1. The appointment must exist.
        Appointment existing = appointmentRepository.findById(appointment.getId()).orElse(null);
        if (existing == null) {
            return message(HttpStatus.NOT_FOUND, "message", "Appointment not found.");
        }

        // 2. Only the patient who booked it may change it.
        Patient patient = patientFromToken(token);
        if (patient == null) {
            return message(HttpStatus.UNAUTHORIZED, "message", "Invalid or expired token.");
        }
        if (!Objects.equals(existing.getPatient().getId(), patient.getId())) {
            return message(HttpStatus.FORBIDDEN, "message", "You can only update your own appointments.");
        }

        // 3. Completed appointments cannot be changed.
        if (existing.getStatus() != AppointmentDTO.STATUS_SCHEDULED) {
            return message(HttpStatus.BAD_REQUEST, "message", "Only scheduled appointments can be updated.");
        }

        // 4. Resolve the requested doctor and time (keep the current ones if not given).
        Long doctorId = appointment.getDoctor() != null && appointment.getDoctor().getId() != null
                ? appointment.getDoctor().getId()
                : existing.getDoctor().getId();
        LocalDateTime newTime = appointment.getAppointmentTime() != null
                ? appointment.getAppointmentTime()
                : existing.getAppointmentTime();

        Doctor doctor = doctorRepository.findById(doctorId).orElse(null);
        if (doctor == null) {
            return message(HttpStatus.BAD_REQUEST, "message", "Invalid doctor ID.");
        }

        // 5. If the slot changed, the doctor must be free at the new time.
        boolean slotChanged = !Objects.equals(doctorId, existing.getDoctor().getId())
                || !Objects.equals(newTime, existing.getAppointmentTime());
        if (slotChanged) {
            Appointment requested = new Appointment(doctor, existing.getPatient(), newTime, existing.getStatus());
            int availability = service.validateAppointment(requested);
            if (availability == -1) {
                return message(HttpStatus.BAD_REQUEST, "message", "Invalid doctor ID.");
            }
            if (availability == 0) {
                return message(HttpStatus.CONFLICT, "error",
                        "Appointment already booked for the given time or doctor not available.");
            }
        }

        // 6. Apply the change. The patient and status always come from the stored record.
        existing.setDoctor(doctor);
        existing.setAppointmentTime(newTime);
        try {
            appointmentRepository.save(existing);
            return message(HttpStatus.OK, "message", "Appointment updated successfully.");
        } catch (Exception e) {
            return message(HttpStatus.INTERNAL_SERVER_ERROR, "message", "Failed to update appointment.");
        }
    }

    /**
     * Cancels (deletes) an appointment owned by the patient in the token.
     */
    @Transactional
    public ResponseEntity<Map<String, String>> cancelAppointment(long id, String token) {
        Appointment appointment = appointmentRepository.findById(id).orElse(null);
        if (appointment == null) {
            return message(HttpStatus.NOT_FOUND, "message", "Appointment not found.");
        }

        Patient patient = patientFromToken(token);
        if (patient == null) {
            return message(HttpStatus.UNAUTHORIZED, "message", "Invalid or expired token.");
        }
        if (!Objects.equals(appointment.getPatient().getId(), patient.getId())) {
            return message(HttpStatus.FORBIDDEN, "message", "You can only cancel your own appointments.");
        }

        try {
            appointmentRepository.delete(appointment);
            return message(HttpStatus.OK, "message", "Appointment cancelled successfully.");
        } catch (Exception e) {
            return message(HttpStatus.INTERNAL_SERVER_ERROR, "message", "Failed to cancel appointment.");
        }
    }

    /**
     * Appointments of the doctor in the token on the given date, optionally filtered
     * by a partial, case-insensitive patient name. A null, blank or "null" name means no filter.
     *
     * @return a map with key "appointments" holding a list of AppointmentDTO
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getAppointment(String patientName, LocalDate date, String token) {
        Map<String, Object> result = new HashMap<>();

        Doctor doctor = doctorRepository.findByEmail(tokenService.extractEmail(token));
        if (doctor == null) {
            result.put("appointments", List.of());
            return result;
        }

        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.atTime(LocalTime.MAX);

        boolean filterByName = patientName != null && !patientName.isBlank() && !"null".equalsIgnoreCase(patientName);
        List<Appointment> appointments = filterByName
                ? appointmentRepository.findByDoctorIdAndPatient_NameContainingIgnoreCaseAndAppointmentTimeBetween(
                        doctor.getId(), patientName.trim(), start, end)
                : appointmentRepository.findByDoctorIdAndAppointmentTimeBetween(doctor.getId(), start, end);

        result.put("appointments", appointments.stream().map(PatientService::toDTO).toList());
        return result;
    }

    /** Sets an appointment's status (0 = scheduled, 1 = completed). */
    @Transactional
    public void changeStatus(long appointmentId, int status) {
        appointmentRepository.updateStatus(status, appointmentId);
    }

    /**
     * True if the appointment exists and belongs to the doctor identified by the token.
     * Used to stop doctors reading or writing prescriptions for other doctors' appointments.
     */
    @Transactional(readOnly = true)
    public boolean isAppointmentOfDoctor(Long appointmentId, String token) {
        try {
            Doctor doctor = doctorRepository.findByEmail(tokenService.extractEmail(token));
            if (doctor == null || appointmentId == null) {
                return false;
            }
            return appointmentRepository.findById(appointmentId)
                    .map(a -> Objects.equals(a.getDoctor().getId(), doctor.getId()))
                    .orElse(false);
        } catch (Exception e) {
            return false;
        }
    }

    // ----- helpers -----

    /** The patient identified by the token's email, or null if the token or patient is invalid. */
    public Patient patientFromToken(String token) {
        try {
            return patientRepository.findByEmail(tokenService.extractEmail(token));
        } catch (Exception e) {
            return null;
        }
    }

    private static ResponseEntity<Map<String, String>> message(HttpStatus status, String key, String text) {
        Map<String, String> body = new HashMap<>();
        body.put(key, text);
        return ResponseEntity.status(status).body(body);
    }
}
