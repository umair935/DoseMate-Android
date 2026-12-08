package com.dosemate.app.ui.profile;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.dosemate.app.BuildConfig;
import com.dosemate.app.R;
import com.dosemate.app.data.AppDatabase;
import com.dosemate.app.data.User;
import com.dosemate.app.reminder.ReminderScheduler;
import com.dosemate.app.ui.auth.LoginActivity;
import com.dosemate.app.util.AppExecutors;
import com.dosemate.app.util.PasswordUtils;
import com.dosemate.app.util.Prefs;
import com.dosemate.app.util.TimeUtils;
import com.dosemate.app.util.UiUtils;
import com.dosemate.app.util.Validator;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class ProfileFragment extends Fragment {

    private static final int[] SNOOZE_OPTIONS = {5, 10, 15, 30};

    private TextView tvAvatar, tvName, tvEmail, tvSince;
    private View rowTheme, rowSnooze, rowExact;
    private User user;
    private long userId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        userId = Prefs.getUserId(requireContext());
        tvAvatar = view.findViewById(R.id.tvAvatar);
        tvName = view.findViewById(R.id.tvName);
        tvEmail = view.findViewById(R.id.tvEmail);
        tvSince = view.findViewById(R.id.tvSince);

        bindRow(view.findViewById(R.id.rowEditProfile), R.drawable.ic_edit, R.string.edit_profile, null)
                .setOnClickListener(v -> showEditProfile());
        bindRow(view.findViewById(R.id.rowPassword), R.drawable.ic_lock, R.string.change_password, null)
                .setOnClickListener(v -> showChangePassword());

        rowTheme = bindRow(view.findViewById(R.id.rowTheme), R.drawable.ic_dark_mode, R.string.theme, null);
        rowTheme.setOnClickListener(v -> showThemePicker());

        View rowReminders = bindRow(view.findViewById(R.id.rowReminders), R.drawable.ic_notifications,
                R.string.reminders, getString(R.string.reminders_sub));
        MaterialSwitch sw = rowReminders.findViewById(R.id.rowSwitch);
        sw.setChecked(Prefs.remindersEnabled(requireContext()));
        rowReminders.setOnClickListener(v -> sw.toggle());
        sw.setOnCheckedChangeListener((b, checked) -> {
            Prefs.setRemindersEnabled(requireContext(), checked);
            if (checked) ReminderScheduler.scheduleAllAsync(requireContext(), userId);
            else ReminderScheduler.cancelAllAsync(requireContext(), userId);
        });

        rowSnooze = bindRow(view.findViewById(R.id.rowSnooze), R.drawable.ic_schedule, R.string.snooze, null);
        rowSnooze.setOnClickListener(v -> showSnoozePicker());

        rowExact = bindRow(view.findViewById(R.id.rowExact), R.drawable.ic_alarm, R.string.exact_alarms, null);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            rowExact.setOnClickListener(v -> startActivity(new Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:" + requireContext().getPackageName()))));
        } else {
            rowExact.setVisibility(View.GONE);
        }

        bindRow(view.findViewById(R.id.rowNotifSettings), R.drawable.ic_notifications,
                R.string.notification_settings, getString(R.string.notification_settings_sub))
                .setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName())));

        bindRow(view.findViewById(R.id.rowPrivacy), R.drawable.ic_shield, R.string.privacy_policy, null)
                .setOnClickListener(v -> startActivity(new Intent(requireContext(), PrivacyPolicyActivity.class)));
        bindRow(view.findViewById(R.id.rowAbout), R.drawable.ic_info, R.string.about,
                getString(R.string.version_fmt, BuildConfig.VERSION_NAME))
                .setOnClickListener(v -> showAbout());
        bindRow(view.findViewById(R.id.rowLogout), R.drawable.ic_logout, R.string.logout, null)
                .setOnClickListener(v -> confirmLogout());
        View rowDelete = bindRow(view.findViewById(R.id.rowDelete), R.drawable.ic_delete,
                R.string.delete_account, getString(R.string.delete_account_sub));
        int red = ContextCompat.getColor(requireContext(), R.color.error);
        ((TextView) rowDelete.findViewById(R.id.rowTitle)).setTextColor(red);
        ((ImageView) rowDelete.findViewById(R.id.rowIcon)).setColorFilter(red);
        rowDelete.setOnClickListener(v -> confirmDeleteAccount());

        AppDatabase.get(requireContext()).userDao().observe(userId).observe(getViewLifecycleOwner(), u -> {
            if (u == null) return;
            user = u;
            tvAvatar.setText(UiUtils.initials(u.name));
            tvName.setText(u.name);
            tvEmail.setText(u.email);
            tvSince.setText(getString(R.string.member_since, TimeUtils.formatDate(u.createdAt)));
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        setSubtitle(rowTheme, getString(themeLabel(Prefs.getThemeMode(requireContext()))));
        setSubtitle(rowSnooze, getString(R.string.minutes_fmt, Prefs.getSnoozeMinutes(requireContext())));
        setSubtitle(rowExact, getString(ReminderScheduler.canScheduleExact(requireContext())
                ? R.string.exact_on : R.string.exact_off));
    }

    // ---------- Rows ----------

    private View bindRow(View row, @DrawableRes int icon, @StringRes int title, @Nullable String subtitle) {
        ((ImageView) row.findViewById(R.id.rowIcon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.rowTitle)).setText(title);
        setSubtitle(row, subtitle);
        return row;
    }

    private void setSubtitle(View row, @Nullable String subtitle) {
        TextView sub = row.findViewById(R.id.rowSubtitle);
        sub.setText(subtitle);
        sub.setVisibility(subtitle == null || subtitle.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private static int themeLabel(int mode) {
        if (mode == AppCompatDelegate.MODE_NIGHT_NO) return R.string.theme_light;
        if (mode == AppCompatDelegate.MODE_NIGHT_YES) return R.string.theme_dark;
        return R.string.theme_system;
    }

    // ---------- Dialogs ----------

    private void showThemePicker() {
        final int[] modes = {AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
                AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.MODE_NIGHT_YES};
        String[] labels = {getString(R.string.theme_system), getString(R.string.theme_light),
                getString(R.string.theme_dark)};
        int current = Prefs.getThemeMode(requireContext());
        int checked = 0;
        for (int i = 0; i < modes.length; i++) if (modes[i] == current) checked = i;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.theme)
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    Prefs.setThemeMode(requireContext(), modes[which]);
                    d.dismiss();
                    AppCompatDelegate.setDefaultNightMode(modes[which]);
                })
                .show();
    }

    private void showSnoozePicker() {
        String[] labels = new String[SNOOZE_OPTIONS.length];
        int current = Prefs.getSnoozeMinutes(requireContext()), checked = 1;
        for (int i = 0; i < SNOOZE_OPTIONS.length; i++) {
            labels[i] = getString(R.string.minutes_fmt, SNOOZE_OPTIONS[i]);
            if (SNOOZE_OPTIONS[i] == current) checked = i;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.snooze)
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    Prefs.setSnoozeMinutes(requireContext(), SNOOZE_OPTIONS[which]);
                    setSubtitle(rowSnooze, labels[which]);
                    d.dismiss();
                })
                .show();
    }

    private void showEditProfile() {
        if (user == null) return;
        View form = getLayoutInflater().inflate(R.layout.dialog_edit_profile, null);
        TextInputLayout tilName = form.findViewById(R.id.tilName);
        TextInputLayout tilAge = form.findViewById(R.id.tilAge);
        TextInputEditText etName = form.findViewById(R.id.etName);
        TextInputEditText etAge = form.findViewById(R.id.etAge);
        TextInputEditText etPhone = form.findViewById(R.id.etPhone);
        etName.setText(user.name);
        if (user.age > 0) etAge.setText(String.valueOf(user.age));
        etPhone.setText(user.phone);

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.edit_profile)
                .setView(form)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            tilName.setError(null);
            tilAge.setError(null);
            String name = UiUtils.text(etName);
            String ageText = UiUtils.text(etAge);
            int age = ageText.isEmpty() ? 0 : Validator.parseIntOrNeg(ageText);
            boolean ok = true;
            if (name.length() < 2) { tilName.setError(getString(R.string.err_name)); ok = false; }
            if (age < 0 || age > 120) { tilAge.setError(getString(R.string.err_age)); ok = false; }
            if (!ok) return;

            final User u = user;
            u.name = name;
            u.age = age;
            u.phone = UiUtils.text(etPhone);
            final android.content.Context app = requireContext().getApplicationContext();
            AppExecutors.io(() -> AppDatabase.get(app).userDao().update(u));
            Toast.makeText(requireContext(), R.string.profile_updated, Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });
    }

    private void showChangePassword() {
        if (user == null) return;
        View form = getLayoutInflater().inflate(R.layout.dialog_change_password, null);
        TextInputLayout tilCurrent = form.findViewById(R.id.tilCurrent);
        TextInputLayout tilNew = form.findViewById(R.id.tilNew);
        TextInputLayout tilConfirm = form.findViewById(R.id.tilConfirm);
        TextInputEditText etCurrent = form.findViewById(R.id.etCurrent);
        TextInputEditText etNew = form.findViewById(R.id.etNew);
        TextInputEditText etConfirm = form.findViewById(R.id.etConfirm);

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.change_password)
                .setView(form)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            tilCurrent.setError(null);
            tilNew.setError(null);
            tilConfirm.setError(null);
            String current = UiUtils.raw(etCurrent);
            String newPw = UiUtils.raw(etNew);
            String confirm = UiUtils.raw(etConfirm);
            boolean ok = true;
            if (!Validator.isStrongPassword(newPw)) { tilNew.setError(getString(R.string.err_password_weak)); ok = false; }
            if (!newPw.equals(confirm)) { tilConfirm.setError(getString(R.string.err_password_match)); ok = false; }
            if (!ok) return;

            final User u = user;
            final android.content.Context app = requireContext().getApplicationContext();
            AppExecutors.io(() -> {
                boolean valid = PasswordUtils.verify(current, u.salt, u.passwordHash);
                if (valid) {
                    u.salt = PasswordUtils.newSalt();
                    u.passwordHash = PasswordUtils.hash(newPw, u.salt);
                    AppDatabase.get(app).userDao().update(u);
                }
                AppExecutors.main(() -> {
                    if (valid) {
                        Toast.makeText(app, R.string.password_changed, Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    } else {
                        tilCurrent.setError(getString(R.string.err_current_password));
                    }
                });
            });
        });
    }

    private void showAbout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.app_name)
                .setIcon(R.mipmap.ic_launcher)
                .setMessage(getString(R.string.about_text, BuildConfig.VERSION_NAME))
                .setPositiveButton(R.string.ok, null)
                .show();
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.logout)
                .setMessage(R.string.logout_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.logout, (d, w) -> {
                    final android.content.Context app = requireContext().getApplicationContext();
                    AppExecutors.io(() -> {
                        ReminderScheduler.cancelAll(app, userId);
                        Prefs.clearSession(app);
                        AppExecutors.main(this::goToLogin);
                    });
                })
                .show();
    }

    private void confirmDeleteAccount() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_account)
                .setMessage(R.string.delete_account_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    final android.content.Context app = requireContext().getApplicationContext();
                    AppExecutors.io(() -> {
                        AppDatabase db = AppDatabase.get(app);
                        ReminderScheduler.cancelAll(app, userId);
                        db.runInTransaction(() -> {
                            db.doseLogDao().deleteAllForUser(userId);
                            db.medicineDao().deleteAllForUser(userId);
                            User u = db.userDao().findById(userId);
                            if (u != null) db.userDao().delete(u);
                        });
                        Prefs.clearSession(app);
                        AppExecutors.main(() -> {
                            Toast.makeText(app, R.string.account_deleted, Toast.LENGTH_LONG).show();
                            goToLogin();
                        });
                    });
                })
                .show();
    }

    private void goToLogin() {
        if (getActivity() == null) return;
        Intent i = new Intent(getActivity(), LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        getActivity().finish();
    }
}
