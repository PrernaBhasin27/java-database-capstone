// patientDashboard.js
// Patient dashboard (not logged in): browse and filter doctors, sign up or log in.
import { openModal } from "./components/modals.js";
import { createDoctorCard } from "./components/doctorCard.js";
import { getDoctors, filterDoctors } from "./services/doctorServices.js";
import { patientSignup, patientLogin } from "./services/patientServices.js";

// The Login / Sign Up buttons (#patientLogin, #patientSignup) are rendered and wired up
// by components/header.js. Exposing openModal lets header.js open the modals directly.
window.openModal = openModal;

const contentDiv = document.getElementById("content");

document.addEventListener("DOMContentLoaded", () => {
  loadDoctorCards();

  // Re-filter whenever the search text or a dropdown changes.
  document.getElementById("searchBar")?.addEventListener("input", filterDoctorsOnChange);
  document.getElementById("filterTime")?.addEventListener("change", filterDoctorsOnChange);
  document.getElementById("filterSpecialty")?.addEventListener("change", filterDoctorsOnChange);
});

// Show a text-only message in the content area.
function showMessage(message) {
  contentDiv.innerHTML = "";
  const p = document.createElement("p");
  p.className = "noPatientRecord";
  p.textContent = message;
  contentDiv.appendChild(p);
}

// Replace the content area with a card for each doctor.
function renderDoctorCards(doctors) {
  contentDiv.innerHTML = "";
  doctors.forEach((doctor) => contentDiv.appendChild(createDoctorCard(doctor)));
}

// Fetch all doctors and show them as cards.
async function loadDoctorCards() {
  try {
    const doctors = await getDoctors();
    if (doctors.length === 0) {
      showMessage("No doctors are available right now. Please check back later.");
      return;
    }
    renderDoctorCards(doctors);
  } catch (error) {
    console.error("Failed to load doctors:", error);
    showMessage("Could not load doctors. Please try again later.");
  }
}

// Filter doctors by name, time and specialty; empty inputs mean "no filter".
async function filterDoctorsOnChange() {
  const name = document.getElementById("searchBar").value.trim() || null;
  const time = document.getElementById("filterTime").value || null;
  const specialty = document.getElementById("filterSpecialty").value || null;

  try {
    const { doctors } = await filterDoctors(name, time, specialty);
    if (doctors.length === 0) {
      showMessage("No doctors found with the given filters.");
      return;
    }
    renderDoctorCards(doctors);
  } catch (error) {
    console.error("Failed to filter doctors:", error);
    showMessage("Could not filter doctors. Please try again later.");
  }
}

// Called by the "Signup" button in the patient signup modal (see modals.js).
window.signupPatient = async function () {
  try {
    const data = {
      name: document.getElementById("name").value.trim(),
      email: document.getElementById("email").value.trim(),
      password: document.getElementById("password").value,
      phone: document.getElementById("phone").value.trim(),
      address: document.getElementById("address").value.trim(),
    };

    const { success, message } = await patientSignup(data);
    if (success) {
      alert(message || "Signup successful. Please log in.");
      document.getElementById("modal").style.display = "none";
      window.location.reload();
    } else {
      alert("❌ " + (message || "Signup failed."));
    }
  } catch (error) {
    console.error("Error :: signupPatient ::", error);
    alert("❌ An error occurred while signing up.");
  }
};

// Called by the "Login" button in the patient login modal (see modals.js).
window.loginPatient = async function () {
  try {
    const email = document.getElementById("email").value.trim();
    const password = document.getElementById("password").value;

    const { success, message, token } = await patientLogin({ email, password });
    if (success) {
      localStorage.setItem("token", token);
      selectRole("loggedPatient"); // render.js: stores the role
      window.location.href = "/pages/loggedPatientDashboard.html";
    } else {
      alert("❌ " + message);
    }
  } catch (error) {
    console.error("Error :: loginPatient ::", error);
    alert("❌ Failed to login. Please try again.");
  }
};
