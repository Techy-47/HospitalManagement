package com.hospital.appointments.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("doctors")
public record Doctor(
        @Id String id,
        String name,
        String specialty,
        int experienceYears,
        int consultationFee,
        String bio,
        boolean active,
        @Version Long version
) {}
