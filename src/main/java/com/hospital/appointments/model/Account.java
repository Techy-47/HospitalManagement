package com.hospital.appointments.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Document("accounts")
public record Account(
        @Id String id,
        String name,
        Integer age,
        String gender,
        String phone,
        String email,
        String passwordHash,
        Role role,
        Instant createdAt
) {}
