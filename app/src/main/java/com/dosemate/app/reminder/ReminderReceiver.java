package com.dosemate.app.reminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.dosemate.app.data.AppDatabase;
import com.dosemate.app.data.Medicine;
import com.dosemate.app.util.AppExecutors;
import com.dosemate.app.util.Prefs;

/** Fires at a reminder time (or after a snooze) and shows the dose notification. */
public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        final String action = intent.getAction();
        final long medicineId = intent.getLongExtra(ReminderScheduler.EXTRA_MEDICINE_ID, -1);
        final long scheduledTime = intent.getLongExtra(ReminderScheduler.EXTRA_SCHEDULED_TIME, 0);
        if (medicineId <= 0 || scheduledTime <= 0) return;

        final Context app = context.getApplicationContext();
        final PendingResult result = goAsync();
        AppExecutors.io(() -> {
            try {
                AppDatabase db = AppDatabase.get(app);
                Medicine m = db.medicineDao().getById(medicineId);
                if (m == null) return;

                // Book the next occurrence of this slot first.
                if (ReminderScheduler.ACTION_REMIND.equals(action)) {
                    ReminderScheduler.schedule(app, m);
                }

                if (!m.active || m.userId != Prefs.getUserId(app) || !Prefs.remindersEnabled(app)) return;
                // Already marked in the app? Then stay quiet.
                if (db.doseLogDao().find(medicineId, scheduledTime) != null) return;

                NotificationHelper.showDoseReminder(app, m, scheduledTime);
            } finally {
                result.finish();
            }
        });
    }
}
