package com.dosemate.app.ui.today;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.dosemate.app.R;
import com.dosemate.app.util.TimeUtils;
import com.dosemate.app.util.UiUtils;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class DoseAdapter extends RecyclerView.Adapter<DoseAdapter.VH> {

    public interface Listener {
        void onTake(DoseItem item);
        void onSkip(DoseItem item);
        void onUndo(DoseItem item);
    }

    private final List<DoseItem> items = new ArrayList<>();
    private final Listener listener;

    public DoseAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<DoseItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_dose, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        DoseItem item = items.get(position);
        Context c = h.itemView.getContext();

        UiUtils.tint(h.icon, UiUtils.medColor(item.medicine.colorIndex));
        h.time.setText(TimeUtils.formatTime(c, item.scheduledTime));
        h.name.setText(item.medicine.name);
        h.detail.setText(c.getString(R.string.dose_detail, item.medicine.dosage, item.medicine.form));

        int label, color;
        switch (item.status) {
            case TAKEN:
                label = R.string.status_taken; color = R.color.success; break;
            case SKIPPED:
                label = R.string.status_skipped; color = R.color.neutral; break;
            case MISSED:
                label = R.string.status_missed; color = R.color.error; break;
            case DUE:
                label = R.string.status_due; color = R.color.warning; break;
            default:
                label = R.string.status_upcoming; color = R.color.brand; break;
        }
        h.status.setText(label);
        UiUtils.tint(h.status, ContextCompat.getColor(c, color));

        boolean done = item.isDone();
        h.btnTake.setVisibility(done ? View.GONE : View.VISIBLE);
        h.btnSkip.setVisibility(done ? View.GONE : View.VISIBLE);
        h.btnUndo.setVisibility(done ? View.VISIBLE : View.GONE);
        h.itemView.setAlpha(done ? 0.72f : 1f);

        h.btnTake.setOnClickListener(v -> listener.onTake(item));
        h.btnSkip.setOnClickListener(v -> listener.onSkip(item));
        h.btnUndo.setOnClickListener(v -> listener.onUndo(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final View icon;
        final TextView time, name, detail, status;
        final MaterialButton btnTake, btnSkip, btnUndo;

        VH(View v) {
            super(v);
            icon = v.findViewById(R.id.iconBg);
            time = v.findViewById(R.id.tvTime);
            name = v.findViewById(R.id.tvName);
            detail = v.findViewById(R.id.tvDetail);
            status = v.findViewById(R.id.tvStatus);
            btnTake = v.findViewById(R.id.btnTake);
            btnSkip = v.findViewById(R.id.btnSkip);
            btnUndo = v.findViewById(R.id.btnUndo);
        }
    }
}
