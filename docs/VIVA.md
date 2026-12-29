# Viva questions and answers

1. **What is the project's purpose?** Register patients and manage hospital appointment bookings without duplicate time slots.
2. **Why Java 25?** It is the selected Java version for the assignment; it supports modern JVM features and strong static type checking. The project uses records for immutable data.
3. **What is Spring Boot?** A framework that simplifies Spring configuration, dependencies, embedded server setup and application startup.
4. **What is MongoDB?** A document-oriented NoSQL database. Data is stored as BSON documents in collections.
5. **What is a REST API?** An HTTP interface that uses routes, methods, status codes and JSON representations to communicate between the frontend and backend.
6. **How does patient registration work?** Validate inputs, normalize email, hash the password, insert a MongoDB account with PATIENT role, and return a response without the password.
7. **Why hash passwords?** Passwords should not be stored in readable plaintext; BCrypt uses salted, deliberately expensive hashing.
8. **How do you prevent duplicate bookings?** The MongoDB compound unique indexes reject matching doctor/time and patient/time keys for BOOKED records, including racing requests.
9. **Why a partial index?** Only BOOKED appointments reserve slots. A CANCELLED or COMPLETED booking retains its history without blocking the same key.
10. **Why is checking availability before INSERT insufficient?** Two requests could both see a slot as free before either writes. A database unique index closes this race.
11. **Which custom exceptions are used?** DuplicateBookingException (409), InvalidAppointmentIdException (400) and AppointmentNotFoundException (404).
12. **What is a global exception handler?** A centralized @RestControllerAdvice that converts exceptions into structured, meaningful HTTP responses.
13. **What happens for an invalid ID?** Malformed IDs are rejected as 400; well-formed IDs that are absent or not owned are rejected as 404.
14. **What is the difference between HTTP 400, 404 and 409?** Invalid input, resource not found, and conflicting state respectively.
15. **How are appointments rescheduled?** The same MongoDB document is updated to the new doctor/time. If a unique index rejects the update, the original record remains unchanged.
16. **What is optimistic locking?** A version field checks that a record has not changed since it was read, preventing silent overwrites.
17. **How does authentication differ from authorization?** Authentication proves the account identity; authorization decides whether that identity may access a route or record.
18. **What is CSRF protection?** A per-session security token required for mutation requests, preventing a different site from issuing unwanted authenticated writes.
19. **How is data stored after application restart?** MongoDB stores persistent collections; stopping Java does not remove database records.
20. **Why use DTOs?** They define validated request/response formats and prevent exposing fields such as password hashes.
21. **Why use UTC in the database?** It provides an unambiguous instant; the UI converts it to the hospital's IST timezone.
22. **Explain the architecture.** Frontend -> Controller -> Service -> Repository -> MongoDB; custom exceptions flow through a centralized handler.
23. **How would you deploy this for a real hospital?** Use secure authentication, HTTPS, role separation, auditing, regulated health-data privacy controls, secure infrastructure and clinical validation. This demo is not production-ready.
24. **What is an environment variable?** Configuration provided externally, keeping credentials separate from code. This project loads private configuration from .env.
25. **How are tests performed?** JUnit and Mockito validate service behavior; the integration smoke test uses real HTTP endpoints and MongoDB, including two simultaneous booking requests.
