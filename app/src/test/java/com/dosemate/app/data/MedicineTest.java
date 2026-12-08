package com.dosemate.app.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.dosemate.app.util.TimeUtils;

import org.junit.Test;

import java.util.Arrays;
import java.util.Calendar;

public class MedicineTest {

    private static long day(int y, int m, int d) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, m - 1, d);
        return c.getTimeInMillis();
    }

    @Test
    public void timeList_isSortedAndIgnoresBlanks() {
        Medicine m = new Medicine();
        m.times = "20:00, 08:00,,14:00";
        assertEquals(Arrays.asList("08:00", "14:00", "20:00"), m.timeList());
    }

    @Test
    public void fixedCourse_isActiveOnlyInsideDateRange() {
        Medicine m = new Medicine();
        m.startDate = day(2026, 12, 1);
        m.endDate = TimeUtils.addDays(m.startDate, 6);      // 7-day course: 1st..7th
        assertFalse(m.isActiveOn(day(2026, 11, 30)));
        assertTrue(m.isActiveOn(day(2026, 12, 1)));
        assertTrue(m.isActiveOn(day(2026, 12, 7)));
        assertFalse(m.isActiveOn(day(2026, 12, 8)));
    }

    @Test
    public void pausedMedicine_isNeverActive() {
        Medicine m = new Medicine();
        m.startDate = day(2026, 12, 1);
        m.active = false;
        assertFalse(m.isActiveOn(day(2026, 12, 5)));
    }

    @Test
    public void stockFlags() {
        Medicine m = new Medicine();
        assertFalse(m.tracksStock());           // -1 = not tracked
        m.stock = 10;
        m.refillThreshold = 5;
        assertTrue(m.tracksStock());
        assertFalse(m.lowOnStock());
        m.stock = 5;
        assertTrue(m.lowOnStock());
    }
}
