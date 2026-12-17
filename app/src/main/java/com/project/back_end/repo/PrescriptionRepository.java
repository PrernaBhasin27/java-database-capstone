package com.project.back_end.repo;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.project.back_end.models.Prescription;

/**
 * Data access for Prescription, which is stored in MongoDB (not MySQL),
 * so this extends MongoRepository with a String id (the document's ObjectId).
 */
@Repository
public interface PrescriptionRepository extends MongoRepository<Prescription, String> {

    /** All prescriptions written for an appointment (derived query). */
    List<Prescription> findByAppointmentId(Long appointmentId);
}
