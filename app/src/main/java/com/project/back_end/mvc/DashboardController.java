package com.project.back_end.mvc;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.project.back_end.services.Service;

/**
 * MVC controller that serves the admin and doctor dashboard views (Thymeleaf templates).
 * Each dashboard is only rendered if the token in the URL is valid for that role;
 * otherwise the user is redirected to the role selection page.
 */
@Controller
public class DashboardController {

    private final Service service;

    @Autowired
    public DashboardController(Service service) {
        this.service = service;
    }

    /** Renders templates/admin/adminDashboard.html for a valid admin token. */
    @GetMapping("/adminDashboard/{token}")
    public String adminDashboard(@PathVariable String token) {
        return isValidToken(token, "admin") ? "admin/adminDashboard" : "redirect:/";
    }

    /** Renders templates/doctor/doctorDashboard.html for a valid doctor token. */
    @GetMapping("/doctorDashboard/{token}")
    public String doctorDashboard(@PathVariable String token) {
        return isValidToken(token, "doctor") ? "doctor/doctorDashboard" : "redirect:/";
    }

    /**
     * Service.validateToken returns an empty body when the token is valid for the role,
     * and a body containing an error message when it is not.
     */
    private boolean isValidToken(String token, String role) {
        ResponseEntity<Map<String, String>> response = service.validateToken(token, role);
        Map<String, String> errors = response.getBody();
        return response.getStatusCode().is2xxSuccessful() && (errors == null || errors.isEmpty());
    }
}
