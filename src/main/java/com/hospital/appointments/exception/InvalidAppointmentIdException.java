package com.hospital.appointments.exception;

import org.springframework.http.HttpStatus;

/** Distinguishes malformed appointment identifiers from missing bookings. */
public class InvalidAppointmentIdException extends ApiException {
    public InvalidAppointmentIdException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_APPOINTMENT_ID",
                "Invalid appointment ID. Use a valid ID in the format APT-XXXXXXXXXXXX.");
    }
}
