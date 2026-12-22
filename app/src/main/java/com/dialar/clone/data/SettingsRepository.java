package com.dialar.clone.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

public class SettingsRepository {
    private static final String TAG = "SettingsRepository";
    private static final String PREF_NAME = "dialar_secure_prefs";

    private static final String KEY_API_BASE_URL = "api_base_url";
    private static final String KEY_API_TOKEN = "api_token";
    private static final String KEY_SIP_USERNAME = "sip_username";
    private static final String KEY_SIP_PASSWORD = "sip_password";
    private static final String KEY_SIP_HOST = "sip_host";
    private static final String KEY_SIP_PORT = "sip_port";
    private static final String KEY_AUTO_FETCH_SIP = "auto_fetch_sip";
    private static final String KEY_ALWAYS_ON_NOTIFICATION = "always_on_notification";
    private static final String KEY_RECORD_SIP_CALLS = "record_sip_calls";
    private static final String KEY_LAST_BALANCE = "last_balance";
    private static final String KEY_LAST_CURRENCY = "last_currency";
    private static final String KEY_LAST_MINUTES = "last_minutes";
    private static final String KEY_SELECTED_CALL_MODE = "selected_call_mode";

    private SharedPreferences prefs;

    public SettingsRepository(Context context) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            prefs = EncryptedSharedPreferences.create(
                    context,
                    PREF_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (Exception e) {
            Log.e(TAG, "EncryptedSharedPreferences init failed, falling back", e);
            prefs = context.getSharedPreferences(PREF_NAME + "_fallback", Context.MODE_PRIVATE);
        }
    }

    public String getApiBaseUrl() {
        String url = prefs.getString(KEY_API_BASE_URL, "https://your-server.com/api/");
        if (url != null && !url.isEmpty() && !url.endsWith("/")) {
            return url + "/";
        }
        return url;
    }

    public void setApiBaseUrl(String url) {
        if (url != null) {
            url = url.trim();
            if (!url.isEmpty() && !url.endsWith("/")) {
                url += "/";
            }
        }
        prefs.edit().putString(KEY_API_BASE_URL, url).apply();
    }

    public String getApiToken() {
        return prefs.getString(KEY_API_TOKEN, "");
    }

    public void setApiToken(String token) {
        prefs.edit().putString(KEY_API_TOKEN, token != null ? token.trim() : "").apply();
    }

    public String getSipUsername() {
        return prefs.getString(KEY_SIP_USERNAME, "");
    }

    public void setSipUsername(String username) {
        prefs.edit().putString(KEY_SIP_USERNAME, username != null ? username.trim() : "").apply();
    }

    public String getSipPassword() {
        return prefs.getString(KEY_SIP_PASSWORD, "");
    }

    public void setSipPassword(String password) {
        prefs.edit().putString(KEY_SIP_PASSWORD, password != null ? password.trim() : "").apply();
    }

    public String getSipHost() {
        return prefs.getString(KEY_SIP_HOST, "");
    }

    public void setSipHost(String host) {
        prefs.edit().putString(KEY_SIP_HOST, host != null ? host.trim() : "").apply();
    }

    public int getSipPort() {
        return prefs.getInt(KEY_SIP_PORT, 5060);
    }

    public void setSipPort(int port) {
        prefs.edit().putInt(KEY_SIP_PORT, port > 0 ? port : 5060).apply();
    }

    public boolean isAutoFetchSip() {
        return prefs.getBoolean(KEY_AUTO_FETCH_SIP, true);
    }

    public void setAutoFetchSip(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_FETCH_SIP, enabled).apply();
    }

    public boolean isAlwaysOnNotification() {
        return prefs.getBoolean(KEY_ALWAYS_ON_NOTIFICATION, true);
    }

    public void setAlwaysOnNotification(boolean enabled) {
        prefs.edit().putBoolean(KEY_ALWAYS_ON_NOTIFICATION, enabled).apply();
    }

    public boolean isRecordSipCalls() {
        return prefs.getBoolean(KEY_RECORD_SIP_CALLS, false);
    }

    public void setRecordSipCalls(boolean enabled) {
        prefs.edit().putBoolean(KEY_RECORD_SIP_CALLS, enabled).apply();
    }

    public String getLastBalance() {
        return prefs.getString(KEY_LAST_BALANCE, "0.00");
    }

    public String getLastCurrency() {
        return prefs.getString(KEY_LAST_CURRENCY, "BDT");
    }

    public int getLastMinutes() {
        return prefs.getInt(KEY_LAST_MINUTES, 0);
    }

    public void saveBalanceInfo(double balance, String currency, int minutesLeft) {
        prefs.edit()
                .putString(KEY_LAST_BALANCE, String.format("%.2f", balance))
                .putString(KEY_LAST_CURRENCY, currency != null ? currency : "BDT")
                .putInt(KEY_LAST_MINUTES, minutesLeft)
                .apply();
    }

    public int getSelectedCallMode() {
        return prefs.getInt(KEY_SELECTED_CALL_MODE, 2);
    }

    public void setSelectedCallMode(int mode) {
        prefs.edit().putInt(KEY_SELECTED_CALL_MODE, mode).apply();
    }
}
