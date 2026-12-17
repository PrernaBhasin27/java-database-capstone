package com.project.back_end.services;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Admin;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;

/**
 * Shared logic used by several controllers: token checks, admin and patient login,
 * doctor filtering, appointment slot validation and patient filtering.
 *
 * (Named "Service" by the project; the Spring annotation is therefore fully qualified.)
 */
@org.springframework.stereotype.Service
public class Service {

    private static final Logger log = LoggerFactory.getLogger(Service.class);
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private final TokenService tokenService;
    private final AdminRepository adminRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final DoctorService doctorService;
    private final PatientService patientService;

    public Service(TokenService tokenService,
                   AdminRepository adminRepository,
                   DoctorRepository doctorRepository,
                   PatientRepository patientRepository,
                   DoctorService doctorService,
                   PatientService patientService) {
        this.tokenService = tokenService;
        this.adminRepository = adminRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.doctorService = doctorService;
        this.patientService = patientService;
    }

    /**
     * Checks that the token is valid for the given role.
     *
     * @return 200 with an empty body if valid; 401 with {"error": ...} otherwise
     */
    public ResponseEntity<Map<String, String>> validateToken(String token, String user) {
        Map<String, String> body = new HashMap<>();
        if (!tokenService.validateToken(token, user)) {
            body.put("error", "Invalid or expired token.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
        }
        return ResponseEntity.ok(body);
    }

    /** Admin login: on success returns {"token": ...} (subject = username). */
    public ResponseEntity<Map<String, String>> validateAdmin(Admin receivedAdmin) {
        Map<String, String> body = new HashMap<>();
        try {
            Admin admin = adminRepository.findByUsername(receivedAdmin.getUsername());
            // Same message for unknown user and wrong password, so usernames cannot be probed.
            if (admin == null || !Objects.equals(admin.getPassword(), receivedAdmin.getPassword())) {
                body.put("error", "Invalid username or password.");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
            }
            body.put("token", tokenService.generateToken(admin.getUsername()));
            return ResponseEntity.ok(body);
        } catch (Exception e) {
            log.error("Error during admin login", e);
            body.put("error", "Internal server error.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
        }
    }

    /**
     * Filters doctors by any combination of name, specialty and time ("AM"/"PM").
     * Null, blank or the string "null" means "not filtered". Returns {"doctors": [...]}.
     */
    public Map<String, Object> filterDoctor(String name, String specialty, String time) {
        String n = clean(name);
        String s = clean(specialty);
        String t = clean(time);

        if (n != null && s != null && t != null) return doctorService.filterDoctorsByNameSpecilityandTime(n, s, t);
        if (n != null && s != null)              return doctorService.filterDoctorByNameAndSpecility(n, s);
        if (n != null && t != null)              return doctorService.filterDoctorByNameAndTime(n, t);
        if (s != null && t != null)              return doctorService.filterDoctorByTimeAndSpecility(s, t);
        if (n != null)                           return doctorService.findDoctorByName(n);
        if (s != null)                           return doctorService.filterDoctorBySpecility(s);
        if (t != null)                           return doctorService.filterDoctorsByTime(t);

        Map<String, Object> all = new HashMap<>();
        all.put("doctors", doctorService.getDoctors());
        return all;
    }

    /**
     * Checks that the requested slot is free for the doctor on that date.
     *
     * @return 1 if the time matches a free slot, 0 if not available, -1 if the doctor does not exist
     */
    public int validateAppointment(Appointment appointment) {
        if (appointment.getDoctor() == null || appointment.getDoctor().getId() == null
                || !doctorRepository.existsById(appointment.getDoctor().getId())) {
            return -1;
        }
        if (appointment.getAppointmentTime() == null) {
            return 0;
        }

        List<String> freeSlots = doctorService.getDoctorAvailability(
                appointment.getDoctor().getId(), appointment.getAppointmentTime().toLocalDate());
        String requestedStart = appointment.getAppointmentTime().toLocalTime().format(HH_MM);

        boolean available = freeSlots.stream()
                .anyMatch(slot -> slot.split("-")[0].trim().equals(requestedStart));
        return available ? 1 : 0;
    }

    /** True if no existing patient has this email or phone (i.e. the patient may register). */
    public boolean validatePatient(Patient patient) {
        return patientRepository.findFirstByEmailOrPhone(patient.getEmail(), patient.getPhone()) == null;
    }

    /** Patient login: on success returns {"token": ...} (subject = email). */
    public ResponseEntity<Map<String, String>> validatePatientLogin(Login login) {
        Map<String, String> body = new HashMap<>();
        try {
            Patient patient = patientRepository.findByEmail(login.getEmail());
            if (patient == null || !Objects.equals(patient.getPassword(), login.getPassword())) {
                body.put("error", "Invalid email or password.");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
            }
            body.put("token", tokenService.generateToken(patient.getEmail()));
            return ResponseEntity.ok(body);
        } catch (Exception e) {
            log.error("Error during patient login", e);
            body.put("error", "Internal server error.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
        }
    }

    /**
     * Filters the token's patient's appointments by condition ("past"/"future") and/or doctor name.
     * Null, blank or "null" means "not filtered". Returns {"appointments": [...]}.
     */
    public ResponseEntity<Map<String, Object>> filterPatient(String condition, String name, String token) {
        Patient patient;
        try {
            patient = patientRepository.findByEmail(tokenService.extractEmail(token));
        } catch (Exception e) {
            patient = null;
        }
        if (patient == null) {
            Map<String, Object> body = new HashMap<>();
            body.put("error", "Invalid or expired token.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
        }

        String c = clean(condition);
        String n = clean(name);

        if (c != null && n != null) return patientService.filterByDoctorAndCondition(c, n, patient.getId());
        if (c != null)              return patientService.filterByCondition(c, patient.getId());
        if (n != null)              return patientService.filterByDoctor(n, patient.getId());
        return patientService.getPatientAppointment(patient.getId(), token, "patient");
    }

    /** Null for null, blank or the literal "null" (what the frontend sends for "no filter"). */
    private static String clean(String value) {
        if (value == null || value.isBlank() || "null".equalsIgnoreCase(value.trim())) {
            return null;
        }
        return value.trim();
    }
}
