package com.dosemate.app.reminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;

import com.dosemate.app.data.AppDatabase;
import com.dosemate.app.data.Medicine;
import com.dosemate.app.util.AppExecutors;
import com.dosemate.app.util.Prefs;
import com.dosemate.app.util.TimeUtils;

import java.util.List;

/**
 * One repeating "slot" alarm per reminder time of each medicine. When a slot fires,
 * ReminderReceiver shows the notification and books the next occurrence.
 */
public final class ReminderScheduler {

    public static final int MAX_TIMES_PER_MEDICINE = 6;

    static final String ACTION_REMIND = "com.dosemate.app.action.REMIND";
    static final String ACTION_SNOOZED = "com.dosemate.app.action.SNOOZED";
    static final String EXTRA_MEDICINE_ID = "medicine_id";
    static final String EXTRA_SCHEDULED_TIME = "scheduled_time";

    private ReminderScheduler() { }

    public static void scheduleAllAsync(Context c, long userId) {
        Context app = c.getApplicationContext();
        AppExecutors.io(() -> scheduleAll(app, userId));
    }

    public static void cancelAllAsync(Context c, long userId) {
        Context app = c.getApplicationContext();
        AppExecutors.io(() -> cancelAll(app, userId));
    }

    /** Background thread only. */
    public static void scheduleAll(Context c, long userId) {
        if (userId <= 0) return;
        List<Medicine> meds = AppDatabase.get(c).medicineDao().getAll(userId);
        for (Medicine m : meds) schedule(c, m);
    }

    /** Background thread only. */
    public static void cancelAll(Context c, long userId) {
        if (userId <= 0) return;
        List<Medicine> meds = AppDatabase.get(c).medicineDao().getAll(userId);
        for (Medicine m : meds) cancel(c, m.id);
    }

    /** Cancels and re-books every reminder time of this medicine. */
    public static void schedule(Context c, Medicine m) {
        cancel(c, m.id);
        if (!m.active || !Prefs.remindersEnabled(c)) return;

        List<String> times = m.timeList();
        long now = System.currentTimeMillis();
        for (int i = 0; i < times.size() && i < MAX_TIMES_PER_MEDICINE; i++) {
            long next = nextTrigger(m, times.get(i), now);
            if (next > 0) {
                PendingIntent pi = slotIntent(c, m.id, i, next, PendingIntent.FLAG_UPDATE_CURRENT);
                setAlarm(c, pi, next);
            }
        }
    }

    public static void cancel(Context c, long medicineId) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        for (int i = 0; i < MAX_TIMES_PER_MEDICINE; i++) {
            PendingIntent pi = slotIntent(c, medicineId, i, 0, PendingIntent.FLAG_NO_CREATE);
            if (pi != null) {
                if (am != null) am.cancel(pi);
                pi.cancel();
            }
        }
    }

    public static void scheduleSnooze(Context c, long medicineId, long scheduledTime, int minutes) {
        Intent i = new Intent(c, ReminderReceiver.class)
                .setAction(ACTION_SNOOZED)
                .setData(Uri.parse("dosemate://snooze/" + medicineId + "/" + scheduledTime))
                .putExtra(EXTRA_MEDICINE_ID, medicineId)
                .putExtra(EXTRA_SCHEDULED_TIME, scheduledTime);
        PendingIntent pi = PendingIntent.getBroadcast(c, 0, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        setAlarm(c, pi, System.currentTimeMillis() + minutes * TimeUtils.MINUTE);
    }

    /** Next time (after now) this reminder should ring, or -1 if the course is over. */
    static long nextTrigger(Medicine m, String hhmm, long now) {
        long firstDay = Math.max(TimeUtils.startOfDay(now), TimeUtils.startOfDay(m.startDate));
        for (int k = 0; k < 3; k++) {
            long candidate = TimeUtils.atTime(TimeUtils.addDays(firstDay, k), hhmm);
            if (candidate > now) {
                if (m.endDate > 0 && candidate > TimeUtils.endOfDay(m.endDate)) return -1;
                return candidate;
            }
        }
        return -1;
    }

    private static PendingIntent slotIntent(Context c, long medicineId, int slot, long triggerAt, int flags) {
        Intent i = new Intent(c, ReminderReceiver.class)
                .setAction(ACTION_REMIND)
                .setData(Uri.parse("dosemate://alarm/" + medicineId + "/" + slot))
                .putExtra(EXTRA_MEDICINE_ID, medicineId)
                .putExtra(EXTRA_SCHEDULED_TIME, triggerAt);
        return PendingIntent.getBroadcast(c, 0, i, flags | PendingIntent.FLAG_IMMUTABLE);
    }

    public static boolean canScheduleExact(Context c) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true;
        AlarmManager am = c.getSystemService(AlarmManager.class);
        return am != null && am.canScheduleExactAlarms();
    }

    private static void setAlarm(Context c, PendingIntent pi, long triggerAt) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) return;
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            } else {
                // Without exact-alarm access the system may deliver a few minutes late.
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
        }
    }
}
