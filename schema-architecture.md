# Smart Clinic Management System – Architecture Design

## Section 1: Architecture Summary

The Smart Clinic Management System is a three-tier Spring Boot application made up of a presentation tier, an application tier and a data tier. It uses both MVC and REST controllers. Thymeleaf templates render the server-side Admin and Doctor dashboards, while REST APIs serve all other modules, such as Appointments, the Patient Dashboard and Patient Records, to clients like mobile apps or frontend modules as JSON.

The application works with two databases. **MySQL** stores structured, relational data (patients, doctors, appointments and admin records) through **Spring Data JPA**. **MongoDB** stores flexible, document-based data (prescriptions) through **Spring Data MongoDB**. Every controller sends its requests to a common **Service Layer**, which applies business rules and passes data operations to the matching repositories. This keeps responsibilities clearly separated and makes the system easier to maintain, test and scale.

## Section 2: Numbered Flow of Data and Control

1. **User Interface Layer** – Users open the application in one of two ways: through Thymeleaf-based web dashboards (AdminDashboard, DoctorDashboard), or through REST API clients (Appointments, PatientDashboard, PatientRecord) that send HTTP requests and expect JSON responses.

2. **Controller Layer** – Each request is routed to a controller based on its URL path and HTTP method. Requests for server-rendered pages go to **Thymeleaf Controllers**, which return HTML templates. API requests go to **REST Controllers**, which validate the input and return JSON responses.

3. **Service Layer** – Controllers hand their work to the Service Layer. This layer applies business rules and validations and coordinates workflows that involve several entities, for example checking a doctor's availability before booking an appointment. It keeps controller logic separate from data access.

4. **Repository Layer** – The Service Layer calls repositories to read and write data:
   - **MySQL Repositories** (Spring Data JPA) for patients, doctors, appointments and admins.
   - **MongoDB Repository** (Spring Data MongoDB) for prescriptions.

5. **Database Access** – Each repository talks directly to its database engine. **MySQL** holds the core entities, which benefit from a normalized relational schema and constraints. **MongoDB** holds flexible, nested documents such as prescriptions, which allow the schema to change quickly.

6. **Model Binding** – Data returned from the databases is mapped into Java model classes. MySQL rows become **JPA entities** annotated with `@Entity`. MongoDB documents become **document objects** annotated with `@Document`. This gives every layer the same object-oriented view of the data.

7. **Application Models in Use** – The bound models are used to build the response:
   - In **MVC flows**, models are passed to Thymeleaf templates and rendered as dynamic HTML.
   - In **REST flows**, models (or DTOs) are serialized to JSON and returned in the HTTP response.

   This completes the request–response cycle.
