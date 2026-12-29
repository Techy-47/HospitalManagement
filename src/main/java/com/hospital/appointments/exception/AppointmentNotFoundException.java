package com.hospital.appointments.exception;

import org.springframework.http.HttpStatus;

public class AppointmentNotFoundException extends ApiException {
    public AppointmentNotFoundException() {
        super(HttpStatus.NOT_FOUND, "APPOINTMENT_NOT_FOUND", "Appointment not found. Check the appointment ID and try again.");
    }
}
