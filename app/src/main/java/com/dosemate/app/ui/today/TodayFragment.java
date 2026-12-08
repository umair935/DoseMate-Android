package com.dosemate.app.ui.today;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dosemate.app.R;
import com.dosemate.app.data.AppDatabase;
import com.dosemate.app.data.DoseLog;
import com.dosemate.app.data.DoseRepository;
import com.dosemate.app.data.Medicine;
import com.dosemate.app.reminder.NotificationHelper;
import com.dosemate.app.ui.medicines.AddEditMedicineActivity;
import com.dosemate.app.util.AppExecutors;
import com.dosemate.app.util.Prefs;
import com.dosemate.app.util.TimeUtils;
import com.dosemate.app.util.UiUtils;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TodayFragment extends Fragment {

    private final List<Medicine> medicines = new ArrayList<>();
    private final List<DoseLog> logs = new ArrayList<>();

    private DoseAdapter adapter;
    private TextView tvGreeting, tvDate, tvProgress, tvProgressLabel, tvNext;
    private CircularProgressIndicator progress;
    private View emptyView, notifCard;
    private RecyclerView recycler;

    private long userId;
    private long currentDay;
    private LiveData<List<DoseLog>> logsLive;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_today, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        tvGreeting = view.findViewById(R.id.tvGreeting);
        tvDate = view.findViewById(R.id.tvDate);
        tvProgress = view.findViewById(R.id.tvProgress);
        tvProgressLabel = view.findViewById(R.id.tvProgressLabel);
        tvNext = view.findViewById(R.id.tvNext);
        progress = view.findViewById(R.id.progressRing);
        emptyView = view.findViewById(R.id.emptyView);
        notifCard = view.findViewById(R.id.cardNotifications);
        recycler = view.findViewById(R.id.recycler);

        adapter = new DoseAdapter(new DoseAdapter.Listener() {
            @Override public void onTake(DoseItem item) { mark(item, DoseLog.TAKEN); }
            @Override public void onSkip(DoseItem item) { mark(item, DoseLog.SKIPPED); }
            @Override public void onUndo(DoseItem item) { undo(item); }
        });
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(adapter);

        ExtendedFloatingActionButton fab = view.findViewById(R.id.fabAdd);
        fab.setOnClickListener(v -> startActivity(new Intent(requireContext(), AddEditMedicineActivity.class)));
        NestedScrollView scroll = view.findViewById(R.id.scroll);
        scroll.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener)
                (v, x, y, oldX, oldY) -> {
                    if (y > oldY + 8) fab.shrink();
                    else if (y < oldY - 8) fab.extend();
                });
        view.findViewById(R.id.btnEmptyAdd).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AddEditMedicineActivity.class)));
        view.findViewById(R.id.btnEnableNotif).setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName());
            startActivity(i);
        });

        userId = Prefs.getUserId(requireContext());
        AppDatabase db = AppDatabase.get(requireContext());
        db.userDao().observe(userId).observe(getViewLifecycleOwner(), user -> {
            if (user != null) tvGreeting.setText(getString(greetingRes(), UiUtils.firstName(user.name)));
        });
        db.medicineDao().observeAll(userId).observe(getViewLifecycleOwner(), list -> {
            medicines.clear();
            if (list != null) medicines.addAll(list);
            rebuild();
        });
        observeTodayLogs();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (TimeUtils.startOfDay(System.currentTimeMillis()) != currentDay) {
            observeTodayLogs(); // the day changed while the app was open
        }
        notifCard.setVisibility(NotificationHelper.canNotify(requireContext()) ? View.GONE : View.VISIBLE);
        rebuild(); // statuses depend on the clock (due / missed)
    }

    private void observeTodayLogs() {
        if (logsLive != null) logsLive.removeObservers(getViewLifecycleOwner());
        currentDay = TimeUtils.startOfDay(System.currentTimeMillis());
        logsLive = AppDatabase.get(requireContext()).doseLogDao()
                .observeBetween(userId, currentDay, TimeUtils.endOfDay(currentDay));
        logsLive.observe(getViewLifecycleOwner(), list -> {
            logs.clear();
            if (list != null) logs.addAll(list);
            rebuild();
        });
    }

    private void rebuild() {
        if (adapter == null || !isAdded()) return;
        long now = System.currentTimeMillis();
        long today = TimeUtils.startOfDay(now);
        tvDate.setText(TimeUtils.formatFullDate(now));

        Map<String, DoseLog> byKey = new HashMap<>();
        for (DoseLog l : logs) byKey.put(l.medicineId + "_" + l.scheduledTime, l);

        List<DoseItem> items = new ArrayList<>();
        for (Medicine m : medicines) {
            if (!m.isActiveOn(today)) continue;
            for (String t : m.timeList()) {
                long at = TimeUtils.atTime(today, t);
                DoseLog log = byKey.get(m.id + "_" + at);
                DoseItem.Status status;
                if (log != null) {
                    status = log.status == DoseLog.TAKEN ? DoseItem.Status.TAKEN : DoseItem.Status.SKIPPED;
                } else if (now > at + TimeUtils.MISSED_AFTER) {
                    status = DoseItem.Status.MISSED;
                } else if (now >= at) {
                    status = DoseItem.Status.DUE;
                } else {
                    status = DoseItem.Status.UPCOMING;
                }
                items.add(new DoseItem(m, at, status, log != null ? log.actionTime : 0));
            }
        }
        items.sort((a, b) -> {
            int c = Long.compare(a.scheduledTime, b.scheduledTime);
            return c != 0 ? c : a.medicine.name.compareToIgnoreCase(b.medicine.name);
        });
        adapter.submit(items);

        int taken = 0;
        DoseItem next = null;
        for (DoseItem i : items) {
            if (i.status == DoseItem.Status.TAKEN) taken++;
            if (next == null && !i.isDone() && i.status != DoseItem.Status.MISSED) next = i;
        }
        int total = items.size();
        progress.setProgressCompat(total == 0 ? 0 : taken * 100 / total, true);
        tvProgress.setText(getString(R.string.progress_fraction, taken, total));
        tvProgressLabel.setText(R.string.progress_label);

        if (total == 0) {
            tvNext.setText(R.string.next_none);
        } else if (next != null) {
            tvNext.setText(getString(R.string.next_dose, next.medicine.name,
                    TimeUtils.formatTime(requireContext(), next.scheduledTime)));
        } else {
            tvNext.setText(R.string.next_all_done);
        }

        boolean empty = total == 0;
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void mark(DoseItem item, int status) {
        final android.content.Context app = requireContext().getApplicationContext();
        AppExecutors.io(() -> DoseRepository.recordDose(app, item.medicine.id, item.scheduledTime, status));
        if (getView() != null) {
            int msg = status == DoseLog.TAKEN ? R.string.marked_taken : R.string.marked_skipped;
            Snackbar.make(getView(), getString(msg, item.medicine.name), Snackbar.LENGTH_LONG)
                    .setAnchorView(R.id.fabAdd)
                    .setAction(R.string.undo, v -> undo(item))
                    .show();
        }
    }

    private void undo(DoseItem item) {
        final android.content.Context app = requireContext().getApplicationContext();
        AppExecutors.io(() -> DoseRepository.undoDose(app, item.medicine.id, item.scheduledTime));
    }

    private static int greetingRes() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) return R.string.greeting_morning;
        if (hour < 17) return R.string.greeting_afternoon;
        return R.string.greeting_evening;
    }
}
