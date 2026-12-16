// patientRecordRow.js
// Builds one row of a patient's record table (viewed by a doctor).
// Values come from the API, so every cell is set with textContent, never as HTML.
export function createPatientRecordRow(patient) {
  const tr = document.createElement("tr");

  const addCell = (text) => {
    const td = document.createElement("td");
    td.textContent = text ?? "";
    tr.appendChild(td);
    return td;
  };

  addCell(patient.appointmentDate).classList.add("patient-id");
  addCell(patient.id);
  addCell(patient.patientId);

  const actionCell = document.createElement("td");
  const viewBtn = document.createElement("img");
  viewBtn.src = "/assets/images/addPrescriptionIcon/addPrescription.png";
  viewBtn.alt = "View prescription";
  viewBtn.className = "prescription-btn";
  viewBtn.dataset.id = patient.id;
  actionCell.appendChild(viewBtn);
  tr.appendChild(actionCell);

  viewBtn.addEventListener("click", () => {
    const params = new URLSearchParams({ mode: "view", appointmentId: patient.id });
    window.location.href = `/pages/addPrescription.html?${params}`;
  });

  return tr;
}
