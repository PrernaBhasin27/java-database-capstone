// header.js
// Renders the role-based header into <div id="header"> on every page.

const LOGO_HTML = `
  <div class="logo-section logo-link">
    <img src="/assets/images/logo/logo.png" alt="Hospital CMS Logo" class="logo-img">
    <span class="logo-title">Hospital CMS</span>
  </div>`;

function renderHeader() {
  const headerDiv = document.getElementById("header");
  if (!headerDiv) return;

  // Homepage (role selection): clear any session and show only the logo.
  const path = window.location.pathname;
  if (path.endsWith("/") || path.endsWith("/index.html")) {
    localStorage.removeItem("userRole");
    localStorage.removeItem("token");
    headerDiv.innerHTML = `<header class="header">${LOGO_HTML}</header>`;
    return;
  }

  const role = localStorage.getItem("userRole");
  const token = localStorage.getItem("token");

  // Roles that require a login must have a token.
  if ((role === "loggedPatient" || role === "admin" || role === "doctor") && !token) {
    localStorage.removeItem("userRole");
    alert("Session expired or invalid login. Please log in again.");
    window.location.href = "/";
    return;
  }

  let headerContent = "";

  if (role === "admin") {
    headerContent += `
      <button id="addDocBtn" class="adminBtn">Add Doctor</button>
      <a href="#" onclick="logout()">Logout</a>`;
  } else if (role === "doctor") {
    headerContent += `
      <button id="doctorHome" class="adminBtn" onclick="selectRole('doctor')">Home</button>
      <a href="#" onclick="logout()">Logout</a>`;
  } else if (role === "patient") {
    headerContent += `
      <button id="patientLogin" class="adminBtn">Login</button>
      <button id="patientSignup" class="adminBtn">Sign Up</button>`;
  } else if (role === "loggedPatient") {
    headerContent += `
      <button id="home" class="adminBtn" onclick="window.location.href='/pages/loggedPatientDashboard.html'">Home</button>
      <button id="patientAppointments" class="adminBtn" onclick="window.location.href='/pages/patientAppointments.html'">Appointments</button>
      <a href="#" onclick="logoutPatient()">Logout</a>`;
  }

  headerDiv.innerHTML = `
    <header class="header">
      ${LOGO_HTML}
      <nav>${headerContent}</nav>
    </header>`;

  attachHeaderButtonListeners();
}

// openModal is exported from an ES module, so it is not a global here.
// Use window.openModal if a page exposed it; otherwise import the module on demand.
function openHeaderModal(type) {
  if (typeof window.openModal === "function") {
    window.openModal(type);
    return;
  }
  import("/js/components/modals.js")
    .then((module) => module.openModal(type))
    .catch((error) => console.error("Could not open modal:", error));
}

// Buttons are created dynamically, so listeners are attached after insertion.
function attachHeaderButtonListeners() {
  const handlers = {
    addDocBtn: "addDoctor",
    patientLogin: "patientLogin",
    patientSignup: "patientSignup",
  };

  Object.entries(handlers).forEach(([id, modalType]) => {
    const button = document.getElementById(id);
    if (button) {
      button.addEventListener("click", () => openHeaderModal(modalType));
    }
  });
}

// Clears the session and returns to role selection.
function logout() {
  localStorage.removeItem("token");
  localStorage.removeItem("userRole");
  window.location.href = "/";
}

// Logs a patient out but keeps them in the patient area, showing Login / Sign Up again.
function logoutPatient() {
  localStorage.removeItem("token");
  localStorage.setItem("userRole", "patient");
  window.location.href = "/pages/patientDashboard.html";
}

renderHeader();
