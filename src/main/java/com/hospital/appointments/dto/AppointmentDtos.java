package com.hospital.appointments.dto;

import com.hospital.appointments.model.Appointment;
import com.hospital.appointments.model.AppointmentStatus;
import jakarta.validation.constraints.*;
import java.time.*;

public final class AppointmentDtos {
    private AppointmentDtos() {}
    public record BookRequest(
            @NotBlank(message="Select a doctor.") @Size(max=40) String doctorId,
            @NotNull(message="Select a date.") LocalDate date,
            @NotNull(message="Select a time slot.") LocalTime time,
            @Size(max=250,message="Reason must be at most 250 characters.") String reason) {}
    public record RescheduleRequest(
            @NotBlank @Size(max=40) String doctorId,
            @NotNull LocalDate date,
            @NotNull LocalTime time) {}
    public record StatusRequest(@NotNull AppointmentStatus status) {}
    public record AppointmentView(
            String id,String patientId,String patientName,String doctorId,String doctorName,String specialty,
            int consultationFee, LocalDate date,String time,Instant startAt,String reason,AppointmentStatus status,
            Instant createdAt,Instant updatedAt) {
        public static AppointmentView of(Appointment a, ZoneId zone) {
            ZonedDateTime start=a.startAt().atZone(zone);
            return new AppointmentView(a.id(),a.patientId(),a.patientName(),a.doctorId(),a.doctorName(),a.specialty(),
                    a.consultationFee(),start.toLocalDate(),start.toLocalTime().toString(),a.startAt(),a.reason(),a.status(),
                    a.createdAt(),a.updatedAt());
        }
    }
}
