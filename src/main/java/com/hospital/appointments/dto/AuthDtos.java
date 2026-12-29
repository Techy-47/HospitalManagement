package com.hospital.appointments.dto;

import com.hospital.appointments.model.Account;
import com.hospital.appointments.model.Role;
import jakarta.validation.constraints.*;

public final class AuthDtos {
    private AuthDtos() {}
    public record RegisterRequest(
            @NotBlank(message="Enter your full name.") @Size(min=2,max=80) String name,
            @NotNull(message="Enter your age.") @Min(1) @Max(120) Integer age,
            @NotBlank(message="Select a gender.") @Pattern(regexp="Male|Female|Other|Prefer not to say",message="Select a valid gender.") String gender,
            @NotBlank(message="Enter a phone number.") @Pattern(regexp="\\+?[0-9]{10,15}",message="Use 10–15 digits, optionally starting with +.") String phone,
            @NotBlank(message="Enter an email.") @Email(message="Enter a valid email.") @Size(max=120) String email,
            @NotBlank(message="Enter a password.") @Size(min=8,max=72,message="Password must contain 8–72 characters.") String password
    ) {}
    public record LoginRequest(
            @NotBlank @Email @Size(max=120) String email,
            @NotBlank @Size(max=72) String password
    ) {}
    public record UserView(String id, String name, Integer age, String gender, String phone, String email, Role role) {
        public static UserView of(Account a) { return new UserView(a.id(),a.name(),a.age(),a.gender(),a.phone(),a.email(),a.role()); }
    }
}
