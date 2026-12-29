package com.hospital.appointments.repository;

import com.hospital.appointments.model.Appointment;
import com.hospital.appointments.model.AppointmentStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import java.time.Instant;
import java.util.List;

public interface AppointmentRepository extends MongoRepository<Appointment, String> {
    List<Appointment> findByPatientIdOrderByStartAtDesc(String patientId);
    List<Appointment> findAllByOrderByStartAtDesc();
    @Query("{'doctorId': ?0, 'status': ?1, 'startAt': {'$gte': ?2, '$lt': ?3}}")
    List<Appointment> findByDoctorIdAndStatusAndStartAtGreaterThanEqualAndStartAtLessThan(
            String doctorId, AppointmentStatus status, Instant from, Instant until);
    boolean existsByDoctorIdAndStatusAndStartAtGreaterThanEqual(String doctorId, AppointmentStatus status, Instant instant);
    long countByStatus(AppointmentStatus status);
    @Query(value="{'status': ?0, 'startAt': {'$gte': ?1, '$lt': ?2}}", count=true)
    long countByStatusAndStartAtGreaterThanEqualAndStartAtLessThan(AppointmentStatus status, Instant from, Instant until);
}
