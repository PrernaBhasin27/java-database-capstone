// services/index.js
// Role selection page: opens the admin/doctor login modals and handles their submission.
import { openModal } from "../components/modals.js";
import { API_BASE_URL } from "../config/config.js";

// AdminController is mapped to "${api.path}admin"; DoctorController to "${api.path}doctor" (api.path = "/").
const ADMIN_API = API_BASE_URL + "/admin";
const DOCTOR_API = API_BASE_URL + "/doctor/login";

window.addEventListener("load", () => {
  const adminBtn = document.getElementById("adminLogin");
  if (adminBtn) {
    adminBtn.addEventListener("click", () => openModal("adminLogin"));
  }

  const doctorBtn = document.getElementById("doctorLogin");
  if (doctorBtn) {
    doctorBtn.addEventListener("click", () => openModal("doctorLogin"));
  }
});

// Called by the "Login" button in the admin login modal (see modals.js).
window.adminLoginHandler = async function () {
  try {
    const username = document.getElementById("username").value.trim();
    const password = document.getElementById("password").value;
    const admin = { username, password };

    const response = await fetch(ADMIN_API, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(admin),
    });

    if (response.ok) {
      const data = await response.json();
      localStorage.setItem("token", data.token);
      selectRole("admin"); // render.js: stores the role and opens the admin dashboard
    } else {
      alert("Invalid credentials!");
    }
  } catch (error) {
    console.error("Admin login failed:", error);
    alert("Something went wrong. Please try again later.");
  }
};

// Called by the "Login" button in the doctor login modal (see modals.js).
window.doctorLoginHandler = async function () {
  try {
    const email = document.getElementById("email").value.trim();
    const password = document.getElementById("password").value;
    const doctor = { email, password };

    const response = await fetch(DOCTOR_API, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(doctor),
    });

    if (response.ok) {
      const data = await response.json();
      localStorage.setItem("token", data.token);
      selectRole("doctor"); // render.js: stores the role and opens the doctor dashboard
    } else {
      alert("Invalid credentials!");
    }
  } catch (error) {
    console.error("Doctor login failed:", error);
    alert("Something went wrong. Please try again later.");
  }
};
