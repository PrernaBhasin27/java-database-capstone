package com.project.back_end.models;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * MongoDB document representing a prescription, stored in the "prescriptions" collection.
 */
@Document(collection = "prescriptions")
public class Prescription {

    /** MongoDB ObjectId, stored as a string. */
    @Id
    private String id;

    /** Name of the patient receiving the prescription, 3-100 characters. */
    @NotNull(message = "Patient name cannot be null")
    @Size(min = 3, max = 100, message = "Patient name must be between 3 and 100 characters")
    private String patientName;

    /** ID of the appointment where the prescription was given. */
    @NotNull(message = "Appointment ID cannot be null")
    private Long appointmentId;

    /** Prescribed medication, 3-100 characters. */
    @NotNull(message = "Medication cannot be null")
    @Size(min = 3, max = 100, message = "Medication must be between 3 and 100 characters")
    private String medication;

    /** Dosage information for the medication. */
    @NotNull(message = "Dosage cannot be null")
    private String dosage;

    /** Additional notes from the doctor, at most 200 characters. */
    @Size(max = 200, message = "Doctor notes must not exceed 200 characters")
    private String doctorNotes;

    public Prescription() {
    }

    public Prescription(String patientName, String medication, String dosage, String doctorNotes,
            Long appointmentId) {
        this.patientName = patientName;
        this.medication = medication;
        this.dosage = dosage;
        this.doctorNotes = doctorNotes;
        this.appointmentId = appointmentId;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    public Long getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(Long appointmentId) {
        this.appointmentId = appointmentId;
    }

    public String getMedication() {
        return medication;
    }

    public void setMedication(String medication) {
        this.medication = medication;
    }

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        this.dosage = dosage;
    }

    public String getDoctorNotes() {
        return doctorNotes;
    }

    public void setDoctorNotes(String doctorNotes) {
        this.doctorNotes = doctorNotes;
    }
}
