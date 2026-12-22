package com.dialar.clone;

import android.app.Application;
import com.dialar.clone.data.SettingsRepository;

public class DialArApplication extends Application {
    private static DialArApplication instance;
    private SettingsRepository settingsRepository;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        settingsRepository = new SettingsRepository(this);
    }

    public static DialArApplication getInstance() {
        return instance;
    }

    public SettingsRepository getSettingsRepository() {
        return settingsRepository;
    }
}
