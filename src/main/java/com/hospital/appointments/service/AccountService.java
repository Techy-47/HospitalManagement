package com.hospital.appointments.service;

import com.hospital.appointments.dto.AuthDtos.RegisterRequest;
import com.hospital.appointments.dto.AuthDtos.UserView;
import com.hospital.appointments.exception.ApiException;
import com.hospital.appointments.model.Account;
import com.hospital.appointments.model.Role;
import com.hospital.appointments.repository.AccountRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Locale;
import java.util.UUID;

@Service
public class AccountService {
    private final AccountRepository accounts;
    private final PasswordEncoder encoder;
    private final Clock clock;
    public AccountService(AccountRepository accounts, PasswordEncoder encoder, Clock clock) {
        this.accounts=accounts;this.encoder=encoder;this.clock=clock;
    }
    public static String normalizeEmail(String email) { return email.strip().toLowerCase(Locale.ROOT); }
    public static void validatePassword(String password) {
        if(password.length()<8 || password.getBytes(StandardCharsets.UTF_8).length>72)
            throw ApiException.badRequest("INVALID_PASSWORD","Use a password of at least 8 characters and no more than 72 UTF-8 bytes.");
    }
    public UserView register(RegisterRequest r) {
        validatePassword(r.password());
        if(r.name().strip().length()<2) throw ApiException.badRequest("INVALID_NAME", "Enter a full name of at least two characters.");
        String email=normalizeEmail(r.email());
        if (accounts.findByEmail(email).isPresent()) throw duplicate();
        Account a=new Account(UUID.randomUUID().toString(),r.name().strip(),r.age(),r.gender(),
                r.phone().strip(),email,encoder.encode(r.password()),Role.PATIENT,clock.instant());
        try { return UserView.of(accounts.insert(a)); }
        catch(DuplicateKeyException e) { throw duplicate(); }
    }
    public Account byEmail(String email) {
        return accounts.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED,"UNAUTHENTICATED","Please sign in again."));
    }
    private ApiException duplicate() {
        return ApiException.conflict("EMAIL_ALREADY_REGISTERED","This email is already registered. Please sign in instead.");
    }
}
