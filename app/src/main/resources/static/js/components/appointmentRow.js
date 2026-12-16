// appointmentRow.js
// Builds one row of the appointment records table.
// Names come from user input, so every cell is set with textContent, never as HTML.
export function getAppointments(appointment) {
  const tr = document.createElement("tr");

  const addCell = (text) => {
    const td = document.createElement("td");
    td.textContent = text ?? "";
    tr.appendChild(td);
    return td;
  };

  addCell(appointment.patientName).classList.add("patient-id");
  addCell(appointment.doctorName);
  addCell(appointment.date);
  addCell(appointment.time);

  const actionCell = document.createElement("td");
  const actionBtn = document.createElement("img");
  actionBtn.src = "/assets/images/edit/edit.png";
  actionBtn.alt = "Open prescription";
  actionBtn.className = "prescription-btn";
  actionBtn.dataset.id = appointment.id;
  actionCell.appendChild(actionBtn);
  tr.appendChild(actionCell);

  // addPrescription.js reads the appointment from the "appointmentId" query parameter.
  actionBtn.addEventListener("click", () => {
    const params = new URLSearchParams({ appointmentId: appointment.id });
    window.location.href = `/pages/addPrescription.html?${params}`;
  });

  return tr;
}
