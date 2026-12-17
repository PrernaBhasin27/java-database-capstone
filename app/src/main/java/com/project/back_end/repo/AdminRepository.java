package com.project.back_end.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.project.back_end.models.Admin;

/**
 * Data access for Admin. CRUD, paging and sorting are inherited from JpaRepository;
 * Spring Data generates the implementation at runtime.
 */
@Repository
public interface AdminRepository extends JpaRepository<Admin, Long> {

    /**
     * Finds the admin with the given username (used for admin login and token validation).
     *
     * @return the matching Admin, or null if none exists
     */
    Admin findByUsername(String username);
}
