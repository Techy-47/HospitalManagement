package com.hospital.appointments.controller;

import com.hospital.appointments.dto.DoctorDtos.*;
import com.hospital.appointments.service.DoctorService;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {
    private final DoctorService doctors;
    public DoctorController(DoctorService doctors) { this.doctors=doctors; }
    @GetMapping public List<DoctorView> list() { return doctors.active(); }
    @GetMapping("/{id}/slots") public SlotsView slots(@PathVariable String id,@RequestParam LocalDate date) {
        return doctors.availability(id,date);
    }
}
