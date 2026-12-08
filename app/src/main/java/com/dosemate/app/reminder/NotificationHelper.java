package com.dosemate.app.reminder;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.text.TextUtils;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.dosemate.app.R;
import com.dosemate.app.data.Medicine;
import com.dosemate.app.ui.main.MainActivity;
import com.dosemate.app.util.Prefs;
import com.dosemate.app.util.TimeUtils;

public final class NotificationHelper {

    public static final String CHANNEL_REMINDERS = "dose_reminders";
    public static final String CHANNEL_REFILL = "refill_alerts";
    private static final String TAG_REFILL = "refill";

    private NotificationHelper() { }

    public static void createChannels(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;

        NotificationChannel reminders = new NotificationChannel(CHANNEL_REMINDERS,
                c.getString(R.string.channel_reminders), NotificationManager.IMPORTANCE_HIGH);
        reminders.setDescription(c.getString(R.string.channel_reminders_desc));
        reminders.enableVibration(true);
        nm.createNotificationChannel(reminders);

        NotificationChannel refill = new NotificationChannel(CHANNEL_REFILL,
                c.getString(R.string.channel_refill), NotificationManager.IMPORTANCE_DEFAULT);
        refill.setDescription(c.getString(R.string.channel_refill_desc));
        nm.createNotificationChannel(refill);
    }

    public static boolean canNotify(Context c) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return NotificationManagerCompat.from(c).areNotificationsEnabled();
    }

    public static int doseNotificationId(long medicineId, long scheduledTime) {
        return (int) ((medicineId * 7919L + scheduledTime / TimeUtils.MINUTE) & 0x7fffffff);
    }

    @SuppressLint("MissingPermission") // checked in canNotify()
    public static void showDoseReminder(Context c, Medicine m, long scheduledTime) {
        if (!canNotify(c)) return;
        int id = doseNotificationId(m.id, scheduledTime);

        Intent open = new Intent(c, MainActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentPi = PendingIntent.getActivity(c, id, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        String text = c.getString(R.string.notif_text, m.dosage, m.form,
                TimeUtils.formatTime(c, scheduledTime));
        String big = TextUtils.isEmpty(m.notes) ? text : text + "\n" + m.notes;

        NotificationCompat.Builder b = new NotificationCompat.Builder(c, CHANNEL_REMINDERS)
                .setSmallIcon(R.drawable.ic_stat_pill)
                .setColor(ContextCompat.getColor(c, R.color.brand))
                .setContentTitle(c.getString(R.string.notif_title, m.name))
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(big))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setWhen(scheduledTime)
                .setShowWhen(true)
                .setContentIntent(contentPi)
                .addAction(R.drawable.ic_check, c.getString(R.string.action_taken),
                        DoseActionReceiver.pending(c, DoseActionReceiver.ACTION_TAKEN, m.id, scheduledTime))
                .addAction(R.drawable.ic_schedule,
                        c.getString(R.string.action_snooze_fmt, Prefs.getSnoozeMinutes(c)),
                        DoseActionReceiver.pending(c, DoseActionReceiver.ACTION_SNOOZE, m.id, scheduledTime))
                .addAction(R.drawable.ic_close, c.getString(R.string.action_skip),
                        DoseActionReceiver.pending(c, DoseActionReceiver.ACTION_SKIP, m.id, scheduledTime));

        NotificationManagerCompat.from(c).notify(id, b.build());
    }

    @SuppressLint("MissingPermission") // checked in canNotify()
    public static void showRefillReminder(Context c, Medicine m) {
        if (!canNotify(c)) return;
        Intent open = new Intent(c, MainActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, (int) m.id, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder b = new NotificationCompat.Builder(c, CHANNEL_REFILL)
                .setSmallIcon(R.drawable.ic_stat_pill)
                .setColor(ContextCompat.getColor(c, R.color.warning))
                .setContentTitle(c.getString(R.string.refill_title, m.name))
                .setContentText(c.getResources().getQuantityString(R.plurals.refill_text, m.stock, m.stock))
                .setAutoCancel(true)
                .setContentIntent(pi);
        NotificationManagerCompat.from(c).notify(TAG_REFILL, (int) m.id, b.build());
    }

    public static void cancelDose(Context c, long medicineId, long scheduledTime) {
        NotificationManagerCompat.from(c).cancel(doseNotificationId(medicineId, scheduledTime));
    }
}
