package com.dosemate.app.ui.history;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dosemate.app.R;
import com.dosemate.app.data.AppDatabase;
import com.dosemate.app.data.DoseLog;
import com.dosemate.app.data.Medicine;
import com.dosemate.app.util.Prefs;
import com.dosemate.app.util.TimeUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Adherence over the last 7 days, plus a log of recent doses. */
public class HistoryFragment extends Fragment {

    private static final int DAYS = 7;

    private final List<Medicine> medicines = new ArrayList<>();
    private final List<DoseLog> weekLogs = new ArrayList<>();

    private TextView tvAdherence, tvAdherenceHint, tvTaken, tvSkipped, tvMissed;
    private WeeklyChartView chart;
    private HistoryAdapter adapter;
    private View emptyView;
    private RecyclerView recycler;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        tvAdherence = view.findViewById(R.id.tvAdherence);
        tvAdherenceHint = view.findViewById(R.id.tvAdherenceHint);
        tvTaken = view.findViewById(R.id.tvTakenCount);
        tvSkipped = view.findViewById(R.id.tvSkippedCount);
        tvMissed = view.findViewById(R.id.tvMissedCount);
        chart = view.findViewById(R.id.chart);
        emptyView = view.findViewById(R.id.emptyView);
        recycler = view.findViewById(R.id.recycler);

        adapter = new HistoryAdapter();
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setNestedScrollingEnabled(false);
        recycler.setAdapter(adapter);

        long userId = Prefs.getUserId(requireContext());
        AppDatabase db = AppDatabase.get(requireContext());
        long now = System.currentTimeMillis();
        long from = TimeUtils.addDays(TimeUtils.startOfDay(now), -(DAYS - 1));

        db.medicineDao().observeAll(userId).observe(getViewLifecycleOwner(), list -> {
            medicines.clear();
            if (list != null) medicines.addAll(list);
            computeStats();
        });
        db.doseLogDao().observeBetween(userId, from, TimeUtils.endOfDay(now))
                .observe(getViewLifecycleOwner(), list -> {
                    weekLogs.clear();
                    if (list != null) weekLogs.addAll(list);
                    computeStats();
                });
        db.doseLogDao().observeRecent(userId, 100).observe(getViewLifecycleOwner(), list -> {
            adapter.submit(list);
            boolean empty = list == null || list.isEmpty();
            emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
            recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
        });
    }

    private void computeStats() {
        long now = System.currentTimeMillis();
        long today = TimeUtils.startOfDay(now);

        Map<String, DoseLog> byKey = new HashMap<>();
        for (DoseLog l : weekLogs) byKey.put(l.medicineId + "_" + l.scheduledTime, l);

        float[] perDay = new float[DAYS];
        String[] labels = new String[DAYS];
        int takenTotal = 0, skippedTotal = 0, missedTotal = 0, expectedTotal = 0;

        for (int d = 0; d < DAYS; d++) {
            long day = TimeUtils.addDays(today, d - (DAYS - 1));
            labels[d] = TimeUtils.formatDayShort(day);
            int expected = 0, taken = 0;
            for (Medicine m : medicines) {
                if (!m.isActiveOn(day)) continue;
                for (String t : m.timeList()) {
                    long at = TimeUtils.atTime(day, t);
                    DoseLog log = byKey.get(m.id + "_" + at);
                    if (log == null) {
                        if (at < m.createdAt) continue;                    // before it was added
                        if (now <= at + TimeUtils.MISSED_AFTER) continue;  // not due / still due
                        missedTotal++;
                    } else if (log.status == DoseLog.TAKEN) {
                        taken++;
                    } else {
                        skippedTotal++;
                    }
                    expected++;
                }
            }
            perDay[d] = expected == 0 ? -1f : taken / (float) expected;
            takenTotal += taken;
            expectedTotal += expected;
        }

        chart.setData(perDay, labels);
        tvTaken.setText(String.valueOf(takenTotal));
        tvSkipped.setText(String.valueOf(skippedTotal));
        tvMissed.setText(String.valueOf(missedTotal));

        if (expectedTotal == 0) {
            tvAdherence.setText(R.string.adherence_none);
            tvAdherenceHint.setText(R.string.adherence_hint_none);
        } else {
            int pct = Math.round(takenTotal * 100f / expectedTotal);
            tvAdherence.setText(getString(R.string.percent, pct));
            int hint = pct >= 90 ? R.string.adherence_hint_great
                    : pct >= 70 ? R.string.adherence_hint_good
                    : R.string.adherence_hint_low;
            tvAdherenceHint.setText(hint);
        }
    }
}
