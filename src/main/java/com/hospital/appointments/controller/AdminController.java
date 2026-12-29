package com.hospital.appointments.controller;

import com.hospital.appointments.dto.AppointmentDtos.*;
import com.hospital.appointments.dto.AuthDtos.UserView;
import com.hospital.appointments.dto.DoctorDtos.*;
import com.hospital.appointments.service.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminService admin;
    private final AppointmentService appointments;
    private final DoctorService doctors;
    public AdminController(AdminService admin,AppointmentService appointments,DoctorService doctors) {
        this.admin=admin;this.appointments=appointments;this.doctors=doctors;
    }
    @GetMapping("/dashboard") public AdminService.Dashboard dashboard() { return admin.dashboard(); }
    @GetMapping("/patients") public List<UserView> patients() { return admin.patients(); }
    @GetMapping("/appointments") public List<AppointmentView> appointments() { return appointments.all(); }
    @GetMapping("/appointments/{id}") public AppointmentView appointment(@PathVariable String id) { return appointments.adminGet(id); }
    @PatchMapping("/appointments/{id}/status") public AppointmentView status(@PathVariable String id,@Valid @RequestBody StatusRequest request) {
        return appointments.adminStatus(id,request.status());
    }
    @GetMapping("/doctors") public List<DoctorView> doctors() { return doctors.all(); }
    @PostMapping("/doctors") @ResponseStatus(HttpStatus.CREATED)
    public DoctorView addDoctor(@Valid @RequestBody DoctorRequest request) { return doctors.add(request); }
    @PutMapping("/doctors/{id}") public DoctorView updateDoctor(@PathVariable String id,@Valid @RequestBody DoctorRequest request) { return doctors.update(id,request); }
}
