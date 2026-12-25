package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.LocalDate;

public class HolidayShowTest {

    private static HolidayShow on(String day, String last) {
        return HolidayShow.on(LocalDate.parse(day), last);
    }

    @Test
    public void snowsFromTheEighthOfDecemberToEpiphany() {
        assertEquals(HolidayShow.NONE, on("2026-12-07", null));
        assertEquals(HolidayShow.SNOW, on("2026-12-08", null));
        assertEquals(HolidayShow.SNOW, on("2026-12-31", null));
        assertEquals(HolidayShow.SNOW, on("2027-01-06", null));
        assertEquals(HolidayShow.NONE, on("2027-01-07", null));
        assertEquals(HolidayShow.NONE, on("2027-07-20", null));
    }

    @Test
    public void confettiOnNewYearsDay() {
        assertEquals(HolidayShow.CONFETTI, on("2027-01-01", "2026-12-31"));
    }

    @Test
    public void onceADay() {
        assertEquals(HolidayShow.NONE, on("2026-12-25", "2026-12-25"));
        assertEquals(HolidayShow.SNOW, on("2026-12-25", "2026-12-24"));
        assertEquals(HolidayShow.NONE, on("2027-01-01", "2027-01-01"));
    }

    @Test
    public void greetsAtChristmasAndOnNewYearsDay() {
        assertEquals(0, HolidayShow.greeting(LocalDate.parse("2026-12-23")));
        assertEquals(R.string.merry_christmas, HolidayShow.greeting(LocalDate.parse("2026-12-24")));
        assertEquals(R.string.merry_christmas, HolidayShow.greeting(LocalDate.parse("2026-12-26")));
        assertEquals(0, HolidayShow.greeting(LocalDate.parse("2026-12-27")));
        assertEquals(0, HolidayShow.greeting(LocalDate.parse("2026-12-31")));
        assertEquals(R.string.happy_new_year, HolidayShow.greeting(LocalDate.parse("2027-01-01")));
        assertEquals(0, HolidayShow.greeting(LocalDate.parse("2027-01-02")));
    }
}
