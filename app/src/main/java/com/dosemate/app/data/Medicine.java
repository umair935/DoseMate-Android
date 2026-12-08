package com.dosemate.app.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.dosemate.app.util.TimeUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity(tableName = "medicines",
        foreignKeys = @ForeignKey(entity = User.class, parentColumns = "id",
                childColumns = "userId", onDelete = ForeignKey.CASCADE),
        indices = {@Index("userId")})
public class Medicine {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long userId;

    @NonNull
    public String name = "";

    /** Free text, e.g. "500 mg" or "1 tablet". */
    @NonNull
    public String dosage = "";

    /** Tablet, Capsule, Syrup ... */
    @NonNull
    public String form = "";

    /** Comma separated, sorted 24-hour times: "08:00,14:00,20:00". */
    @NonNull
    public String times = "";

    /** Local midnight of the first day. */
    public long startDate;

    /** Local midnight of the last day, or 0 when the course is ongoing. */
    public long endDate;

    public String notes;

    /** Pills left, or -1 when stock is not tracked. */
    public int stock = -1;

    /** Send a refill alert when stock falls to this number. */
    public int refillThreshold = 5;

    public int colorIndex;

    /** false = reminders paused. */
    public boolean active = true;

    public long createdAt;

    public List<String> timeList() {
        List<String> out = new ArrayList<>();
        for (String t : times.split(",")) {
            if (!t.trim().isEmpty()) out.add(t.trim());
        }
        Collections.sort(out);
        return out;
    }

    /** True when reminders should happen on the day starting at dayStart. */
    public boolean isActiveOn(long dayStart) {
        if (!active) return false;
        if (dayStart < TimeUtils.startOfDay(startDate)) return false;
        return endDate <= 0 || dayStart <= TimeUtils.startOfDay(endDate);
    }

    public boolean hasEnded() {
        return endDate > 0 && System.currentTimeMillis() > TimeUtils.endOfDay(endDate);
    }

    public boolean tracksStock() {
        return stock >= 0;
    }

    public boolean lowOnStock() {
        return stock >= 0 && stock <= refillThreshold;
    }
}
