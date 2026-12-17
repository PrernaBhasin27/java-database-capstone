package com.project.back_end.repo;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.project.back_end.models.Appointment;

/**
 * Data access for Appointment. CRUD, paging and sorting are inherited from JpaRepository.
 * Name filters use LOWER + CONCAT('%', :x, '%') for partial, case-insensitive matches.
 */
@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    /**
     * A doctor's appointments in a time range (e.g. one day), with the doctor's
     * available times fetched in the same query to avoid lazy loading.
     */
    @Query("SELECT DISTINCT a FROM Appointment a "
         + "LEFT JOIN FETCH a.doctor d "
         + "LEFT JOIN FETCH d.availableTimes "
         + "WHERE d.id = :doctorId "
         + "AND a.appointmentTime BETWEEN :start AND :end")
    List<Appointment> findByDoctorIdAndAppointmentTimeBetween(@Param("doctorId") Long doctorId,
                                                              @Param("start") LocalDateTime start,
                                                              @Param("end") LocalDateTime end);

    /**
     * A doctor's appointments in a time range whose patient name contains the given text
     * (case-insensitive), with doctor and patient fetched in the same query.
     */
    @Query("SELECT a FROM Appointment a "
         + "LEFT JOIN FETCH a.doctor d "
         + "LEFT JOIN FETCH a.patient p "
         + "WHERE d.id = :doctorId "
         + "AND LOWER(p.name) LIKE LOWER(CONCAT('%', :patientName, '%')) "
         + "AND a.appointmentTime BETWEEN :start AND :end")
    List<Appointment> findByDoctorIdAndPatient_NameContainingIgnoreCaseAndAppointmentTimeBetween(
            @Param("doctorId") Long doctorId,
            @Param("patientName") String patientName,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    /** Deletes every appointment of a doctor (used before deleting the doctor). */
    @Modifying
    @Transactional
    @Query("DELETE FROM Appointment a WHERE a.doctor.id = :doctorId")
    void deleteAllByDoctorId(@Param("doctorId") Long doctorId);

    /** All appointments of a patient (derived query on patient.id). */
    List<Appointment> findByPatientId(Long patientId);

    /** A patient's appointments with the given status, earliest first (derived query). */
    List<Appointment> findByPatient_IdAndStatusOrderByAppointmentTimeAsc(Long patientId, int status);

    /** A patient's appointments whose doctor name contains the given text (case-insensitive). */
    @Query("SELECT a FROM Appointment a "
         + "LEFT JOIN FETCH a.doctor d "
         + "WHERE LOWER(d.name) LIKE LOWER(CONCAT('%', :doctorName, '%')) "
         + "AND a.patient.id = :patientId")
    List<Appointment> filterByDoctorNameAndPatientId(@Param("doctorName") String doctorName,
                                                     @Param("patientId") Long patientId);

    /** As above, limited to one status (0 = scheduled, 1 = completed). */
    @Query("SELECT a FROM Appointment a "
         + "LEFT JOIN FETCH a.doctor d "
         + "WHERE LOWER(d.name) LIKE LOWER(CONCAT('%', :doctorName, '%')) "
         + "AND a.patient.id = :patientId "
         + "AND a.status = :status")
    List<Appointment> filterByDoctorNameAndPatientIdAndStatus(@Param("doctorName") String doctorName,
                                                              @Param("patientId") Long patientId,
                                                              @Param("status") int status);

    /** Sets the status of one appointment. */
    @Modifying
    @Transactional
    @Query("UPDATE Appointment a SET a.status = :status WHERE a.id = :id")
    void updateStatus(@Param("status") int status, @Param("id") long id);
}
