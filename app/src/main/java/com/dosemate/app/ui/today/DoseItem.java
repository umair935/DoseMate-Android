package com.dosemate.app.ui.today;

import com.dosemate.app.data.Medicine;

/** One dose on the Today screen: a medicine at a time, plus its current status. */
public class DoseItem {

    public enum Status { UPCOMING, DUE, TAKEN, SKIPPED, MISSED }

    public final Medicine medicine;
    public final long scheduledTime;
    public final Status status;
    public final long actionTime;

    public DoseItem(Medicine medicine, long scheduledTime, Status status, long actionTime) {
        this.medicine = medicine;
        this.scheduledTime = scheduledTime;
        this.status = status;
        this.actionTime = actionTime;
    }

    public boolean isDone() {
        return status == Status.TAKEN || status == Status.SKIPPED;
    }
}
