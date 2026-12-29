package com.hospital.appointments.service;

import com.hospital.appointments.dto.AuthDtos.UserView;
import com.hospital.appointments.model.*;
import com.hospital.appointments.repository.*;
import org.springframework.stereotype.Service;
import java.time.*;
import java.util.List;

@Service
public class AdminService {
    private final AccountRepository accounts;
    private final DoctorRepository doctors;
    private final AppointmentRepository appointments;
    private final SlotPolicy slots;
    public AdminService(AccountRepository accounts,DoctorRepository doctors,AppointmentRepository appointments,SlotPolicy slots) {
        this.accounts=accounts;this.doctors=doctors;this.appointments=appointments;this.slots=slots;
    }
    public record Dashboard(long patients,long activeDoctors,long totalAppointments,long booked,long completed,
                            long cancelled,long todayBooked) {}
    public Dashboard dashboard() {
        Instant start=slots.today().atStartOfDay(slots.zone()).toInstant();
        Instant end=slots.today().plusDays(1).atStartOfDay(slots.zone()).toInstant();
        return new Dashboard(accounts.countByRole(Role.PATIENT),doctors.countByActiveTrue(),appointments.count(),
                appointments.countByStatus(AppointmentStatus.BOOKED),appointments.countByStatus(AppointmentStatus.COMPLETED),
                appointments.countByStatus(AppointmentStatus.CANCELLED),
                appointments.countByStatusAndStartAtGreaterThanEqualAndStartAtLessThan(AppointmentStatus.BOOKED,start,end));
    }
    public List<UserView> patients() { return accounts.findByRoleOrderByCreatedAtDesc(Role.PATIENT).stream().map(UserView::of).toList(); }
}
