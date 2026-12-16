// doctorDashboard.js
// Doctor dashboard: lists the doctor's appointments for a date, with search by patient name.
import { getAllAppointments } from "./services/appointmentRecordService.js";
import { createPatientRow } from "./components/patientRows.js";

const COLUMN_COUNT = 5; // Patient ID, Name, Phone, Email, Prescription

const tableBody = document.getElementById("patientTableBody");
const token = localStorage.getItem("token");
let selectedDate = todayAsString();
let patientName = "null"; // the backend expects the string "null" for "no name filter"

// Today's date in the browser's local time zone, as YYYY-MM-DD.
// (toISOString() would use UTC and can be off by a day.)
function todayAsString() {
  const now = new Date();
  const month = String(now.getMonth() + 1).padStart(2, "0");
  const day = String(now.getDate()).padStart(2, "0");
  return `${now.getFullYear()}-${month}-${day}`;
}

// Show a single full-width message row in the table.
function showMessageRow(message) {
  tableBody.innerHTML = "";
  const row = document.createElement("tr");
  const cell = document.createElement("td");
  cell.colSpan = COLUMN_COUNT;
  cell.className = "noPatientRecord";
  cell.textContent = message;
  row.appendChild(cell);
  tableBody.appendChild(row);
}

// The backend may return appointment entities (appointment.patient.*)
// or AppointmentDTOs (appointment.patientId, patientName, ...). Accept both.
function toPatient(appointment) {
  const p = appointment.patient ?? {};
  return {
    id: p.id ?? appointment.patientId,
    name: p.name ?? appointment.patientName,
    phone: p.phone ?? appointment.patientPhone,
    email: p.email ?? appointment.patientEmail,
  };
}

// Fetch and display appointments for selectedDate, filtered by patientName.
async function loadAppointments() {
  if (!tableBody) return;

  if (!token) {
    showMessageRow("Session expired. Please log in again.");
    return;
  }

  try {
    // Step 1: fetch appointments (the token authenticates the doctor)
    const data = await getAllAppointments(selectedDate, patientName, token);
    const appointments = data?.appointments ?? [];

    // Step 2-3: nothing to show
    if (appointments.length === 0) {
      const isToday = selectedDate === todayAsString();
      showMessageRow(isToday ? "No Appointments found for today." : `No Appointments found for ${selectedDate}.`);
      return;
    }

    // Step 4: one row per appointment
    tableBody.innerHTML = "";
    appointments.forEach((appointment) => {
      const doctorId = appointment.doctor?.id ?? appointment.doctorId;
      const row = createPatientRow(toPatient(appointment), appointment.id, doctorId);
      tableBody.appendChild(row);
    });
  } catch (error) {
    // Step 5: API or network failure
    console.error("Error loading appointments:", error);
    showMessageRow("Error loading appointments. Try again later.");
  }
}

// ----- Event listeners -----

// Search by patient name on each keystroke.
document.getElementById("searchBar")?.addEventListener("input", (event) => {
  const value = event.target.value.trim();
  patientName = value.length > 0 ? value : "null";
  loadAppointments();
});

// "Today's Appointments" resets the date to today.
document.getElementById("todayButton")?.addEventListener("click", () => {
  selectedDate = todayAsString();
  const datePicker = document.getElementById("datePicker");
  if (datePicker) datePicker.value = selectedDate;
  loadAppointments();
});

// Picking a date loads that day's appointments.
document.getElementById("datePicker")?.addEventListener("change", (event) => {
  selectedDate = event.target.value || todayAsString();
  loadAppointments();
});

// Initial load: show today's appointments.
// (renderContent() is already called by <body onload> in doctorDashboard.html.)
document.addEventListener("DOMContentLoaded", () => {
  const datePicker = document.getElementById("datePicker");
  if (datePicker) datePicker.value = selectedDate;
  loadAppointments();
});
