# REST API reference

Base URL: `http://localhost:8080`. Responses are JSON. The UI sends requests automatically, maintaining the session cookie and CSRF token. For Postman or command-line tests:

1. GET `/api/auth/csrf`. Save both its returned JSON token and the session cookie.
2. For every POST, PUT or PATCH, send that cookie and the response's `headerName` (typically X-CSRF-TOKEN) with its token value. GET only needs the authentication cookie where applicable.
3. POST `/api/auth/login` with credentials. Store the rotated session cookie. Obtain a fresh CSRF token if needed.
4. Never share session cookies, passwords or live database credentials.

### Registration (201)

```http
POST /api/auth/register
Content-Type: application/json
```

```json
{
  "name": "Demo Patient",
  "age": 21,
  "gender": "Prefer not to say",
  "phone": "9999999999",
  "email": "demo@example.test",
  "password": "DemoPassword123!"
}
```

Successful response includes id, name, age, gender, phone, email, and role. Never passwordHash.

### Login (200)

```json
{"email":"demo@example.test","password":"DemoPassword123!"}
```

`POST /api/auth/login` establishes an HTTP session. `GET /api/auth/me` returns the signed-in account. `POST /api/auth/logout` invalidates the session.

### Doctor availability (200)

```http
GET /api/doctors
GET /api/doctors/DOC-001/slots?date=2027-01-05
```

Choose an actual future date within 60 days, not a fixed date in this example. Response contains doctorId, date, timeZone and slot strings (e.g. "09:00").

### Book an appointment (201; patient)

```http
POST /api/appointments
Content-Type: application/json
```

```json
{"doctorId":"DOC-001","date":"2027-01-05","time":"09:30","reason":"Synthetic demo visit"}
```

Use a currently available date and time. Response includes a generated appointment ID in the format APT-XXXXXXXXXXXX (12 uppercase hexadecimal characters), patient, doctor, date/time, startAt, fee, status and timestamps.

### List, lookup, cancel and reschedule

```http
GET /api/appointments
GET /api/appointments/APT-ABCDEF123456
POST /api/appointments/APT-ABCDEF123456/cancel
PATCH /api/appointments/APT-ABCDEF123456/reschedule
```

Replace the example ID with the ID returned by your booking. Reschedule JSON:

```json
{"doctorId":"DOC-002","date":"2027-01-06","time":"10:00"}
```

Only future BOOKED appointments can be modified by the owner. The same appointment document/ID is retained during rescheduling.

### Admin

Use configured `ADMIN_EMAIL` and `ADMIN_PASSWORD` when signing in.

```http
GET /api/admin/dashboard
GET /api/admin/patients
GET /api/admin/appointments
GET /api/admin/appointments/{id}
PATCH /api/admin/appointments/{id}/status
GET /api/admin/doctors
POST /api/admin/doctors
PUT /api/admin/doctors/{id}
```

Update status JSON: `{"status":"CANCELLED"}` or `{"status":"COMPLETED"}`. Completion is allowed only after the appointment begins. Terminal appointments cannot be reopened.

Add/edit doctor JSON:

```json
{
  "name":"Dr. Demo",
  "specialty":"General Medicine",
  "experienceYears":8,
  "consultationFee":500,
  "bio":"Fictional hospital specialist",
  "active":true
}
```

A doctor with upcoming bookings cannot be deactivated until those bookings are handled.

### Error examples

Duplicate:
```json
{
  "status":409,
  "code":"DUPLICATE_BOOKING",
  "message":"This doctor has already been booked for the selected slot. Choose another time.",
  "fieldErrors":{}
}
```

Malformed appointment ID:
```json
{
  "status":400,
  "code":"INVALID_APPOINTMENT_ID",
  "message":"Invalid appointment ID. Use a valid ID in the format APT-XXXXXXXXXXXX.",
  "fieldErrors":{}
}
```

Unknown ID or other patient's appointment:
```json
{
  "status":404,
  "code":"APPOINTMENT_NOT_FOUND",
  "message":"Appointment not found. Check the appointment ID and try again.",
  "fieldErrors":{}
}
```

The API includes timestamp and path in application error responses. Security filter errors contain status, code and message. User-facing fields may carry validation-specific errors. No stack trace, database URI or raw password is exposed.
