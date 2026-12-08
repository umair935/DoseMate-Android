package com.dosemate.app.data;

import android.content.Context;

import com.dosemate.app.reminder.NotificationHelper;

/**
 * Recording a dose also keeps the pill stock in sync and raises a refill alert.
 * All methods do database work: call them from a background thread.
 */
public final class DoseRepository {

    private DoseRepository() { }

    public static void recordDose(Context ctx, long medicineId, long scheduledTime, int status) {
        AppDatabase db = AppDatabase.get(ctx);
        final Medicine[] lowStock = {null};

        db.runInTransaction(() -> {
            Medicine m = db.medicineDao().getById(medicineId);
            if (m == null) return;

            DoseLog existing = db.doseLogDao().find(medicineId, scheduledTime);
            boolean wasTaken = existing != null && existing.status == DoseLog.TAKEN;

            DoseLog log = existing != null ? existing : new DoseLog();
            log.medicineId = medicineId;
            log.userId = m.userId;
            log.medicineName = m.name;
            log.dosage = m.dosage;
            log.scheduledTime = scheduledTime;
            log.status = status;
            log.actionTime = System.currentTimeMillis();
            db.doseLogDao().upsert(log);

            if (m.tracksStock()) {
                if (status == DoseLog.TAKEN && !wasTaken) {
                    m.stock = Math.max(0, m.stock - 1);
                    db.medicineDao().updateStock(m.id, m.stock);
                    if (m.lowOnStock()) lowStock[0] = m;
                } else if (status != DoseLog.TAKEN && wasTaken) {
                    m.stock = m.stock + 1;
                    db.medicineDao().updateStock(m.id, m.stock);
                }
            }
        });

        NotificationHelper.cancelDose(ctx, medicineId, scheduledTime);
        if (lowStock[0] != null) NotificationHelper.showRefillReminder(ctx, lowStock[0]);
    }

    /** Removes a taken/skipped mark so the dose is pending again. */
    public static void undoDose(Context ctx, long medicineId, long scheduledTime) {
        AppDatabase db = AppDatabase.get(ctx);
        db.runInTransaction(() -> {
            DoseLog existing = db.doseLogDao().find(medicineId, scheduledTime);
            if (existing == null) return;
            if (existing.status == DoseLog.TAKEN) {
                Medicine m = db.medicineDao().getById(medicineId);
                if (m != null && m.tracksStock()) db.medicineDao().updateStock(m.id, m.stock + 1);
            }
            db.doseLogDao().deleteById(existing.id);
        });
    }
}
