package com.hospital.appointments.exception;

import org.springframework.http.HttpStatus;

/** A selected doctor/patient is already reserved for the requested slot. */
public class DuplicateBookingException extends ApiException {
    public DuplicateBookingException(String message) {
        super(HttpStatus.CONFLICT, "DUPLICATE_BOOKING", message);
    }
}
