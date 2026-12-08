package com.dosemate.app.data;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * One record per dose the user acted on (taken or skipped).
 * Medicine name is copied in so history survives if the medicine is deleted.
 */
@Entity(tableName = "dose_logs",
        indices = {@Index(value = {"medicineId", "scheduledTime"}, unique = true),
                @Index("userId")})
public class DoseLog {

    public static final int TAKEN = 1;
    public static final int SKIPPED = 2;

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long medicineId;

    public long userId;

    public String medicineName;

    public String dosage;

    /** When the dose was due. */
    public long scheduledTime;

    /** TAKEN or SKIPPED. */
    public int status;

    /** When the user pressed Taken/Skip. */
    public long actionTime;
}
