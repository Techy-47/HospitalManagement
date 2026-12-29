package com.hospital.appointments.service;

import com.hospital.appointments.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.time.*;
import java.util.ArrayList;
import java.util.List;

@Component
public class SlotPolicy {
    public static final int SLOT_MINUTES = 30;
    public static final int BOOKING_DAYS = 60;
    private final Clock clock;
    private final ZoneId zone;

    public SlotPolicy(Clock clock, @Value("${app.zone}") String zone) {
        this.clock = clock;
        this.zone = ZoneId.of(zone);
    }
    public ZoneId zone() { return zone; }
    public Instant now() { return clock.instant(); }
    public LocalDate today() { return LocalDate.now(clock.withZone(zone)); }
    public void validateDate(LocalDate date) {
        if (date.isBefore(today())) throw ApiException.badRequest("PAST_APPOINTMENT", "Appointments cannot be booked in the past.");
        if (date.isAfter(today().plusDays(BOOKING_DAYS)))
            throw ApiException.badRequest("DATE_OUT_OF_RANGE", "Choose a date within the next 60 days.");
    }
    public List<LocalTime> schedule(LocalDate date) {
        validateDate(date);
        List<LocalTime> slots = new ArrayList<>();
        if (date.getDayOfWeek() == DayOfWeek.SUNDAY) return slots;
        for (LocalTime t=LocalTime.of(9,0); t.isBefore(LocalTime.of(17,0));t=t.plusMinutes(SLOT_MINUTES)) {
            if (!t.isBefore(LocalTime.of(13,0)) && t.isBefore(LocalTime.of(14,0))) continue;
            if (date.atTime(t).atZone(zone).toInstant().isAfter(now())) slots.add(t);
        }
        return slots;
    }
    public Instant requireAvailableTime(LocalDate date, LocalTime time) {
        validateDate(date);
        Instant instant=date.atTime(time).atZone(zone).toInstant();
        if (!instant.isAfter(now())) throw ApiException.badRequest("PAST_APPOINTMENT", "Choose an appointment time in the future.");
        if (!schedule(date).contains(time))
            throw ApiException.badRequest("INVALID_SLOT", "Choose a 30-minute hospital slot, Monday–Saturday, 09:00–17:00 (13:00–14:00 lunch break).");
        return instant;
    }
}
