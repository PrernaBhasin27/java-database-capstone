// patientServices.js
// All patient-related API calls. UI code imports these instead of calling fetch() directly.
import { API_BASE_URL } from "../config/config.js";

// PatientController is mapped to "${api.path}patient" (api.path = "/").
const PATIENT_API = API_BASE_URL + "/patient";

// Encodes one URL path segment; missing values become "null", which the backend treats as "no filter".
const segment = (value) => encodeURIComponent(value ?? "null");

// Register a new patient.
// Returns { success, message }.
export async function patientSignup(data) {
  try {
    // Step 1: send the signup details as JSON
    const response = await fetch(PATIENT_API, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(data),
    });

    // Step 2: read the server's message
    const result = await response.json();

    // Step 3: report success or the server's error
    if (!response.ok) {
      throw new Error(result.message || "Signup failed.");
    }
    return { success: true, message: result.message };
  } catch (error) {
    console.error("Error :: patientSignup ::", error);
    return { success: false, message: error.message };
  }
}

// Log a patient in.
// Returns { success, message, token }; token is set only on success.
export async function patientLogin(data) {
  try {
    // Step 1: send the credentials as JSON
    const response = await fetch(`${PATIENT_API}/login`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(data),
    });

    // Step 2: read the response body (may be empty on some error responses)
    const result = await response.json().catch(() => ({}));

    // Step 3: return the token on success, or the server's error message
    if (!response.ok) {
      return { success: false, message: result.message || "Invalid credentials!" };
    }
    return { success: true, message: result.message || "Login successful.", token: result.token };
  } catch (error) {
    console.error("Error :: patientLogin ::", error);
    return { success: false, message: "Could not reach the server. Please try again later." };
  }
}

// Fetch the logged-in patient's details (id, name, etc.), used when booking appointments.
// Returns the patient object, or null on failure.
export async function getPatientData(token) {
  try {
    // Step 1: request the patient identified by the token
    const response = await fetch(`${PATIENT_API}/${segment(token)}`);

    // Step 2: return the patient if the request succeeded
    const data = await response.json();
    return response.ok ? data.patient : null;
  } catch (error) {
    console.error("Error :: getPatientData ::", error);
    return null;
  }
}

// Fetch a patient's appointments.
// The same endpoint serves the patient's own view and the doctor's patient record: `user` is "patient" or "doctor".
// Returns an array of appointments, or null on failure.
export async function getPatientAppointments(id, token, user) {
  try {
    // Step 1: request appointments for this patient, as this user type
    const response = await fetch(`${PATIENT_API}/${segment(id)}/${segment(user)}/${segment(token)}`);

    // Step 2: return the appointments if the request succeeded
    const data = await response.json();
    return response.ok ? data.appointments : null;
  } catch (error) {
    console.error("Error :: getPatientAppointments ::", error);
    return null;
  }
}

// Filter the patient's appointments by condition (e.g. "past" / "future") and doctor name.
// Returns { appointments: [...] } (empty list on failure).
export async function filterAppointments(condition, name, token) {
  try {
    // Step 1: request the filtered list
    const response = await fetch(
      `${PATIENT_API}/filter/${segment(condition)}/${segment(name)}/${segment(token)}`,
      { method: "GET", headers: { "Content-Type": "application/json" } }
    );

    // Step 2: return the data if the request succeeded
    if (response.ok) {
      return await response.json();
    }

    console.error("Failed to filter appointments:", response.status, response.statusText);
    return { appointments: [] };
  } catch (error) {
    console.error("Error :: filterAppointments ::", error);
    alert("Something went wrong while filtering appointments.");
    return { appointments: [] };
  }
}
