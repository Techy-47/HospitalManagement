# Verification results

**Verified environment:** OpenJDK 25.0.2, Spring Boot 4.0.10, Maven 3.9.11, real MongoDB Community Server 7.0.24, headless Chromium 159.

| Check | Result |
| --- | --- |
| Java 25 Spring Boot compilation and executable JAR | PASS |
| JUnit / Mockito unit tests (14) | PASS (0 failures / errors) |
| Patient registration and duplicate email | PASS |
| Session login/logout + CSRF rejection | PASS |
| Admin access restricted from patient accounts | PASS |
| Real MongoDB doctor data and available slots | PASS |
| Book appointment and fee snapshot | PASS |
| Duplicate doctor slot, duplicate patient slot | PASS |
| Simultaneous competing requests | PASS (exactly one succeeds) |
| Malformed ID (400), nonexistent ID (404), ownership | PASS |
| Past/invalid slot rejection | PASS |
| Rescheduling; conflicting reschedule retains original | PASS |
| Cancellation; released slot can be rebooked | PASS |
| Admin dashboard, doctor creation/edit and patient list | PASS |
| Database persistence across Spring Boot restart | PASS |
| Chromium UI: register/login, book, find, invalid ID error, reschedule, cancel, admin management | PASS |
| Mobile viewport (390px), no horizontal overflow | PASS |
| JavaScript syntax and browser runtime errors | PASS |
| .env configuration / database name with URI ending in slash | PASS |
| Live MongoDB Atlas cluster | NOT TESTED: complete cloud database password not supplied |

All verified database operations used a real local MongoDB instance and synthetic data. No Atlas credentials, actual patient records, or private database contents are included. Run with your completed Atlas connection string to verify your cluster's network and authentication configuration.

Reproduce unit tests with `./mvnw test` (Windows `.\mvnw.cmd test`). Reproduce the real integration tests by launching against a **dedicated disposable test database** and running `python scripts/smoke_test.py http://127.0.0.1:8080` with configured test-admin credentials.
