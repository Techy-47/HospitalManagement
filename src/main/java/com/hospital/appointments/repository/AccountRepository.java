package com.hospital.appointments.repository;

import com.hospital.appointments.model.Account;
import com.hospital.appointments.model.Role;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;
import java.util.List;

public interface AccountRepository extends MongoRepository<Account, String> {
    Optional<Account> findByEmail(String email);
    long countByRole(Role role);
    List<Account> findByRoleOrderByCreatedAtDesc(Role role);
}
