package com.hospital.appointments.service;

import com.hospital.appointments.exception.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

class SlotPolicyTest {
    // Monday 5 January 2026, 08:30 India Standard Time
    private SlotPolicy policy;
    @BeforeEach void setup() {
        policy=new SlotPolicy(Clock.fixed(Instant.parse("2026-01-05T03:00:00Z"),ZoneOffset.UTC),"Asia/Kolkata");
    }
    @Test void weekdaysHaveFourteenHalfHourSlotsExcludingLunch() {
        var times=policy.schedule(LocalDate.of(2026,1,5));
        assertEquals(14,times.size());
        assertEquals(LocalTime.of(9,0),times.getFirst());
        assertEquals(LocalTime.of(16,30),times.getLast());
        assertFalse(times.contains(LocalTime.of(13,0)));
        assertFalse(times.contains(LocalTime.of(13,30)));
    }
    @Test void sundayHasNoSlots() { assertTrue(policy.schedule(LocalDate.of(2026,1,11)).isEmpty()); }
    @Test void rejectsPastDay() {
        var ex=assertThrows(ApiException.class,()->policy.requireAvailableTime(LocalDate.of(2026,1,4),LocalTime.of(10,0)));
        assertEquals("PAST_APPOINTMENT",ex.getCode());
    }
    @Test void rejectsPastTime() {
        var ex=assertThrows(ApiException.class,()->policy.requireAvailableTime(LocalDate.of(2026,1,5),LocalTime.of(8,0)));
        assertEquals("PAST_APPOINTMENT",ex.getCode());
    }
    @Test void rejectsLunch() {
        var ex=assertThrows(ApiException.class,()->policy.requireAvailableTime(LocalDate.of(2026,1,5),LocalTime.of(13,0)));
        assertEquals("INVALID_SLOT",ex.getCode());
    }
    @Test void rejectsOffGridSlot() {
        var ex=assertThrows(ApiException.class,()->policy.requireAvailableTime(LocalDate.of(2026,1,6),LocalTime.of(9,15)));
        assertEquals("INVALID_SLOT",ex.getCode());
    }
    @Test void convertsISTToUtc() {
        assertEquals(Instant.parse("2026-01-05T03:30:00Z"),policy.requireAvailableTime(LocalDate.of(2026,1,5),LocalTime.of(9,0)));
    }
    @Test void rejectsBeyondSixtyDays() {
        var ex=assertThrows(ApiException.class,()->policy.schedule(policy.today().plusDays(61)));
        assertEquals("DATE_OUT_OF_RANGE",ex.getCode());
    }
}
