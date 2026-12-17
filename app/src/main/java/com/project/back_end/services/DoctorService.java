package com.project.back_end.services;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Doctor;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;

/**
 * Business logic for doctors: availability, CRUD, login and filtering.
 *
 * Available times are stored as slots like "09:00-10:00". A slot is "AM" if it starts
 * before 12:00 and "PM" otherwise. Filter methods return a map with key "doctors".
 */
@org.springframework.stereotype.Service
public class DoctorService {

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final TokenService tokenService;

    public DoctorService(DoctorRepository doctorRepository,
                         AppointmentRepository appointmentRepository,
                         TokenService tokenService) {
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.tokenService = tokenService;
    }

    // ---------------------------------------------------------------------
    // Availability
    // ---------------------------------------------------------------------

    /**
     * The doctor's time slots on the given date that are not already booked.
     * A slot is booked if an appointment starts at the slot's start time.
     *
     * @return the free slots (e.g. "10:00-11:00"); empty if the doctor does not exist
     */
    @Transactional(readOnly = true)
    public List<String> getDoctorAvailability(Long doctorId, LocalDate date) {
        Doctor doctor = doctorRepository.findById(doctorId).orElse(null);
        if (doctor == null) {
            return List.of();
        }

        Set<String> bookedStarts = appointmentRepository
                .findByDoctorIdAndAppointmentTimeBetween(doctorId, date.atStartOfDay(), date.atTime(LocalTime.MAX))
                .stream()
                .map(a -> a.getAppointmentTime().toLocalTime().format(HH_MM))
                .collect(Collectors.toSet());

        return doctor.getAvailableTimes().stream()
                .filter(slot -> !bookedStarts.contains(slotStart(slot)))
                .toList();
    }

    // ---------------------------------------------------------------------
    // CRUD
    // ---------------------------------------------------------------------

    /** @return 1 if saved, -1 if a doctor with this email already exists, 0 on error */
    @Transactional
    public int saveDoctor(Doctor doctor) {
        try {
            if (doctorRepository.findByEmail(doctor.getEmail()) != null) {
                return -1;
            }
            doctorRepository.save(doctor);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Updates an existing doctor. A missing password in the request keeps the stored one.
     *
     * @return 1 if updated, -1 if the doctor does not exist, 0 on error
     */
    @Transactional
    public int updateDoctor(Doctor doctor) {
        try {
            if (doctor.getId() == null) {
                return -1;
            }
            Doctor existing = doctorRepository.findById(doctor.getId()).orElse(null);
            if (existing == null) {
                return -1;
            }
            if (doctor.getPassword() == null || doctor.getPassword().isBlank()) {
                doctor.setPassword(existing.getPassword());
            }
            doctorRepository.save(doctor);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    /** All doctors, with their available times loaded. */
    @Transactional(readOnly = true)
    public List<Doctor> getDoctors() {
        return withTimesLoaded(doctorRepository.findAll());
    }

    /**
     * Deletes a doctor and all of their appointments.
     *
     * @return 1 if deleted, -1 if the doctor does not exist, 0 on error
     */
    @Transactional
    public int deleteDoctor(long id) {
        try {
            if (!doctorRepository.existsById(id)) {
                return -1;
            }
            appointmentRepository.deleteAllByDoctorId(id);
            doctorRepository.deleteById(id);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    // ---------------------------------------------------------------------
    // Login
    // ---------------------------------------------------------------------

    /** Checks a doctor's email and password; on success returns {"token": ...}. */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, String>> validateDoctor(Login login) {
        Map<String, String> body = new HashMap<>();
        try {
            Doctor doctor = doctorRepository.findByEmail(login.getEmail());
            // Same message for unknown email and wrong password, so emails cannot be probed.
            if (doctor == null || !Objects.equals(doctor.getPassword(), login.getPassword())) {
                body.put("error", "Invalid email or password.");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
            }
            body.put("token", tokenService.generateToken(doctor.getEmail()));
            return ResponseEntity.ok(body);
        } catch (Exception e) {
            body.put("error", "Internal server error.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
        }
    }

    // ---------------------------------------------------------------------
    // Search and filters (all return {"doctors": [...]})
    // ---------------------------------------------------------------------

    /** Doctors whose name contains the text (case-insensitive). */
    @Transactional(readOnly = true)
    public Map<String, Object> findDoctorByName(String name) {
        return doctorsResult(doctorRepository.findByNameContainingIgnoreCase(name));
    }

    /** Name (partial, case-insensitive) + specialty (exact, case-insensitive) + AM/PM. */
    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorsByNameSpecilityandTime(String name, String specialty, String amOrPm) {
        List<Doctor> doctors = doctorRepository.findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(name, specialty);
        return doctorsResult(filterDoctorByTime(doctors, amOrPm));
    }

    /** Name (partial, case-insensitive) + AM/PM. */
    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorByNameAndTime(String name, String amOrPm) {
        return doctorsResult(filterDoctorByTime(doctorRepository.findByNameContainingIgnoreCase(name), amOrPm));
    }

    /** Name (partial, case-insensitive) + specialty (exact, case-insensitive). */
    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorByNameAndSpecility(String name, String specialty) {
        return doctorsResult(doctorRepository.findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(name, specialty));
    }

    /** Specialty (exact, case-insensitive) + AM/PM. */
    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorByTimeAndSpecility(String specialty, String amOrPm) {
        return doctorsResult(filterDoctorByTime(doctorRepository.findBySpecialtyIgnoreCase(specialty), amOrPm));
    }

    /** Specialty (exact, case-insensitive). */
    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorBySpecility(String specialty) {
        return doctorsResult(doctorRepository.findBySpecialtyIgnoreCase(specialty));
    }

    /** All doctors with at least one slot in the given half of the day. */
    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorsByTime(String amOrPm) {
        return doctorsResult(filterDoctorByTime(doctorRepository.findAll(), amOrPm));
    }

    /**
     * Keeps the doctors with at least one slot in the given half of the day.
     * "AM" = slot starts before 12:00, "PM" = starts at or after 12:00 (case-insensitive).
     * Any other value leaves the list unfiltered.
     */
    private List<Doctor> filterDoctorByTime(List<Doctor> doctors, String amOrPm) {
        if (amOrPm == null) {
            return doctors;
        }
        boolean wantAm;
        if ("AM".equalsIgnoreCase(amOrPm.trim())) {
            wantAm = true;
        } else if ("PM".equalsIgnoreCase(amOrPm.trim())) {
            wantAm = false;
        } else {
            return doctors;
        }

        return doctors.stream()
                .filter(d -> d.getAvailableTimes().stream().anyMatch(slot -> isAm(slot) == wantAm))
                .toList();
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    /** "09:00-10:00" -> "09:00" */
    private static String slotStart(String slot) {
        return slot.split("-")[0].trim();
    }

    private static boolean isAm(String slot) {
        try {
            return LocalTime.parse(slotStart(slot), HH_MM).isBefore(LocalTime.NOON);
        } catch (Exception e) {
            return false; // malformed slot: never counts as AM
        }
    }

    /** Touches each doctor's lazy availableTimes so they are loaded inside the transaction. */
    private static List<Doctor> withTimesLoaded(List<Doctor> doctors) {
        doctors.forEach(d -> d.getAvailableTimes().size());
        return doctors;
    }

    private static Map<String, Object> doctorsResult(List<Doctor> doctors) {
        Map<String, Object> result = new HashMap<>();
        result.put("doctors", withTimesLoaded(doctors));
        return result;
    }
}
