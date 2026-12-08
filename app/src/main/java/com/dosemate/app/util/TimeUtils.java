package com.dosemate.app.util;

import android.content.Context;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Date/time helpers. Times of day are stored as "HH:mm" strings (24-hour). */
public final class TimeUtils {

    public static final long MINUTE = 60_000L;
    public static final long HOUR = 60 * MINUTE;
    /** How long after the scheduled time a dose counts as "missed". */
    public static final long MISSED_AFTER = HOUR;

    private TimeUtils() { }

    public static int[] parse(String hhmm) {
        String[] p = hhmm.trim().split(":");
        return new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1])};
    }

    public static String toHhMm(int hour, int minute) {
        return String.format(Locale.US, "%02d:%02d", hour, minute);
    }

    public static long startOfDay(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long endOfDay(long millis) {
        return addDays(startOfDay(millis), 1) - 1;
    }

    public static long addDays(long millis, int days) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        c.add(Calendar.DAY_OF_YEAR, days);
        return c.getTimeInMillis();
    }

    /** The given day at hour:minute (local time). */
    public static long atTime(long dayMillis, int hour, int minute) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(dayMillis);
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long atTime(long dayMillis, String hhmm) {
        int[] t = parse(hhmm);
        return atTime(dayMillis, t[0], t[1]);
    }

    /** Formats using the phone's 12/24-hour setting. */
    public static String formatTime(Context ctx, long millis) {
        return android.text.format.DateFormat.getTimeFormat(ctx).format(new Date(millis));
    }

    public static String formatTime(Context ctx, String hhmm) {
        return formatTime(ctx, atTime(System.currentTimeMillis(), hhmm));
    }

    public static String formatDate(long millis) {
        return java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(new Date(millis));
    }

    public static String formatFullDate(long millis) {
        return new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(new Date(millis));
    }

    public static String formatDayShort(long millis) {
        return new SimpleDateFormat("EEE", Locale.getDefault()).format(new Date(millis));
    }

    public static boolean is24Hour(Context ctx) {
        return android.text.format.DateFormat.is24HourFormat(ctx);
    }

    /** MaterialDatePicker works in UTC midnight; convert to local midnight of the same date. */
    public static long utcDateToLocal(long utcMillis) {
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.setTimeInMillis(utcMillis);
        Calendar local = Calendar.getInstance();
        local.clear();
        local.set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH));
        return local.getTimeInMillis();
    }

    public static long localDateToUtc(long localMillis) {
        Calendar local = Calendar.getInstance();
        local.setTimeInMillis(localMillis);
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.clear();
        utc.set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH));
        return utc.getTimeInMillis();
    }
}
