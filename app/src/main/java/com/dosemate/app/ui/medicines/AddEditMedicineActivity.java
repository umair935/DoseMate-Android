package com.dosemate.app.ui.medicines;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.dosemate.app.R;
import com.dosemate.app.data.AppDatabase;
import com.dosemate.app.data.Medicine;
import com.dosemate.app.reminder.ReminderScheduler;
import com.dosemate.app.util.AppExecutors;
import com.dosemate.app.util.Prefs;
import com.dosemate.app.util.TimeUtils;
import com.dosemate.app.util.UiUtils;
import com.dosemate.app.util.Validator;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.util.ArrayList;
import java.util.Collections;

public class AddEditMedicineActivity extends AppCompatActivity {

    public static final String EXTRA_ID = "medicine_id";

    private static final String STATE_TIMES = "times";
    private static final String STATE_START = "start";
    private static final String STATE_COLOR = "color";

    private TextInputLayout tilName, tilDosage, tilForm, tilDays, tilStock, tilThreshold;
    private TextInputEditText etName, etDosage, etDays, etStock, etThreshold, etNotes;
    private MaterialAutoCompleteTextView actvForm;
    private ChipGroup chipTimes;
    private TextView tvTimesError;
    private MaterialButton btnStartDate;
    private MaterialButtonToggleGroup toggleDuration;
    private MaterialSwitch switchStock, switchActive;
    private LinearLayout colorRow, stockFields;

    private ArrayList<String> times = new ArrayList<>();
    private long startDate = TimeUtils.startOfDay(System.currentTimeMillis());
    private int colorIndex = 0;
    private Medicine editing;
    private boolean restored;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_medicine);
        UiUtils.applySystemBarPadding(findViewById(R.id.root), true, true);
        bindViews();

        if (savedInstanceState != null) {
            restored = true;
            ArrayList<String> saved = savedInstanceState.getStringArrayList(STATE_TIMES);
            if (saved != null) times = saved;
            startDate = savedInstanceState.getLong(STATE_START, startDate);
            colorIndex = savedInstanceState.getInt(STATE_COLOR, 0);
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.inflateMenu(R.menu.menu_add_edit);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_delete) {
                confirmDelete();
                return true;
            }
            return false;
        });

        String[] forms = getResources().getStringArray(R.array.medicine_forms);
        actvForm.setSimpleItems(forms);
        if (!restored) actvForm.setText(forms[0], false);

        findViewById(R.id.btnAddTime).setOnClickListener(v -> pickTime());
        btnStartDate.setOnClickListener(v -> pickStartDate());
        toggleDuration.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) tilDays.setVisibility(checkedId == R.id.btnFixed ? View.VISIBLE : View.GONE);
        });
        switchStock.setOnCheckedChangeListener((b, checked) ->
                stockFields.setVisibility(checked ? View.VISIBLE : View.GONE));
        findViewById(R.id.btnSave).setOnClickListener(v -> save());

        long id = getIntent().getLongExtra(EXTRA_ID, -1);
        if (id > 0) {
            toolbar.setTitle(R.string.edit_medicine);
            AppExecutors.io(() -> {
                Medicine m = AppDatabase.get(this).medicineDao().getById(id);
                AppExecutors.main(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (m == null) { finish(); return; }
                    editing = m;
                    if (!restored) populate(m);
                });
            });
        } else {
            toolbar.setTitle(R.string.add_medicine);
            toolbar.getMenu().findItem(R.id.action_delete).setVisible(false);
            if (!restored) toggleDuration.check(R.id.btnOngoing);
        }

        renderTimes();
        renderStartDate();
        buildColorPicker();
    }

    private void bindViews() {
        tilName = findViewById(R.id.tilName);
        tilDosage = findViewById(R.id.tilDosage);
        tilForm = findViewById(R.id.tilForm);
        tilDays = findViewById(R.id.tilDays);
        tilStock = findViewById(R.id.tilStock);
        tilThreshold = findViewById(R.id.tilThreshold);
        etName = findViewById(R.id.etName);
        etDosage = findViewById(R.id.etDosage);
        etDays = findViewById(R.id.etDays);
        etStock = findViewById(R.id.etStock);
        etThreshold = findViewById(R.id.etThreshold);
        etNotes = findViewById(R.id.etNotes);
        actvForm = findViewById(R.id.actvForm);
        chipTimes = findViewById(R.id.chipTimes);
        tvTimesError = findViewById(R.id.tvTimesError);
        btnStartDate = findViewById(R.id.btnStartDate);
        toggleDuration = findViewById(R.id.toggleDuration);
        switchStock = findViewById(R.id.switchStock);
        switchActive = findViewById(R.id.switchActive);
        colorRow = findViewById(R.id.colorRow);
        stockFields = findViewById(R.id.stockFields);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putStringArrayList(STATE_TIMES, times);
        out.putLong(STATE_START, startDate);
        out.putInt(STATE_COLOR, colorIndex);
    }

    @Override
    protected void onRestoreInstanceState(Bundle state) {
        super.onRestoreInstanceState(state);
        tilDays.setVisibility(toggleDuration.getCheckedButtonId() == R.id.btnFixed ? View.VISIBLE : View.GONE);
        stockFields.setVisibility(switchStock.isChecked() ? View.VISIBLE : View.GONE);
    }

    private void populate(Medicine m) {
        etName.setText(m.name);
        etDosage.setText(m.dosage);
        actvForm.setText(m.form, false);
        times = new ArrayList<>(m.timeList());
        startDate = m.startDate;
        if (m.endDate > 0) {
            toggleDuration.check(R.id.btnFixed);
            long days = Math.round((TimeUtils.startOfDay(m.endDate) - TimeUtils.startOfDay(m.startDate))
                    / (double) (24 * TimeUtils.HOUR)) + 1;
            etDays.setText(String.valueOf(days));
        } else {
            toggleDuration.check(R.id.btnOngoing);
        }
        switchStock.setChecked(m.tracksStock());
        if (m.tracksStock()) {
            etStock.setText(String.valueOf(m.stock));
            etThreshold.setText(String.valueOf(m.refillThreshold));
        }
        etNotes.setText(m.notes);
        switchActive.setChecked(m.active);
        colorIndex = m.colorIndex;
        renderTimes();
        renderStartDate();
        buildColorPicker();
    }

    // ---------- Times ----------

    private void pickTime() {
        if (times.size() >= ReminderScheduler.MAX_TIMES_PER_MEDICINE) {
            Toast.makeText(this, getString(R.string.err_max_times, ReminderScheduler.MAX_TIMES_PER_MEDICINE),
                    Toast.LENGTH_SHORT).show();
            return;
        }
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeUtils.is24Hour(this) ? TimeFormat.CLOCK_24H : TimeFormat.CLOCK_12H)
                .setHour(times.isEmpty() ? 8 : 20)
                .setMinute(0)
                .setTitleText(R.string.pick_time)
                .build();
        picker.addOnPositiveButtonClickListener(v -> {
            String t = TimeUtils.toHhMm(picker.getHour(), picker.getMinute());
            if (times.contains(t)) {
                Toast.makeText(this, R.string.err_duplicate_time, Toast.LENGTH_SHORT).show();
                return;
            }
            times.add(t);
            Collections.sort(times);
            renderTimes();
        });
        picker.show(getSupportFragmentManager(), "time_picker");
    }

    private void renderTimes() {
        chipTimes.removeAllViews();
        for (String t : times) {
            Chip chip = new Chip(this);
            chip.setText(TimeUtils.formatTime(this, t));
            chip.setChipIconResource(R.drawable.ic_schedule);
            chip.setChipIconVisible(true);
            chip.setCloseIconVisible(true);
            chip.setContentDescription(getString(R.string.cd_remove_time, chip.getText()));
            chip.setOnCloseIconClickListener(v -> {
                times.remove(t);
                renderTimes();
            });
            chipTimes.addView(chip);
        }
        if (!times.isEmpty()) tvTimesError.setVisibility(View.GONE);
    }

    // ---------- Start date ----------

    private void pickStartDate() {
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.start_date)
                .setSelection(TimeUtils.localDateToUtc(startDate))
                .build();
        picker.addOnPositiveButtonClickListener(selection -> {
            startDate = TimeUtils.utcDateToLocal(selection);
            renderStartDate();
        });
        picker.show(getSupportFragmentManager(), "date_picker");
    }

    private void renderStartDate() {
        btnStartDate.setText(getString(R.string.starts_on, TimeUtils.formatDate(startDate)));
    }

    // ---------- Colour ----------

    private void buildColorPicker() {
        colorRow.removeAllViews();
        int size = getResources().getDimensionPixelSize(R.dimen.color_swatch);
        int gap = getResources().getDimensionPixelSize(R.dimen.space_12);
        int ring = ContextCompat.getColor(this, R.color.text_primary);
        for (int i = 0; i < UiUtils.MED_COLORS.length; i++) {
            final int index = i;
            FrameLayout swatch = new FrameLayout(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMarginEnd(gap);
            swatch.setLayoutParams(lp);

            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(UiUtils.MED_COLORS[i]);
            if (i == colorIndex) circle.setStroke(size / 12, ring);
            swatch.setBackground(circle);

            if (i == colorIndex) {
                ImageView check = new ImageView(this);
                check.setImageResource(R.drawable.ic_check);
                check.setColorFilter(0xFFFFFFFF);
                int pad = size / 4;
                check.setPadding(pad, pad, pad, pad);
                swatch.addView(check, new FrameLayout.LayoutParams(size, size));
            }
            swatch.setContentDescription(getResources().getStringArray(R.array.color_names)[i]);
            swatch.setOnClickListener(v -> {
                colorIndex = index;
                buildColorPicker();
            });
            colorRow.addView(swatch);
        }
    }

    // ---------- Save / delete ----------

    private void save() {
        tilName.setError(null);
        tilDosage.setError(null);
        tilForm.setError(null);
        tilDays.setError(null);
        tilStock.setError(null);
        tilThreshold.setError(null);

        String name = UiUtils.text(etName);
        String dosage = UiUtils.text(etDosage);
        String form = actvForm.getText() == null ? "" : actvForm.getText().toString().trim();
        boolean fixed = toggleDuration.getCheckedButtonId() == R.id.btnFixed;
        int days = Validator.parseIntOrNeg(UiUtils.text(etDays));
        boolean trackStock = switchStock.isChecked();
        int stock = Validator.parseIntOrNeg(UiUtils.text(etStock));
        int threshold = Validator.parseIntOrNeg(UiUtils.text(etThreshold));

        boolean ok = true;
        View firstError = null;
        if (name.isEmpty() || name.length() > 50) {
            tilName.setError(getString(R.string.err_med_name));
            ok = false; firstError = tilName;
        }
        if (dosage.isEmpty()) {
            tilDosage.setError(getString(R.string.err_dosage));
            ok = false; if (firstError == null) firstError = tilDosage;
        }
        if (form.isEmpty()) {
            tilForm.setError(getString(R.string.err_form));
            ok = false; if (firstError == null) firstError = tilForm;
        }
        if (times.isEmpty()) {
            tvTimesError.setVisibility(View.VISIBLE);
            ok = false; if (firstError == null) firstError = tvTimesError;
        }
        if (fixed && (days < 1 || days > 365)) {
            tilDays.setError(getString(R.string.err_days));
            ok = false; if (firstError == null) firstError = tilDays;
        }
        if (trackStock) {
            if (stock < 0 || stock > 9999) {
                tilStock.setError(getString(R.string.err_stock));
                ok = false; if (firstError == null) firstError = tilStock;
            }
            if (threshold < 0 || threshold > 999) {
                tilThreshold.setError(getString(R.string.err_threshold));
                ok = false; if (firstError == null) firstError = tilThreshold;
            }
        }
        if (!ok) {
            firstError.requestFocus();
            return;
        }

        final Medicine m = editing != null ? editing : new Medicine();
        if (editing == null) {
            m.userId = Prefs.getUserId(this);
            m.createdAt = System.currentTimeMillis();
        }
        m.name = name;
        m.dosage = dosage;
        m.form = form;
        m.times = TextUtils.join(",", times);
        m.startDate = startDate;
        m.endDate = fixed ? TimeUtils.startOfDay(TimeUtils.addDays(startDate, days - 1)) : 0;
        m.stock = trackStock ? stock : -1;
        m.refillThreshold = trackStock ? threshold : 5;
        m.notes = UiUtils.text(etNotes);
        m.active = switchActive.isChecked();
        m.colorIndex = colorIndex;

        UiUtils.hideKeyboard(etName);
        final boolean isNew = editing == null;
        AppExecutors.io(() -> {
            AppDatabase db = AppDatabase.get(this);
            if (isNew) m.id = db.medicineDao().insert(m);
            else db.medicineDao().update(m);
            ReminderScheduler.schedule(getApplicationContext(), m);
            AppExecutors.main(() -> {
                Toast.makeText(getApplicationContext(),
                        isNew ? R.string.medicine_added : R.string.medicine_updated, Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    private void confirmDelete() {
        if (editing == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.delete_title, editing.name))
                .setMessage(R.string.delete_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    final Medicine m = editing;
                    AppExecutors.io(() -> {
                        ReminderScheduler.cancel(getApplicationContext(), m.id);
                        AppDatabase.get(this).medicineDao().delete(m);
                        AppExecutors.main(() -> {
                            Toast.makeText(getApplicationContext(), R.string.medicine_deleted,
                                    Toast.LENGTH_SHORT).show();
                            finish();
                        });
                    });
                })
                .show();
    }
}
