package com.dosemate.app.ui.medicines;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.dosemate.app.R;
import com.dosemate.app.data.Medicine;
import com.dosemate.app.util.TimeUtils;
import com.dosemate.app.util.UiUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MedicineAdapter extends RecyclerView.Adapter<MedicineAdapter.VH> {

    public interface OnClick { void onClick(Medicine m); }

    private final List<Medicine> all = new ArrayList<>();
    private final List<Medicine> shown = new ArrayList<>();
    private final OnClick onClick;
    private String query = "";

    public MedicineAdapter(OnClick onClick) {
        this.onClick = onClick;
    }

    public void submit(List<Medicine> list) {
        all.clear();
        if (list != null) all.addAll(list);
        applyFilter();
    }

    public void filter(String q) {
        query = q == null ? "" : q.trim().toLowerCase(Locale.getDefault());
        applyFilter();
    }

    public boolean isFilteredEmpty() { return shown.isEmpty(); }

    public boolean hasAny() { return !all.isEmpty(); }

    private void applyFilter() {
        shown.clear();
        for (Medicine m : all) {
            if (query.isEmpty()
                    || m.name.toLowerCase(Locale.getDefault()).contains(query)
                    || m.form.toLowerCase(Locale.getDefault()).contains(query)
                    || (m.notes != null && m.notes.toLowerCase(Locale.getDefault()).contains(query))) {
                shown.add(m);
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_medicine, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Medicine m = shown.get(position);
        Context c = h.itemView.getContext();

        UiUtils.tint(h.icon, UiUtils.medColor(m.colorIndex));
        h.name.setText(m.name);
        h.detail.setText(c.getString(R.string.dose_detail, m.dosage, m.form));

        List<String> times = m.timeList();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < times.size(); i++) {
            if (i > 0) sb.append("  •  ");
            sb.append(TimeUtils.formatTime(c, times.get(i)));
        }
        h.times.setText(sb.toString());

        if (m.tracksStock()) {
            h.stock.setVisibility(View.VISIBLE);
            h.stock.setText(c.getResources().getQuantityString(R.plurals.stock_left, m.stock, m.stock));
            h.stock.setTextColor(ContextCompat.getColor(c, m.lowOnStock() ? R.color.error : R.color.text_secondary));
        } else {
            h.stock.setVisibility(View.GONE);
        }

        int badge = 0, badgeColor = 0;
        if (m.hasEnded()) { badge = R.string.badge_ended; badgeColor = R.color.neutral; }
        else if (!m.active) { badge = R.string.badge_paused; badgeColor = R.color.neutral; }
        else if (m.lowOnStock()) { badge = R.string.badge_refill; badgeColor = R.color.error; }
        if (badge != 0) {
            h.badge.setVisibility(View.VISIBLE);
            h.badge.setText(badge);
            UiUtils.tint(h.badge, ContextCompat.getColor(c, badgeColor));
        } else {
            h.badge.setVisibility(View.GONE);
        }

        h.itemView.setOnClickListener(v -> onClick.onClick(m));
    }

    @Override
    public int getItemCount() { return shown.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final View icon;
        final TextView name, detail, times, stock, badge;

        VH(View v) {
            super(v);
            icon = v.findViewById(R.id.iconBg);
            name = v.findViewById(R.id.tvName);
            detail = v.findViewById(R.id.tvDetail);
            times = v.findViewById(R.id.tvTimes);
            stock = v.findViewById(R.id.tvStock);
            badge = v.findViewById(R.id.tvBadge);
        }
    }
}
