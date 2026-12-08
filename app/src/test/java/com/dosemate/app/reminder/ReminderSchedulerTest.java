package com.dosemate.app.reminder;

import static org.junit.Assert.assertEquals;

import com.dosemate.app.data.Medicine;
import com.dosemate.app.util.TimeUtils;

import org.junit.Test;

import java.util.Calendar;

public class ReminderSchedulerTest {

    private static long at(int y, int m, int d, int h, int min) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, m - 1, d, h, min, 0);
        return c.getTimeInMillis();
    }

    private static Medicine med(long start, long end) {
        Medicine m = new Medicine();
        m.startDate = start;
        m.endDate = end;
        m.times = "08:00,20:00";
        return m;
    }

    @Test
    public void laterToday_ifTimeNotPassed() {
        Medicine m = med(at(2026, 12, 1, 0, 0), 0);
        long now = at(2026, 12, 7, 10, 0);
        assertEquals(at(2026, 12, 7, 20, 0), ReminderScheduler.nextTrigger(m, "20:00", now));
    }

    @Test
    public void tomorrow_ifTimeAlreadyPassed() {
        Medicine m = med(at(2026, 12, 1, 0, 0), 0);
        long now = at(2026, 12, 7, 10, 0);
        assertEquals(at(2026, 12, 8, 8, 0), ReminderScheduler.nextTrigger(m, "08:00", now));
    }

    @Test
    public void waitsForFutureStartDate() {
        Medicine m = med(at(2026, 12, 10, 0, 0), 0);
        long now = at(2026, 12, 7, 10, 0);
        assertEquals(at(2026, 12, 10, 8, 0), ReminderScheduler.nextTrigger(m, "08:00", now));
    }

    @Test
    public void noAlarmAfterCourseEnds() {
        long start = at(2026, 12, 1, 0, 0);
        Medicine m = med(start, TimeUtils.addDays(start, 6)); // ends 7 Dec
        long now = at(2026, 12, 7, 21, 0);                     // last dose of course passed
        assertEquals(-1, ReminderScheduler.nextTrigger(m, "20:00", now));
    }
}
