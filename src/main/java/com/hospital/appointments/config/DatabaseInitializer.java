package com.hospital.appointments.config;

import com.hospital.appointments.model.*;
import com.hospital.appointments.repository.*;
import com.hospital.appointments.service.AccountService;
import org.bson.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.PartialIndexFilter;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

@Configuration
public class DatabaseInitializer {
    @Bean Clock clock() { return Clock.systemUTC(); }

    @Bean
    ApplicationRunner initializeDatabase(MongoTemplate mongo, AccountRepository accounts, DoctorRepository doctors,
                                         PasswordEncoder encoder, Clock clock,
                                         @Value("${app.admin.email}") String adminEmail,
                                         @Value("${app.admin.password}") String adminPassword,
                                         @Value("${app.seed-doctors}") boolean seedDoctors) {
        return (ApplicationArguments args) -> {
            // Database-enforced constraints, not an application-only check. Partial indexes apply only to BOOKED.
            mongo.indexOps(Account.class).ensureIndex(new Index().on("email",Direction.ASC).unique().named("uq_account_email"));
            mongo.indexOps(Appointment.class).ensureIndex(new Index().on("doctorId",Direction.ASC).on("startAt",Direction.ASC)
                    .unique().named("uq_doctor_slot").partial(PartialIndexFilter.of(new Document("status","BOOKED"))));
            mongo.indexOps(Appointment.class).ensureIndex(new Index().on("patientId",Direction.ASC).on("startAt",Direction.ASC)
                    .unique().named("uq_patient_slot").partial(PartialIndexFilter.of(new Document("status","BOOKED"))));
            mongo.indexOps(Appointment.class).ensureIndex(new Index().on("patientId",Direction.ASC).on("startAt",Direction.DESC).named("ix_patient_history"));
            mongo.indexOps(Appointment.class).ensureIndex(new Index().on("startAt",Direction.DESC).named("ix_appointment_date"));

            String email=AccountService.normalizeEmail(adminEmail);
            var existing=accounts.findByEmail(email);
            if(existing.isPresent() && existing.get().role()!=Role.ADMIN)
                throw new IllegalStateException("Configured admin email belongs to a patient. Choose a different ADMIN_EMAIL.");
            if(existing.isEmpty()) {
                if(adminPassword.isBlank()) throw new IllegalStateException("First launch requires ADMIN_PASSWORD in .env (at least 8 characters).");
                AccountService.validatePassword(adminPassword);
                accounts.insert(new Account(UUID.randomUUID().toString(),"Hospital Administrator",null,null,null,
                        email,encoder.encode(adminPassword),Role.ADMIN,clock.instant()));
            }
            if(seedDoctors && doctors.count()==0) {
                doctors.insert(List.of(
                    new Doctor("DOC-001","Dr. Aisha Mehta","General Medicine",12,500,"Fictional consultant. General outpatient appointments.",true,null),
                    new Doctor("DOC-002","Dr. Rohan Kapoor","Cardiology",15,900,"Fictional consultant. Cardiology outpatient appointments.",true,null),
                    new Doctor("DOC-003","Dr. Neha Verma","Dermatology",9,650,"Fictional consultant. Dermatology outpatient appointments.",true,null),
                    new Doctor("DOC-004","Dr. Kabir Sharma","Dentistry",10,600,"Fictional consultant. Dental outpatient appointments.",true,null),
                    new Doctor("DOC-005","Dr. Ananya Singh","Orthopedics",14,800,"Fictional consultant. Orthopedic outpatient appointments.",true,null),
                    new Doctor("DOC-006","Dr. Ishaan Rao","Pediatrics",11,700,"Fictional consultant. Pediatric outpatient appointments.",true,null)
                ));
            }
        };
    }
}
