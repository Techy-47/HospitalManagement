package com.hospital.appointments.service;

import com.hospital.appointments.dto.AppointmentDtos.*;
import com.hospital.appointments.exception.*;
import com.hospital.appointments.model.*;
import com.hospital.appointments.repository.AppointmentRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import java.time.*;
import java.util.*;

@Service
public class AppointmentService {
    private final AppointmentRepository appointments;
    private final DoctorService doctors;
    private final SlotPolicy slots;
    public AppointmentService(AppointmentRepository appointments,DoctorService doctors,SlotPolicy slots) {
        this.appointments=appointments;this.doctors=doctors;this.slots=slots;
    }
    public AppointmentView book(Account patient, BookRequest request) {
        Doctor doctor=doctors.requireActive(request.doctorId());
        Instant start=slots.requireAvailableTime(request.date(),request.time());
        Instant now=slots.now();
        String id="APT-"+UUID.randomUUID().toString().replace("-","").substring(0,12).toUpperCase(Locale.ROOT);
        Appointment a=new Appointment(id,patient.id(),patient.name(),doctor.id(),doctor.name(),doctor.specialty(),
                doctor.consultationFee(),start,request.reason()==null?"":request.reason().strip(),
                AppointmentStatus.BOOKED,now,now,null);
        try { return view(appointments.insert(a)); }
        catch(DuplicateKeyException e) { throw bookingConflict(e); }
    }
    public List<AppointmentView> patientAppointments(Account patient) {
        return appointments.findByPatientIdOrderByStartAtDesc(patient.id()).stream().map(this::view).toList();
    }
    public List<AppointmentView> all() {
        return appointments.findAllByOrderByStartAtDesc().stream().map(this::view).toList();
    }
    public AppointmentView get(Account patient,String id) { return view(requireOwned(patient,id)); }
    public AppointmentView adminGet(String id) { return view(require(id)); }
    public AppointmentView cancel(Account patient,String id) {
        Appointment a=requireOwned(patient,id);
        requireUpcoming(a);
        return view(appointments.save(a.transition(AppointmentStatus.CANCELLED,slots.now())));
    }
    public AppointmentView reschedule(Account patient,String id,RescheduleRequest r) {
        Appointment a=requireOwned(patient,id);
        requireUpcoming(a);
        Doctor doctor=doctors.requireActive(r.doctorId());
        Instant start=slots.requireAvailableTime(r.date(),r.time());
        if(doctor.id().equals(a.doctorId())&&start.equals(a.startAt()))
            throw ApiException.badRequest("SAME_SLOT","Select a different appointment slot.");
        try {
            return view(appointments.save(a.reschedule(doctor,start,slots.now())));
        } catch(DuplicateKeyException e) { throw bookingConflict(e); }
    }
    public AppointmentView adminStatus(String id,AppointmentStatus next) {
        Appointment a=require(id);
        if(a.status()!=AppointmentStatus.BOOKED) throw ApiException.conflict("APPOINTMENT_CLOSED","This appointment is already completed or cancelled.");
        if(next==AppointmentStatus.BOOKED) throw ApiException.badRequest("INVALID_STATUS","Choose COMPLETED or CANCELLED.");
        if(next==AppointmentStatus.COMPLETED && a.startAt().isAfter(slots.now()))
            throw ApiException.badRequest("APPOINTMENT_NOT_STARTED","An appointment cannot be marked completed before its scheduled time.");
        return view(appointments.save(a.transition(next,slots.now())));
    }
    private Appointment require(String id) {
        if(id==null || !id.matches("APT-[A-F0-9]{12}")) throw new InvalidAppointmentIdException();
        return appointments.findById(id).orElseThrow(AppointmentNotFoundException::new);
    }
    private Appointment requireOwned(Account patient,String id) {
        Appointment a=require(id);
        if(!a.patientId().equals(patient.id())) throw new AppointmentNotFoundException();
        return a;
    }
    private void requireUpcoming(Appointment a) {
        if(a.status()!=AppointmentStatus.BOOKED) throw ApiException.conflict("APPOINTMENT_CLOSED","Only booked appointments can be changed.");
        if(!a.startAt().isAfter(slots.now())) throw ApiException.conflict("APPOINTMENT_STARTED","This appointment has already started. Contact the hospital.");
    }
    private DuplicateBookingException bookingConflict(DuplicateKeyException e) {
        String message=e.getMessage()==null?"":e.getMessage();
        if(message.contains("uq_doctor_slot")) return new DuplicateBookingException("This doctor has already been booked for the selected slot. Choose another time.");
        if(message.contains("uq_patient_slot")) return new DuplicateBookingException("You already have an appointment at this time. Choose another slot.");
        return new DuplicateBookingException("A conflicting booking already exists. Refresh availability and choose another slot.");
    }
    private AppointmentView view(Appointment a) { return AppointmentView.of(a,slots.zone()); }
}
