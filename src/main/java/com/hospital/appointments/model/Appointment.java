package com.hospital.appointments.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Document("appointments")
public record Appointment(
        @Id String id,
        String patientId,
        String patientName,
        String doctorId,
        String doctorName,
        String specialty,
        int consultationFee,
        Instant startAt,
        String reason,
        AppointmentStatus status,
        Instant createdAt,
        Instant updatedAt,
        @Version Long version
) {
    public Appointment reschedule(Doctor doctor, Instant newStart, Instant now) {
        return new Appointment(id, patientId, patientName, doctor.id(), doctor.name(), doctor.specialty(),
                doctor.consultationFee(), newStart, reason, status, createdAt, now, version);
    }
    public Appointment transition(AppointmentStatus next, Instant now) {
        return new Appointment(id, patientId, patientName, doctorId, doctorName, specialty,
                consultationFee, startAt, reason, next, createdAt, now, version);
    }
}
