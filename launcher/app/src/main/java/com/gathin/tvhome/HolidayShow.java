package com.gathin.tvhome;

import java.time.LocalDate;
import java.time.Month;

/** The winter holidays on Home: a few seconds of snow the first time it opens each day, confetti on New Year's Day. */
enum HolidayShow {
    NONE, SNOW, CONFETTI;

    /** From 8 December to 6 January, the Italian holidays. {@code lastDay}: when it last played (ISO date), or null. */
    static HolidayShow on(LocalDate today, String lastDay) {
        if (today.toString().equals(lastDay)) return NONE;
        Month month = today.getMonth();
        int day = today.getDayOfMonth();
        if (month == Month.JANUARY && day == 1) return CONFETTI;
        return month == Month.DECEMBER && day >= 8 || month == Month.JANUARY && day <= 6 ? SNOW : NONE;
    }

    /** The greeting that replaces "Good evening" from Christmas Eve to 26 December and on New Year's Day, or 0. */
    static int greeting(LocalDate today) {
        int day = today.getDayOfMonth();
        if (today.getMonth() == Month.DECEMBER && day >= 24 && day <= 26) return R.string.merry_christmas;
        return today.getDayOfYear() == 1 ? R.string.happy_new_year : 0;
    }
}
