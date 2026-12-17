package com.project.back_end.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.project.back_end.models.Doctor;

/**
 * Data access for Doctor. CRUD, paging and sorting are inherited from JpaRepository.
 */
@Repository
public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    /** The doctor with this email (used for login and token validation), or null. */
    Doctor findByEmail(String email);

    /** Doctors whose name contains the given text (case-sensitive partial match). */
    @Query("SELECT d FROM Doctor d WHERE d.name LIKE CONCAT('%', :name, '%')")
    List<Doctor> findByNameLike(@Param("name") String name);

    /** Doctors whose name contains the given text, ignoring case (used by the name search). */
    @Query("SELECT d FROM Doctor d WHERE LOWER(d.name) LIKE LOWER(CONCAT('%', :name, '%'))")
    List<Doctor> findByNameContainingIgnoreCase(@Param("name") String name);

    /** Doctors whose name contains the text (case-insensitive) and whose specialty matches exactly (case-insensitive). */
    @Query("SELECT d FROM Doctor d "
         + "WHERE LOWER(d.name) LIKE LOWER(CONCAT('%', :name, '%')) "
         + "AND LOWER(d.specialty) = LOWER(:specialty)")
    List<Doctor> findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(@Param("name") String name,
                                                                      @Param("specialty") String specialty);

    /** Doctors with the given specialty, ignoring case (derived query). */
    List<Doctor> findBySpecialtyIgnoreCase(String specialty);
}
