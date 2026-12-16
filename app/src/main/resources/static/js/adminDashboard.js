// adminDashboard.js
// Admin dashboard: lists doctors, filters them, and adds new doctors through a modal.
import { openModal } from "./components/modals.js";
import { createDoctorCard } from "./components/doctorCard.js";
import { getDoctors, filterDoctors, saveDoctor } from "./services/doctorServices.js";

// The "Add Doctor" button is rendered and wired up by components/header.js.
// Exposing openModal lets header.js open the modal directly instead of importing it again.
window.openModal = openModal;

// Load all doctors once the page is ready.
document.addEventListener("DOMContentLoaded", () => {
  loadDoctorCards();

  // Re-filter whenever the search text or a dropdown changes.
  document.getElementById("searchBar")?.addEventListener("input", filterDoctorsOnChange);
  document.getElementById("filterTime")?.addEventListener("change", filterDoctorsOnChange);
  document.getElementById("filterSpecialty")?.addEventListener("change", filterDoctorsOnChange);
});

// Fetch all doctors and show them as cards.
async function loadDoctorCards() {
  try {
    const doctors = await getDoctors();
    renderDoctorCards(doctors);
  } catch (error) {
    console.error("Failed to load doctors:", error);
  }
}

// Filter doctors by name, time and specialty; empty inputs mean "no filter".
async function filterDoctorsOnChange() {
  const name = document.getElementById("searchBar").value.trim() || null;
  const time = document.getElementById("filterTime").value || null;
  const specialty = document.getElementById("filterSpecialty").value || null;

  try {
    const { doctors } = await filterDoctors(name, time, specialty);

    if (doctors.length > 0) {
      renderDoctorCards(doctors);
    } else {
      document.getElementById("content").innerHTML =
        "<p class=\"noPatientRecord\">No doctors found with the given filters.</p>";
    }
  } catch (error) {
    console.error("Failed to filter doctors:", error);
    alert("An error occurred while filtering doctors.");
  }
}

// Replace the content area with a card for each doctor.
function renderDoctorCards(doctors) {
  const contentDiv = document.getElementById("content");
  contentDiv.innerHTML = "";
  doctors.forEach((doctor) => contentDiv.appendChild(createDoctorCard(doctor)));
}

// Called by the "Save" button in the Add Doctor modal (see modals.js).
window.adminAddDoctor = async function () {
  // Step 1: collect the form values
  const name = document.getElementById("doctorName").value.trim();
  const specialty = document.getElementById("specialization").value;
  const email = document.getElementById("doctorEmail").value.trim();
  const password = document.getElementById("doctorPassword").value;
  const phone = document.getElementById("doctorPhone").value.trim();
  const availableTimes = Array.from(
    document.querySelectorAll('input[name="availability"]:checked')
  ).map((checkbox) => checkbox.value);

  // Step 2: the admin must be logged in
  const token = localStorage.getItem("token");
  if (!token) {
    alert("Session expired. Please log in again.");
    window.location.href = "/";
    return;
  }

  // Step 3: build the doctor object (field names match the Doctor model)
  const doctor = { name, specialty, email, password, phone, availableTimes };

  // Step 4: save it and report the result
  try {
    const { success, message } = await saveDoctor(doctor, token);
    if (success) {
      alert(message || "Doctor added successfully.");
      document.getElementById("modal").style.display = "none";
      window.location.reload();
    } else {
      alert(message || "Failed to add doctor.");
    }
  } catch (error) {
    console.error("Failed to add doctor:", error);
    alert("An error occurred while adding the doctor.");
  }
};
