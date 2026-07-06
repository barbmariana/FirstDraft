package org.example.persistence;

public class AppSettings {

    private static final AppSettings INSTANCE = new AppSettings();

    private int autoSaveIntervalSeconds = 60;
    private boolean autoSaveEnabled = true;

    private AppSettings() {}

    public static AppSettings getInstance() { return INSTANCE; }

    public int getAutoSaveIntervalSeconds() { return autoSaveIntervalSeconds; }
    public void setAutoSaveIntervalSeconds(int v) { this.autoSaveIntervalSeconds = v; }

    public boolean isAutoSaveEnabled() { return autoSaveEnabled; }
    public void setAutoSaveEnabled(boolean v) { this.autoSaveEnabled = v; }
}
