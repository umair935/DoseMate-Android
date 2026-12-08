package com.dosemate.app.ui.history;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.dosemate.app.R;
import com.dosemate.app.data.DoseLog;
import com.dosemate.app.util.TimeUtils;
import com.dosemate.app.util.UiUtils;

import java.util.ArrayList;
import java.util.List;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.VH> {

    private final List<DoseLog> items = new ArrayList<>();

    public void submit(List<DoseLog> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_history, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        DoseLog l = items.get(position);
        Context c = h.itemView.getContext();
        boolean taken = l.status == DoseLog.TAKEN;

        UiUtils.tint(h.iconBg, ContextCompat.getColor(c, taken ? R.color.success : R.color.neutral));
        h.icon.setImageResource(taken ? R.drawable.ic_check : R.drawable.ic_close);
        h.name.setText(l.medicineName);
        String scheduled = TimeUtils.formatTime(c, l.scheduledTime);
        String action = TimeUtils.formatTime(c, l.actionTime);
        h.detail.setText(taken
                ? c.getString(R.string.history_taken_line, l.dosage, scheduled, action)
                : c.getString(R.string.history_skipped_line, l.dosage, scheduled));
        h.date.setText(TimeUtils.formatDate(l.scheduledTime));
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final View iconBg;
        final ImageView icon;
        final TextView name, detail, date;

        VH(View v) {
            super(v);
            iconBg = v.findViewById(R.id.iconBg);
            icon = v.findViewById(R.id.ivStatus);
            name = v.findViewById(R.id.tvName);
            detail = v.findViewById(R.id.tvDetail);
            date = v.findViewById(R.id.tvDate);
        }
    }
}
