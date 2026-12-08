package com.dosemate.app.reminder;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import com.dosemate.app.data.DoseLog;
import com.dosemate.app.data.DoseRepository;
import com.dosemate.app.util.AppExecutors;
import com.dosemate.app.util.Prefs;

/** Handles the Taken / Snooze / Skip buttons on a reminder notification. */
public class DoseActionReceiver extends BroadcastReceiver {

    public static final String ACTION_TAKEN = "com.dosemate.app.action.TAKEN";
    public static final String ACTION_SKIP = "com.dosemate.app.action.SKIP";
    public static final String ACTION_SNOOZE = "com.dosemate.app.action.SNOOZE";
    private static final String EXTRA_MEDICINE_ID = "medicine_id";
    private static final String EXTRA_SCHEDULED_TIME = "scheduled_time";

    public static PendingIntent pending(Context c, String action, long medicineId, long scheduledTime) {
        Intent i = new Intent(c, DoseActionReceiver.class)
                .setAction(action)
                .setData(Uri.parse("dosemate://dose/" + medicineId + "/" + scheduledTime))
                .putExtra(EXTRA_MEDICINE_ID, medicineId)
                .putExtra(EXTRA_SCHEDULED_TIME, scheduledTime);
        return PendingIntent.getBroadcast(c, 0, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        final String action = intent.getAction();
        final long medicineId = intent.getLongExtra(EXTRA_MEDICINE_ID, -1);
        final long scheduledTime = intent.getLongExtra(EXTRA_SCHEDULED_TIME, 0);
        if (action == null || medicineId <= 0) return;

        final Context app = context.getApplicationContext();
        NotificationHelper.cancelDose(app, medicineId, scheduledTime);

        final PendingResult result = goAsync();
        AppExecutors.io(() -> {
            try {
                switch (action) {
                    case ACTION_TAKEN:
                        DoseRepository.recordDose(app, medicineId, scheduledTime, DoseLog.TAKEN);
                        break;
                    case ACTION_SKIP:
                        DoseRepository.recordDose(app, medicineId, scheduledTime, DoseLog.SKIPPED);
                        break;
                    case ACTION_SNOOZE:
                        ReminderScheduler.scheduleSnooze(app, medicineId, scheduledTime,
                                Prefs.getSnoozeMinutes(app));
                        break;
                    default:
                        break;
                }
            } finally {
                result.finish();
            }
        });
    }
}
