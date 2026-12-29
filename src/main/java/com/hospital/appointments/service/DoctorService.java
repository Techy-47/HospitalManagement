package com.hospital.appointments.service;

import com.hospital.appointments.dto.DoctorDtos.*;
import com.hospital.appointments.exception.ApiException;
import com.hospital.appointments.model.*;
import com.hospital.appointments.repository.*;
import org.springframework.stereotype.Service;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DoctorService {
    private final DoctorRepository doctors;
    private final AppointmentRepository appointments;
    private final SlotPolicy slots;
    public DoctorService(DoctorRepository doctors, AppointmentRepository appointments, SlotPolicy slots) {
        this.doctors=doctors;this.appointments=appointments;this.slots=slots;
    }
    public List<DoctorView> active() { return doctors.findByActiveTrueOrderByNameAsc().stream().map(DoctorView::of).toList(); }
    public List<DoctorView> all() { return doctors.findAllByOrderByNameAsc().stream().map(DoctorView::of).toList(); }
    public Doctor require(String id) {
        return doctors.findById(id).orElseThrow(() -> ApiException.notFound("DOCTOR_NOT_FOUND","Doctor not found. Please select another doctor."));
    }
    public Doctor requireActive(String id) {
        Doctor d=require(id);
        if(!d.active()) throw ApiException.conflict("DOCTOR_UNAVAILABLE","This doctor is not currently accepting appointments.");
        return d;
    }
    public SlotsView availability(String id, LocalDate date) {
        Doctor doctor=requireActive(id);
        slots.validateDate(date);
        Instant start=date.atStartOfDay(slots.zone()).toInstant();
        Instant until=date.plusDays(1).atStartOfDay(slots.zone()).toInstant();
        Set<Instant> reserved=appointments.findByDoctorIdAndStatusAndStartAtGreaterThanEqualAndStartAtLessThan(
                doctor.id(),AppointmentStatus.BOOKED,start,until).stream().map(Appointment::startAt).collect(Collectors.toSet());
        List<String> free=slots.schedule(date).stream().filter(t->!reserved.contains(date.atTime(t).atZone(slots.zone()).toInstant())).map(LocalTime::toString).toList();
        return new SlotsView(id,date,slots.zone().toString(),free);
    }
    public DoctorView add(DoctorRequest r) {
        String id="DOC-"+UUID.randomUUID().toString().substring(0,8).toUpperCase(Locale.ROOT);
        return DoctorView.of(doctors.insert(from(id,r,null)));
    }
    public DoctorView update(String id, DoctorRequest r) {
        Doctor existing=require(id);
        if(existing.active() && !r.active() &&
            appointments.existsByDoctorIdAndStatusAndStartAtGreaterThanEqual(id,AppointmentStatus.BOOKED,slots.now()))
            throw ApiException.conflict("DOCTOR_HAS_BOOKINGS","Cancel or reschedule the doctor's upcoming appointments before deactivating them.");
        return DoctorView.of(doctors.save(from(id,r,existing.version())));
    }
    private Doctor from(String id,DoctorRequest r,Long version) {
        if(r.name().strip().length()<2||r.specialty().strip().length()<2)
            throw ApiException.badRequest("INVALID_DOCTOR","Enter a doctor name and specialty.");
        return new Doctor(id,r.name().strip(),r.specialty().strip(),r.experienceYears(),r.consultationFee(),
                r.bio()==null?"":r.bio().strip(),r.active(),version);
    }
}
