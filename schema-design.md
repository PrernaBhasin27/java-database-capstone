# Smart Clinic Management System – Schema Design

This document describes the data design for the Smart Clinic Management System.
Structured, related and validated data (users, appointments, availability, payments) is stored in **MySQL**.
Flexible, nested or changing data (prescriptions, feedback, logs) is stored in **MongoDB**.

---

## MySQL Database Design

### Table: admin
- id: INT, Primary Key, Auto Increment
- username: VARCHAR(50), Not Null, Unique
- password: VARCHAR(255), Not Null
- created_at: DATETIME, Default CURRENT_TIMESTAMP

<!-- Passwords are stored hashed (e.g. BCrypt), never as plain text. -->

### Table: patients
- id: INT, Primary Key, Auto Increment
- name: VARCHAR(100), Not Null
- email: VARCHAR(100), Not Null, Unique
- password: VARCHAR(255), Not Null
- phone: VARCHAR(15), Not Null
- address: VARCHAR(255), Not Null
- date_of_birth: DATE, Null
- gender: VARCHAR(10), Null
- created_at: DATETIME, Default CURRENT_TIMESTAMP

<!-- Email and phone formats are validated in application code (e.g. @Email, @Pattern). -->

### Table: doctors
- id: INT, Primary Key, Auto Increment
- name: VARCHAR(100), Not Null
- specialty: VARCHAR(50), Not Null
- email: VARCHAR(100), Not Null, Unique
- password: VARCHAR(255), Not Null
- phone: VARCHAR(15), Not Null
- years_of_experience: INT, Null
- clinic_location_id: INT, Foreign Key → clinic_locations(id), Null
- created_at: DATETIME, Default CURRENT_TIMESTAMP

### Table: doctor_available_times
- id: INT, Primary Key, Auto Increment
- doctor_id: INT, Foreign Key → doctors(id), Not Null, ON DELETE CASCADE
- available_date: DATE, Not Null
- start_time: TIME, Not Null
- end_time: TIME, Not Null
- is_available: BOOLEAN, Default TRUE

<!-- Each doctor has their own time slots. Marking unavailability sets is_available = FALSE,
     so patients only see open slots. Slots are deleted when the doctor is deleted. -->

### Table: appointments
- id: INT, Primary Key, Auto Increment
- doctor_id: INT, Foreign Key → doctors(id), Not Null
- patient_id: INT, Foreign Key → patients(id), Not Null
- appointment_time: DATETIME, Not Null
- duration_minutes: INT, Default 60
- status: INT, Not Null, Default 0 (0 = Scheduled, 1 = Completed, 2 = Cancelled)
- reason: VARCHAR(255), Null
- created_at: DATETIME, Default CURRENT_TIMESTAMP
- UNIQUE (doctor_id, appointment_time)

<!-- The UNIQUE constraint stops a doctor from being double-booked at the same start time.
     Overlap checks for hour-long slots are also done in the Service Layer before saving.
     Deleting a patient or doctor should NOT silently delete appointment history:
     use soft deletes (or ON DELETE RESTRICT) so past appointments are kept for medical
     and reporting purposes, e.g. the monthly appointment stored procedure. -->

### Table: clinic_locations
- id: INT, Primary Key, Auto Increment
- name: VARCHAR(100), Not Null
- address: VARCHAR(255), Not Null
- phone: VARCHAR(15), Null

### Table: payments
- id: INT, Primary Key, Auto Increment
- appointment_id: INT, Foreign Key → appointments(id), Not Null, Unique
- patient_id: INT, Foreign Key → patients(id), Not Null
- amount: DECIMAL(10,2), Not Null
- payment_method: VARCHAR(20), Not Null (e.g. CASH, CARD, UPI)
- payment_status: INT, Not Null, Default 0 (0 = Pending, 1 = Paid, 2 = Refunded)
- paid_at: DATETIME, Null

<!-- One payment per appointment (appointment_id is UNIQUE). -->

### Relationships Summary
- One **doctor** has many **appointments** (1 : N)
- One **patient** has many **appointments** (1 : N)
- One **doctor** has many **available time slots** (1 : N)
- One **appointment** has at most one **payment** (1 : 1)
- One **clinic location** has many **doctors** (1 : N)

---

## MongoDB Collection Design

### Collection: prescriptions
```json
{
  "_id": "ObjectId('64abc123456def7890123456')",
  "appointmentId": 51,
  "patientId": 12,
  "doctorId": 4,
  "patientName": "John Smith",
  "issuedAt": "2026-12-15T10:30:00Z",
  "medications": [
    {
      "name": "Paracetamol",
      "dosage": "500mg",
      "frequency": "Every 6 hours",
      "durationDays": 5
    },
    {
      "name": "Cetirizine",
      "dosage": "10mg",
      "frequency": "Once daily at night",
      "durationDays": 7
    }
  ],
  "doctorNotes": "Take medicines after food. Drink plenty of water.",
  "refillCount": 2,
  "pharmacy": {
    "name": "Walgreens SF",
    "location": "Market Street"
  },
  "tags": ["fever", "allergy"],
  "metadata": {
    "createdBy": "doctor",
    "version": 1
  }
}
```

**Design choices:**
- Only IDs (`appointmentId`, `patientId`, `doctorId`) are stored to link back to MySQL, so patient and doctor data are not duplicated. `patientName` is kept as a small, read-friendly snapshot.
- `medications` is an array of embedded documents, so one prescription can hold any number of medicines.
- A prescription is tied to a specific appointment, which keeps a clear medical history.
- New fields (e.g. `followUpDate`, `attachments`) can be added later without migrations. `metadata.version` helps track schema changes.

### Collection: feedback (optional)
```json
{
  "_id": "ObjectId('64abc987654fed3210987654')",
  "appointmentId": 51,
  "patientId": 12,
  "doctorId": 4,
  "rating": 5,
  "comments": "Very helpful and patient doctor.",
  "submittedAt": "2026-12-16T09:00:00Z",
  "anonymous": false
}
```

<!-- Feedback is optional and free-form, so it fits MongoDB well.
     Other future collections could include logs (check-ins) and messages (patient–doctor chat). -->
