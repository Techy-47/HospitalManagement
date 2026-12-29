# CarePoint — Hospital Appointment System

A complete college-level, full-stack hospital appointment application built with **Java 25**, **Spring Boot**, **MongoDB**, and a responsive HTML/CSS/JavaScript interface.

Patients can register, sign in, find a doctor, book a real available appointment, track it using a unique appointment ID, and cancel or reschedule it. Administrators can manage doctors, view patients, update appointments, and monitor statistics. Data is permanently stored in MongoDB, not browser-only storage or flat files.

![Java 25](https://img.shields.io/badge/Java-25-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.0.10-6DB33F)
![MongoDB](https://img.shields.io/badge/MongoDB-Document%20Database-47A248)
![Frontend](https://img.shields.io/badge/Frontend-HTML%20%7C%20CSS%20%7C%20JS-087F8C)

> **Educational demo:** Fictional doctors and synthetic patient records only. This is not a deployable clinical system and does not collect payments or provide medical advice.

## Table of contents

- [Features](#features)
- [Technology stack](#technology-stack)
- [Quick start](#quick-start)
- [MongoDB Atlas configuration](#mongodb-atlas-configuration)
- [Local MongoDB alternative](#local-mongodb-alternative)
- [Demo walkthrough](#demo-walkthrough)
- [Project structure](#project-structure)
- [Architecture and database](#architecture-and-database)
- [Exception handling](#exception-handling)
- [REST API](#rest-api)
- [Testing](#testing)
- [GitHub upload](#github-upload)
- [Limitations and future improvements](#limitations-and-future-improvements)

## Features

| Patient | Administrator |
| --- | --- |
| Register with validated name, age, gender, phone, email and password | Secure admin account initialized from environment variables |
| Log in and log out | Dashboard with patient, doctor and appointment statistics |
| Browse doctors by specialty, query available dates and times | View/search/filter appointments |
| Book available 30-minute slots | Cancel appointments and mark past booked visits complete |
| Receive unique appointment ID | Add/edit/deactivate doctor profiles |
| View own history; find by appointment ID | View registered patients without password hashes |
| Cancel or reschedule future bookings | Manage doctor availability |

All booking rules, authorization, and pricing are enforced by Java on the backend. Duplicate doctor and patient time slots are rejected by **unique partial compound indexes in MongoDB**, so the protection also works when two HTTP requests arrive simultaneously.

## Technology stack

| Layer | Technology |
| --- | --- |
| Language | Java 25 |
| Framework | Spring Boot 4.0.10 / Spring MVC |
| Persistence | Spring Data MongoDB / MongoDB Atlas or local MongoDB |
| Security | Spring Security, BCrypt password hashing, HTTP sessions, CSRF |
| Frontend | HTML5, CSS3, vanilla JavaScript (Fetch API) |
| Build | Apache Maven 3.9.11, Maven Wrapper |
| Tests | JUnit 5, Mockito, HTTP integration smoke test |
| Deployment | Executable Spring Boot JAR |

## Quick start

### Requirements

- **JDK 25** (verify with `java -version`; Java 17/21 cannot run a Java 25 build)
- MongoDB Atlas account OR local MongoDB server
- Internet for the first Maven build (downloads dependencies)
- A current web browser

Maven is not required to be installed separately because the repository includes `mvnw` and `mvnw.cmd`. A pre-built executable JAR may also be downloaded independently of this source repository.

### 1. Configure your environment

Windows PowerShell (inside the extracted project folder):

```powershell
Copy-Item .env.example .env
notepad .env
```

Linux/macOS:

```bash
cp .env.example .env
```

Update `MONGODB_URI` and `ADMIN_PASSWORD` in the newly created **.env** file. The application reads it using Spring Boot Config Data import. No separate dotenv library is required. Do not include quotes or the word `export` in the file; use plain `KEY=value` lines.

```dotenv
MONGODB_URI=mongodb://127.0.0.1:27017/hospital_appointments
MONGODB_DATABASE=hospital_appointments
ADMIN_EMAIL=admin@hospital.local
ADMIN_PASSWORD=ChooseYourOwnStrongPassword123!
SERVER_PORT=8080
SERVER_ADDRESS=127.0.0.1
SESSION_COOKIE_SECURE=false
SEED_DOCTORS=true
```

The admin account is created only on the first launch if this email does not already exist. A later change to `ADMIN_PASSWORD` does not reset the already-stored password. Choose a strong password before the first launch. Never use a real account password.

### 2. Run the application

Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

Linux/macOS:

```bash
./mvnw spring-boot:run
```

Wait for the Spring Boot startup message and database initialization. Then open **http://localhost:8080**.

To build the executable JAR:

```powershell
.\mvnw.cmd clean verify
java -jar target/hospital-appointment-system-1.0.0.jar
```

For Linux/macOS, use `./mvnw clean verify`. Always run the app from the folder containing your private `.env`.

### MongoDB Atlas configuration

1. Sign in to [MongoDB Atlas](https://cloud.mongodb.com/) and select your cluster.
2. Under Database Access, use a dedicated database user with read/write access to the `hospital_appointments` demo database. Do not use production credentials.
3. Under Network Access, allow your current computer's IP address. Avoid opening access to all IPs.
4. Use the cluster's **Connect → Drivers → Java** connection string and replace the password placeholder. URL-encode reserved characters in username/password.
5. Set the following private variables inside your `.env`:

```dotenv
MONGODB_URI=mongodb+srv://<db_user>:<url_encoded_password>@<cluster>.mongodb.net/hospital_appointments?retryWrites=true&w=majority
MONGODB_DATABASE=hospital_appointments
ADMIN_EMAIL=admin@hospital.local
ADMIN_PASSWORD=ChooseYourOwnStrongPassword123!
```

Your actual URI and password must stay in `.env`. Never paste credentials into source code, screenshots, GitHub Actions files, commits, or the README. The project intentionally contains only `.env.example` with placeholders. A database path can also be omitted from the URI because the application specifies `MONGODB_DATABASE`.

On the first successful launch, MongoDB creates the `accounts`, `doctors`, and `appointments` collections (the application also creates the required indexes). Six fictional specialists and your configured admin account are seeded. Restarting does not create duplicate doctor profiles.

Official reference: [MongoDB Atlas connection troubleshooting](https://www.mongodb.com/docs/atlas/troubleshoot-connection/).

### Local MongoDB alternative

For development or a classroom demonstration without Atlas:

```bash
docker compose up -d mongodb
```

Alternatively install MongoDB Community using its official installer, start the service, and use the local connection string shown in `.env.example`. The supplied Compose file stores data in a named Docker volume, binds the MongoDB port to localhost, and is for local development only.

**No mock database is used.** Both Atlas and the local server are real MongoDB databases.

### Configuration reference

| Variable | Default / purpose |
| --- | --- |
| MONGODB_URI | Local MongoDB URI; override with your Atlas URI |
| MONGODB_DATABASE | hospital_appointments |
| ADMIN_EMAIL | admin@hospital.local |
| ADMIN_PASSWORD | Required on first launch; stored as BCrypt hash in MongoDB |
| SERVER_PORT | 8080 |
| SERVER_ADDRESS | 127.0.0.1 (local only) |
| SESSION_COOKIE_SECURE | false for local HTTP; true behind a correctly configured HTTPS deployment |
| SEED_DOCTORS | true (initial fictional doctor records) |

### Troubleshooting

| Issue | Fix |
| --- | --- |
| UnsupportedClassVersionError / invalid target release: 25 | Set JAVA_HOME and PATH to JDK 25; IntelliJ Project SDK must also be 25. |
| MongoDB authentication failed | Check the database user, password, URL encoding and permission for the configured database. |
| MongoDB timeout or DNS SRV error | Check Atlas network IP access, cluster status, connection string and internet/DNS access. |
| First launch ADMIN_PASSWORD error | Create `.env` in the launch directory and set the password. In IntelliJ set working directory to project root. |
| Port 8080 already in use | Set `SERVER_PORT=8081` in .env and browse to localhost:8081. |
| 403 on POST | Use the web interface, or obtain a CSRF token and preserve the session cookie as described in [API docs](docs/API.md). |
| Appointment conflict | The selected slot was already booked. Refresh availability and choose another slot. |

## Demo walkthrough

1. Launch the application and select **Register**. Use synthetic details and a unique test email.
2. From the patient dashboard choose **Book appointment**.
3. Select a doctor, choose a future Monday–Saturday date and one of the available slots, then confirm.
4. Copy the generated appointment ID. Go to **My appointments**, search for that ID, and then try an invalid ID (e.g. `12345`) to demonstrate a meaningful exception.
5. Make a second patient account in a private browser window; try a conflicting appointment with the same doctor/time using the route/API in [docs/API.md](docs/API.md). The database rejects it. The normal interface hides unavailable slots.
6. Reschedule or cancel the first appointment. The original slot becomes available again.
7. Sign out, then use your configured admin email and password to view the administration dashboard. Review patients and manage doctor profiles.
8. Stop and restart Spring Boot. Sign in again: your records are still in MongoDB.

### Screenshots

![CarePoint preview](docs/screenshots/home.png)

More screenshots and diagrams: [project overview and demo evidence](docs/PROJECT_REPORT.md).

## Project structure

```text
hospital-appointment-system/
├── .github/workflows/ci.yml           # GitHub continuous integration
├── .mvn/wrapper/                    # Maven Wrapper configuration
├── .env.example                     # Safe configuration template
├── .gitignore                       # Excludes .env, target, IDE files
├── compose.yaml                     # Optional real local MongoDB
├── mvnw / mvnw.cmd                   # Maven Wrapper scripts
├── pom.xml                          # Java 25 & Spring Boot dependencies
├── README.md
├── docs/
│   ├── API.md
│   ├── PROJECT_REPORT.md
│   ├── Hospital_Appointment_System_Report.pdf
│   ├── TEST_RESULTS.md
│   ├── VIVA.md
│   └── screenshots/
├── scripts/
│   ├── smoke_test.py                # Full real HTTP/MongoDB test
│   └── browser_smoke_test.py        # Optional Chromium UI test
├── src/
│   ├── main/
│   │   ├── java/com/hospital/appointments/
│   │   │   ├── HospitalAppointmentApplication.java
│   │   │   ├── config/              # Security & database initialization
│   │   │   ├── controller/          # REST endpoints
│   │   │   ├── dto/                 # Validated request/response records
│   │   │   ├── exception/           # Custom exceptions & HTTP error handler
│   │   │   ├── model/               # MongoDB domain documents and enums
│   │   │   ├── repository/          # Spring Data Mongo repositories
│   │   │   └── service/             # Booking, validation, account logic
│   │   └── resources/
│   │       ├── application.properties
│   │       └── static/              # index.html, styles.css, app.js, favicon
│   └── test/
│       ├── java/                    # JUnit & Mockito unit tests
│       └── resources/               # Test-only Mockito configuration
└── target/                          # Generated locally; not committed
```

## Architecture and database

```mermaid
flowchart LR
  U[Patient / Admin Browser] -->|HTTP JSON + session / CSRF| C[Spring MVC Controllers]
  C --> S[Services and SlotPolicy]
  S --> R[Spring Data Repositories]
  R --> DB[(MongoDB)]
  S --> E[Custom Exceptions]
  E --> H[Global Exception Handler]
  H -->|JSON error + HTTP status| U
```

### Collections and constraints

- **accounts:** `_id`, name, age, gender, phone, normalized email, BCrypt password hash, role, createdAt. Unique email index.
- **doctors:** `_id`, name, specialty, experience, fee, bio, active, optimistic version.
- **appointments:** `_id` (public APT identifier), patientId, doctorId, names, specialty, fee snapshot, startAt (UTC instant), reason, status, timestamps, optimistic version.

```mermaid
erDiagram
  ACCOUNTS ||--o{ APPOINTMENTS : books
  DOCTORS ||--o{ APPOINTMENTS : receives
  ACCOUNTS {
    string _id PK
    string email UK
    string name
    string passwordHash
    string role
  }
  DOCTORS {
    string _id PK
    string name
    string specialty
    int consultationFee
    boolean active
  }
  APPOINTMENTS {
    string _id PK
    string patientId FK
    string doctorId FK
    datetime startAt
    string status
    long version
  }
```

Logical relationships are enforced in service code; MongoDB stores documents rather than foreign-key-constrained SQL tables.

### Duplicate booking prevention

Two **unique partial compound indexes** apply only when status is `BOOKED`:

- `uq_doctor_slot`: `doctorId + startAt`
- `uq_patient_slot`: `patientId + startAt`

Both are created on initialization. Concurrent attempts for the same doctor or patient at the same slot cannot both succeed. A cancellation changes the status, freeing the unique key. Rescheduling writes the **same appointment document** with a new slot; the database rejects a conflicting update without losing the original booking. The version field helps guard concurrent changes.

Appointments are 30 minutes, Monday to Saturday, 09:00–17:00 IST (lunch 13:00–14:00), up to 60 days in advance. Dates/times are converted to UTC for persistence and displayed in IST.

## Exception handling

| Case | Java class / response | HTTP |
| --- | --- | --- |
| Doctor or patient already booked | DuplicateBookingException / DUPLICATE_BOOKING | 409 |
| Invalid appointment ID format | InvalidAppointmentIdException / INVALID_APPOINTMENT_ID | 400 |
| Valid format but nonexistent or not-owned ID | AppointmentNotFoundException / APPOINTMENT_NOT_FOUND | 404 |
| Duplicate registration email | ApiException / EMAIL_ALREADY_REGISTERED | 409 |
| Past appointment | ApiException / PAST_APPOINTMENT | 400 |
| Invalid time slot | ApiException / INVALID_SLOT | 400 |
| Missing/invalid input | GlobalExceptionHandler / VALIDATION_ERROR | 400 |
| Unauthenticated / forbidden | Spring Security JSON error | 401 / 403 |
| Simultaneous update | GlobalExceptionHandler / CONCURRENT_UPDATE | 409 |
| Database inaccessible | GlobalExceptionHandler / DATABASE_UNAVAILABLE | 503 |

All relevant errors return a human-readable message. Passwords, internal stack traces and database exception details are not returned to the browser.

## REST API

| Method | Endpoint | Access |
| --- | --- | --- |
| GET | /api/auth/csrf | Public (CSRF token) |
| POST | /api/auth/register | Public |
| POST | /api/auth/login | Public |
| GET | /api/auth/me | Signed in |
| POST | /api/auth/logout | Session |
| GET | /api/doctors | Public |
| GET | /api/doctors/{id}/slots?date=YYYY-MM-DD | Public |
| POST | /api/appointments | Patient |
| GET | /api/appointments | Patient |
| GET | /api/appointments/{id} | Patient owner |
| POST | /api/appointments/{id}/cancel | Patient owner |
| PATCH | /api/appointments/{id}/reschedule | Patient owner |
| GET | /api/admin/dashboard | Admin |
| GET | /api/admin/patients | Admin |
| GET | /api/admin/appointments | Admin |
| GET | /api/admin/appointments/{id} | Admin |
| PATCH | /api/admin/appointments/{id}/status | Admin |
| GET/POST | /api/admin/doctors | Admin |
| PUT | /api/admin/doctors/{id} | Admin |

Detailed examples: [docs/API.md](docs/API.md).

## Testing

Windows:

```powershell
.\mvnw.cmd test
```

macOS/Linux:

```bash
./mvnw test
```

The unit tests cover slot validation, IST-to-UTC conversion, valid booking creation, duplicate errors, invalid IDs, missing IDs and ownership checks. For integration tests, launch the application against a **dedicated disposable test DB** and run:

```bash
python scripts/smoke_test.py http://127.0.0.1:8080
```

The smoke test registers synthetic patients, tests concurrent booking conflicts, cancellation and rescheduling, admin controls, and access boundaries; it writes records, so do not run against a production or personal dataset. Configure `TEST_ADMIN_EMAIL` and `TEST_ADMIN_PASSWORD` in your local environment to match the test admin. A default test password exists only for the synthetic CI environment.

To run the optional browser UI automation against the disposable demo database, install Playwright and Chromium, then run:

```bash
pip install playwright
python -m playwright install chromium
python scripts/browser_smoke_test.py http://127.0.0.1:8080
```

See [TEST_RESULTS.md](docs/TEST_RESULTS.md) for checks completed on the supplied version. GitHub CI runs the unit and real MongoDB integration tests automatically.

## GitHub upload

Create an empty GitHub repository named `hospital-appointment-system`. In the extracted **source** folder, run:

```bash
git init
git add .
git status --short
# Check that .env and target/ do NOT appear in the staged files.
git commit -m "Initial commit: hospital appointment system"
git branch -M main
git remote add origin https://github.com/YOUR-USERNAME/hospital-appointment-system.git
git push -u origin main
```

Before the first push, run `git check-ignore .env` after creating it. It should print `.env`. Do not force-add the file. The `.env.example` template is intentionally committed. Upload the **source ZIP contents**, not the runnable JAR or private database data.

## Limitations and future improvements

This is a college demonstration, not a production medical system. It stores synthetic patient information and does not support payments, prescribing, identity verification, doctor-specific schedule calendars, patient password recovery, auditing or regulated health-data handling. A production system would require HTTPS, rate limiting, audited access, robust identity controls, backup/restore, privacy compliance, separate staff permissions, and explicit operational validation.

## Documentation

- [Project report, UML and database design](docs/PROJECT_REPORT.md)
- [Printable project report (PDF)](docs/Hospital_Appointment_System_Report.pdf)
- [REST API and error examples](docs/API.md)
- [Test results](docs/TEST_RESULTS.md)
- [Viva questions](docs/VIVA.md)
#   H o s p i t a l M a n a g e m e n t  
 