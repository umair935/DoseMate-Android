package com.dosemate.app.reminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.dosemate.app.util.AppExecutors;
import com.dosemate.app.util.Prefs;

/** Alarms are wiped on reboot, app update or clock change; book them again. */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        final Context app = context.getApplicationContext();
        final long userId = Prefs.getUserId(app);
        if (userId <= 0) return;

        final PendingResult result = goAsync();
        AppExecutors.io(() -> {
            try {
                ReminderScheduler.scheduleAll(app, userId);
            } finally {
                result.finish();
            }
        });
    }
}
