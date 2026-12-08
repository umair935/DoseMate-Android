package com.dosemate.app.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Calendar;

public class TimeUtilsTest {

    private static long date(int y, int m, int d, int h, int min) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, m - 1, d, h, min, 0);
        return c.getTimeInMillis();
    }

    @Test
    public void formatsAndParsesTimes() {
        assertEquals("08:05", TimeUtils.toHhMm(8, 5));
        assertEquals("20:30", TimeUtils.toHhMm(20, 30));
        assertArrayEquals(new int[]{20, 30}, TimeUtils.parse("20:30"));
    }

    @Test
    public void dayBoundaries() {
        long noon = date(2026, 12, 7, 12, 0);
        assertEquals(date(2026, 12, 7, 0, 0), TimeUtils.startOfDay(noon));
        assertEquals(date(2026, 12, 8, 0, 0) - 1, TimeUtils.endOfDay(noon));
        assertEquals(date(2027, 1, 1, 12, 0), TimeUtils.addDays(noon, 25)); // crosses year end
    }

    @Test
    public void atTime_setsClockOnSameDay() {
        long day = date(2026, 12, 7, 0, 0);
        assertEquals(date(2026, 12, 7, 21, 15), TimeUtils.atTime(day, "21:15"));
    }

    @Test
    public void datePickerConversionRoundTrips() {
        long local = date(2026, 12, 7, 0, 0);
        assertEquals(local, TimeUtils.utcDateToLocal(TimeUtils.localDateToUtc(local)));
    }
}
