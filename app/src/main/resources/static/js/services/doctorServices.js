// doctorServices.js
import { API_BASE_URL } from "../config/config.js";

// DoctorController is mapped to "${api.path}doctor", and api.path is "/".
const DOCTOR_API = API_BASE_URL + "/doctor";

// Fetch all doctors. Returns an array (empty on failure).
export async function getDoctors() {
  try {
    const response = await fetch(DOCTOR_API);
    const data = await response.json();
    return data.doctors ?? [];
  } catch (error) {
    console.error("Error fetching doctors:", error);
    return [];
  }
}

// Delete a doctor (admin only). Returns { success, message }.
export async function deleteDoctor(id, token) {
  try {
    const response = await fetch(
      `${DOCTOR_API}/${encodeURIComponent(id)}/${encodeURIComponent(token)}`,
      { method: "DELETE" }
    );
    const data = await response.json();
    return { success: response.ok, message: data.message };
  } catch (error) {
    console.error("Error deleting doctor:", error);
    return { success: false, message: "An error occurred while deleting the doctor." };
  }
}

// Create a new doctor (admin only). Returns { success, message }.
export async function saveDoctor(doctor, token) {
  try {
    const response = await fetch(`${DOCTOR_API}/${encodeURIComponent(token)}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(doctor),
    });
    const data = await response.json();
    return { success: response.ok, message: data.message };
  } catch (error) {
    console.error("Error saving doctor:", error);
    return { success: false, message: "An error occurred while saving the doctor." };
  }
}

// Filter doctors by name, time (AM/PM) and specialty.
// Missing values are sent as the string "null", which the backend treats as "no filter".
// Returns { doctors: [...] } (empty list on failure).
export async function filterDoctors(name, time, specialty) {
  const segment = (value) => encodeURIComponent(value ?? "null");

  try {
    const response = await fetch(
      `${DOCTOR_API}/filter/${segment(name)}/${segment(time)}/${segment(specialty)}`,
      { method: "GET", headers: { "Content-Type": "application/json" } }
    );

    if (response.ok) {
      const data = await response.json();
      return { doctors: data.doctors ?? [] };
    }

    console.error("Failed to filter doctors:", response.status, response.statusText);
    return { doctors: [] };
  } catch (error) {
    console.error("Error filtering doctors:", error);
    alert("Something went wrong while filtering doctors.");
    return { doctors: [] };
  }
}
