package com.dosemate.app;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

import com.dosemate.app.reminder.NotificationHelper;
import com.dosemate.app.util.Prefs;

public class DoseMateApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(Prefs.getThemeMode(this));
        NotificationHelper.createChannels(this);
    }
}
