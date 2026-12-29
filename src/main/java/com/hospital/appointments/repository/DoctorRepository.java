package com.hospital.appointments.repository;

import com.hospital.appointments.model.Doctor;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface DoctorRepository extends MongoRepository<Doctor, String> {
    List<Doctor> findByActiveTrueOrderByNameAsc();
    List<Doctor> findAllByOrderByNameAsc();
    long countByActiveTrue();
}
