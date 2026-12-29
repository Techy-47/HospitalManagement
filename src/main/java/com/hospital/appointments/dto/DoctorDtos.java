package com.hospital.appointments.dto;

import com.hospital.appointments.model.Doctor;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public final class DoctorDtos {
    private DoctorDtos() {}
    public record DoctorRequest(
            @NotBlank @Size(min=2,max=80) String name,
            @NotBlank @Size(min=2,max=80) String specialty,
            @NotNull @Min(0) @Max(65) Integer experienceYears,
            @NotNull @Min(0) @Max(100000) Integer consultationFee,
            @Size(max=400) String bio,
            @NotNull Boolean active
    ) {}
    public record DoctorView(String id, String name, String specialty, int experienceYears,
                             int consultationFee, String bio, boolean active) {
        public static DoctorView of(Doctor d) { return new DoctorView(d.id(),d.name(),d.specialty(),d.experienceYears(),d.consultationFee(),d.bio(),d.active()); }
    }
    public record SlotsView(String doctorId, LocalDate date, String timeZone, List<String> slots) {}
}
