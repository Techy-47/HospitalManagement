# Project report — CarePoint: Hospital Appointment System

**Project type:** College-level full-stack Java application  
**Student name:** ____________________  
**Roll number:** ____________________  
**Institution / course:** ____________________

## 1. Abstract

Hospitals need an organized method of scheduling patient consultations. Manual appointment registration can cause overlapping bookings, long queues, lost appointment records and confusing errors. CarePoint is a web-based hospital appointment system that enables patients to register, authenticate, choose available doctors, book consultations, receive unique IDs, view, cancel and reschedule bookings. Admin staff can manage doctors and monitor appointments. Java 25 and Spring Boot implement the backend, MongoDB stores persistent document data, and an HTML/CSS/JavaScript client provides a responsive interface. Custom exceptions and database-level unique partial indexes prevent duplicate time slots and deliver meaningful feedback.

## 2. Objectives

- Create a functional patient registration and appointment booking system.
- Persist real records in MongoDB.
- Prevent duplicate doctor and patient reservations, including concurrent requests.
- Detect malformed and nonexistent appointment identifiers.
- Return meaningful, safe error messages.
- Allow administrators to manage the hospital's appointment schedule.
- Demonstrate OOP, layered architecture, REST APIs, backend validation and document database design.

## 3. Functional requirements

| ID | Requirement | Implementation |
|---|---|---|
| FR1 | Register patient | AuthController, AccountService, AccountRepository |
| FR2 | Sign in/out | Spring Security, BCrypt, session, CSRF |
| FR3 | Display doctors and times | DoctorController, DoctorService, SlotPolicy |
| FR4 | Book appointment | AppointmentController, AppointmentService |
| FR5 | Handle duplicates | MongoDB partial indexes, DuplicateBookingException |
| FR6 | Invalid appointment ID | InvalidAppointmentIdException, AppointmentNotFoundException |
| FR7 | Display meaningful exceptions | GlobalExceptionHandler and browser feedback |
| FR8 | View/cancel/reschedule | Patient-owned API endpoints |
| FR9 | Admin management | AdminController, AdminService, DoctorService |

## 4. System architecture

```mermaid
flowchart TB
  subgraph Frontend
    A[Registration/Login] 
    B[Patient dashboard and booking]
    C[Admin dashboard]
  end
  A --> D[REST Controllers]
  B --> D
  C --> D
  D --> E[Authentication / Role authorization]
  D --> F[Services / SlotPolicy]
  F --> G[MongoRepository]
  G --> H[(MongoDB accounts, doctors, appointments)]
  F --> I[Custom exceptions]
  I --> J[GlobalExceptionHandler]
  J --> B
```

The presentation layer issues AJAX HTTP requests. The controller validates request DTOs and calls the service layer. Services apply business rules before repositories persist documents. MongoDB indexes act as the final arbiter of duplicate bookings.

## 5. UML class diagram

```mermaid
classDiagram
  class Account {
    +String id
    +String email
    +String passwordHash
    +Role role
  }
  class Doctor {
    +String id
    +String name
    +String specialty
    +boolean active
  }
  class Appointment {
    +String id
    +String patientId
    +String doctorId
    +Instant startAt
    +AppointmentStatus status
    +reschedule()
    +transition()
  }
  class AppointmentController {
    +book()
    +list()
    +get()
    +cancel()
    +reschedule()
  }
  class AppointmentService {
    +book()
    +requireOwned()
    +reschedule()
    +cancel()
    +adminStatus()
  }
  class SlotPolicy {
    +schedule()
    +requireAvailableTime()
  }
  class AppointmentRepository {
    <<interface>>
  }
  Account "1" --> "0..*" Appointment : makes
  Doctor "1" --> "0..*" Appointment : receives
  AppointmentController --> AppointmentService
  AppointmentService --> AppointmentRepository
  AppointmentService --> SlotPolicy
```

## 6. Conceptual ER diagram / MongoDB data model

```mermaid
erDiagram
  ACCOUNTS ||--o{ APPOINTMENTS : books
  DOCTORS ||--o{ APPOINTMENTS : receives
  ACCOUNTS {
    string _id PK
    string email UK
    string name
    int age
    string gender
    string phone
    string passwordHash
    string role
    datetime createdAt
  }
  DOCTORS {
    string _id PK
    string name
    string specialty
    int experienceYears
    int consultationFee
    boolean active
    long version
  }
  APPOINTMENTS {
    string _id PK
    string patientId FK
    string doctorId FK
    datetime startAt
    string status
    string reason
    int consultationFee
    long version
  }
```

These are logical references between MongoDB documents, not SQL foreign-key constraints.

## 7. Appointment booking sequence

```mermaid
sequenceDiagram
  participant P as Patient
  participant UI as Browser
  participant C as AppointmentController
  participant S as AppointmentService
  participant DB as MongoDB
  P->>UI: Select doctor and slot
  UI->>C: POST /api/appointments
  C->>S: Validated request + authenticated patient
  S->>S: Validate active doctor, time, date
  S->>DB: Insert BOOKED appointment
  alt Slot free
    DB-->>S: Insert successful + ID
    S-->>UI: HTTP 201, appointment details
  else Duplicate key
    DB-->>S: DuplicateKeyException
    S-->>UI: HTTP 409, meaningful conflict message
  end
  UI-->>P: Booking or error displayed
```

## 8. Lifecycle

```mermaid
stateDiagram-v2
    [*] --> BOOKED: Valid booking
    BOOKED --> BOOKED: Reschedule future slot
    BOOKED --> CANCELLED: Cancel
    BOOKED --> COMPLETED: Admin after start
    CANCELLED --> [*]
    COMPLETED --> [*]
```

The database stores UTC instants, while the application displays the hospital's local time (IST). Cancelled and completed appointments retain history but are not active reservations. During a reschedule, the same document is updated; a duplicate key prevents conflicting updates from overwriting the previous appointment.

## 9. OOP concepts demonstrated

- **Encapsulation:** business logic is contained within services, and immutable Java records encapsulate data.
- **Inheritance:** domain exceptions extend ApiException/RuntimeException.
- **Abstraction:** MongoRepository interfaces hide implementation details of database persistence.
- **Polymorphism:** Spring Data supplies implementations of repository interfaces, and Java exception handling dispatches based on exception types.
- **Enum:** Role and AppointmentStatus restrict allowed states.
- **Dependency injection:** controllers and services depend on injected collaborators, making tests possible.

## 10. Validation and meaningful exceptions

A malformed appointment ID returns 400, a well-formed but absent or not-owned ID returns 404, duplicate booking returns 409, invalid date or slot returns 400, and unauthenticated/unauthorized requests return 401/403. Input validation is applied on both client and server; the backend is authoritative.

## 11. Security and persistence

Passwords use BCrypt and are not included in response DTOs. Sessions are HTTP-only cookies with CSRF protection for write requests. Role-based authorization prevents normal patients from executing administrator operations. Ownership checks keep patient records separate. MongoDB unique indexes prevent races; optimistic versions protect concurrent updates of the same document.

This is an educational implementation. Use only synthetic patient information. Security, privacy, auditing, clinical validation and deployment requirements would be more extensive for actual hospitals.

## 12. Screens / results

The following screenshots are captured from the running application with fictional data. They do not display actual hospital/patient records.

![Home and doctors](screenshots/home.png)

![Appointment booking](screenshots/booking.png)

![Appointment history](screenshots/appointments.png)

![Administration dashboard](screenshots/admin.png)

## 13. Testing and conclusion

Unit tests and real local MongoDB integration tests validate booking, duplicate handling, valid and invalid IDs, role separation, rescheduling, cancellation, concurrent requests, and persistent storage after restart. Browser automation verifies the real UI workflow and mobile layout. See [TEST_RESULTS.md](TEST_RESULTS.md) for the exact verification status.

CarePoint meets the given working project requirements and demonstrates a real Java/MongoDB application with a professional UI. Future improvements include individual doctor schedules, production authentication, notification delivery, audited records, backup, and secure clinical deployment.
