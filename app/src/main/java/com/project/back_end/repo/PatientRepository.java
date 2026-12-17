package com.project.back_end.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.project.back_end.models.Patient;

/**
 * Data access for Patient. CRUD, paging and sorting are inherited from JpaRepository.
 */
@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {

    /** The patient with this email (used for login and token validation), or null. */
    Patient findByEmail(String email);

    /**
     * A patient with this email or this phone number (used to block duplicate sign-ups), or null.
     * "First" makes it safe when the email and the phone match two different patients.
     */
    Patient findFirstByEmailOrPhone(String email, String phone);
}
