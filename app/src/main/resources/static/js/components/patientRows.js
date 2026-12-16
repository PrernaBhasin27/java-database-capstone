// patientRows.js
// Builds one row of the doctor's appointments table.
// Patient details come from user input, so they are set with textContent, never as HTML.
export function createPatientRow(patient, appointmentId, doctorId) {
  const tr = document.createElement("tr");

  const addCell = (text) => {
    const td = document.createElement("td");
    td.textContent = text ?? "";
    tr.appendChild(td);
    return td;
  };

  const idCell = addCell(patient.id);
  idCell.classList.add("patient-id");
  addCell(patient.name);
  addCell(patient.phone);
  addCell(patient.email);

  const prescriptionCell = document.createElement("td");
  const prescriptionBtn = document.createElement("img");
  prescriptionBtn.src = "/assets/images/addPrescriptionIcon/addPrescription.png";
  prescriptionBtn.alt = "Add prescription";
  prescriptionBtn.className = "prescription-btn";
  prescriptionBtn.dataset.id = patient.id;
  prescriptionCell.appendChild(prescriptionBtn);
  tr.appendChild(prescriptionCell);

  // Patient ID opens the patient's record.
  idCell.addEventListener("click", () => {
    const params = new URLSearchParams({ id: patient.id, doctorId });
    window.location.href = `/pages/patientRecord.html?${params}`;
  });

  // Prescription icon opens the add-prescription page for this appointment.
  prescriptionBtn.addEventListener("click", () => {
    const params = new URLSearchParams({ appointmentId, patientName: patient.name ?? "" });
    window.location.href = `/pages/addPrescription.html?${params}`;
  });

  return tr;
}
