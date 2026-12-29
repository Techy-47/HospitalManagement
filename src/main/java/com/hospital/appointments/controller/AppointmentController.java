package com.hospital.appointments.controller;

import com.hospital.appointments.dto.AppointmentDtos.*;
import com.hospital.appointments.model.Account;
import com.hospital.appointments.service.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {
    private final AppointmentService appointments;
    private final AccountService accounts;
    public AppointmentController(AppointmentService appointments,AccountService accounts) { this.appointments=appointments;this.accounts=accounts; }
    private Account patient(Authentication auth) { return accounts.byEmail(auth.getName()); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public AppointmentView book(Authentication auth,@Valid @RequestBody BookRequest request) { return appointments.book(patient(auth),request); }
    @GetMapping public List<AppointmentView> list(Authentication auth) { return appointments.patientAppointments(patient(auth)); }
    @GetMapping("/{id}") public AppointmentView get(Authentication auth,@PathVariable String id) { return appointments.get(patient(auth),id); }
    @PostMapping("/{id}/cancel") public AppointmentView cancel(Authentication auth,@PathVariable String id) { return appointments.cancel(patient(auth),id); }
    @PatchMapping("/{id}/reschedule")
    public AppointmentView reschedule(Authentication auth,@PathVariable String id,@Valid @RequestBody RescheduleRequest request) {
        return appointments.reschedule(patient(auth),id,request);
    }
}
