package com.hospital.appointments.service;

import com.hospital.appointments.dto.AppointmentDtos.*;
import com.hospital.appointments.exception.*;
import com.hospital.appointments.model.*;
import com.hospital.appointments.repository.AppointmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import java.time.*;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AppointmentServiceTest {
    private final Instant now=Instant.parse("2026-01-05T03:00:00Z");
    private final Account patient=new Account("patient-1","Demo Patient",25,"Other","1234567890","a@example.test","",Role.PATIENT,now);
    private final Doctor doctor=new Doctor("DOC-001","Dr Demo","General Medicine",5,500,"",true,0L);
    private AppointmentRepository repository;
    private DoctorService doctors;
    private AppointmentService service;
    @BeforeEach void setup(){
        repository=mock(AppointmentRepository.class);
        doctors=mock(DoctorService.class);
        SlotPolicy slots=new SlotPolicy(Clock.fixed(now,ZoneOffset.UTC),"Asia/Kolkata");
        service=new AppointmentService(repository,doctors,slots);
        when(doctors.requireActive(doctor.id())).thenReturn(doctor);
    }
    private BookRequest request(){return new BookRequest(doctor.id(),LocalDate.of(2026,1,5),LocalTime.of(10,0),"Demo");}
    @Test void booksWithGeneratedIdAndServerFee(){
        when(repository.insert(any(Appointment.class))).thenAnswer(i->i.getArgument(0));
        var result=service.book(patient,request());
        assertTrue(result.id().matches("APT-[A-F0-9]{12}"));
        assertEquals(500,result.consultationFee());assertEquals(AppointmentStatus.BOOKED,result.status());
    }
    @Test void mapsDuplicateDoctorToMeaningfulException(){
        when(repository.insert(any(Appointment.class))).thenThrow(new DuplicateKeyException("uq_doctor_slot"));
        var ex=assertThrows(DuplicateBookingException.class,()->service.book(patient,request()));
        assertTrue(ex.getMessage().contains("doctor"));assertEquals("DUPLICATE_BOOKING",ex.getCode());
    }
    @Test void mapsDuplicatePatientToMeaningfulException(){
        when(repository.insert(any(Appointment.class))).thenThrow(new DuplicateKeyException("uq_patient_slot"));
        var ex=assertThrows(DuplicateBookingException.class,()->service.book(patient,request()));
        assertTrue(ex.getMessage().contains("already have"));
    }
    @Test void malformedIdentifierProducesCustomException(){
        assertThrows(InvalidAppointmentIdException.class,()->service.get(patient,"wrong"));
        verifyNoInteractions(repository);
    }
    @Test void validButAbsentIdIsNotFound(){
        when(repository.findById("APT-123456ABCDEF")).thenReturn(Optional.empty());
        assertThrows(AppointmentNotFoundException.class,()->service.get(patient,"APT-123456ABCDEF"));
    }
    @Test void doesNotDiscloseOtherPatientsAppointments(){
        var a=new Appointment("APT-123456ABCDEF","other","Someone Else",doctor.id(),doctor.name(),doctor.specialty(),500,
                now.plusSeconds(10000),"",AppointmentStatus.BOOKED,now,now,0L);
        when(repository.findById(a.id())).thenReturn(Optional.of(a));
        assertThrows(AppointmentNotFoundException.class,()->service.get(patient,a.id()));
    }
}
