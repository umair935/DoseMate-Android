package com.dosemate.app.ui.main;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.dosemate.app.R;
import com.dosemate.app.ui.auth.LoginActivity;
import com.dosemate.app.ui.history.HistoryFragment;
import com.dosemate.app.ui.medicines.MedicinesFragment;
import com.dosemate.app.ui.profile.ProfileFragment;
import com.dosemate.app.ui.today.TodayFragment;
import com.dosemate.app.util.Prefs;
import com.dosemate.app.util.UiUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;

public class MainActivity extends AppCompatActivity {

    private MaterialToolbar toolbar;
    private BottomNavigationView nav;

    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    Snackbar.make(nav, R.string.notif_denied, Snackbar.LENGTH_LONG)
                            .setAnchorView(nav)
                            .show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Prefs.isLoggedIn(this)) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);
        // Bottom navigation pads itself for the navigation bar.
        UiUtils.applySystemBarPadding(findViewById(R.id.root), true, false);

        toolbar = findViewById(R.id.toolbar);
        nav = findViewById(R.id.bottomNav);

        nav.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });
        nav.setOnItemReselectedListener(item -> { /* stay */ });

        if (savedInstanceState == null) {
            // Today is already the selected item, so setSelectedItemId would not load it.
            showTab(R.id.nav_today);
        } else {
            toolbar.setTitle(titleFor(nav.getSelectedItemId()));
        }
        maybeAskNotificationPermission();
    }

    private void showTab(int id) {
        Fragment f;
        if (id == R.id.nav_medicines) f = new MedicinesFragment();
        else if (id == R.id.nav_history) f = new HistoryFragment();
        else if (id == R.id.nav_profile) f = new ProfileFragment();
        else f = new TodayFragment();
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.container, f)
                .commit();
        toolbar.setTitle(titleFor(id));
    }

    private int titleFor(int id) {
        if (id == R.id.nav_medicines) return R.string.tab_medicines;
        if (id == R.id.nav_history) return R.string.tab_history;
        if (id == R.id.nav_profile) return R.string.tab_profile;
        return R.string.app_name;
    }

    /** Lets other screens switch tabs, e.g. the empty state on Today. */
    public void selectTab(int id) {
        nav.setSelectedItemId(id);
    }

    private void maybeAskNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) return;
        if (Prefs.askedNotificationPermission(this)) return;
        Prefs.setAskedNotificationPermission(this);
        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
    }
}
