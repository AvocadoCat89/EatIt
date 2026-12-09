package com.eatit.app.storage;


import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private static final String PREF = "eatit_prefs";
    private final SharedPreferences prefs;

    public SessionManager(Context ctx) {
        this.prefs = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public void saveUser(String userId, String username, String role, int thresholdDays) {
        prefs.edit()
                .putString("userId", userId)
                .putString("username", username)
                .putString("role", role)
                .putInt("thresholdDays", thresholdDays)
                .apply();
    }

    public String getUserId() { return prefs.getString("userId", null); }
    public String getUsername() { return prefs.getString("username", ""); }
    public String getRole() { return prefs.getString("role", "USER"); }
    public boolean isAdmin() { return "ADMIN".equals(getRole()); }
    public int getThresholdDays() { return prefs.getInt("thresholdDays", 3); }
    public void setThresholdDays(int days) { prefs.edit().putInt("thresholdDays", days).apply(); }

    public String getBaseUrl() {
        // 10.0.2.2 — это localhost компьютера внутри Android-эмулятора
        return prefs.getString("baseUrl", "http://10.0.2.2:8080/api/");
    }

    public void setBaseUrl(String url) {
        if (!url.endsWith("/")) url += "/";
        prefs.edit().putString("baseUrl", url).apply();
    }

    // Локальное сохранение черновика (DI-1 / SAF-1)
    public void saveFridgeDraft(String name, String qty, String date) {
        prefs.edit()
                .putString("draft_name", name)
                .putString("draft_qty", qty)
                .putString("draft_date", date)
                .apply();
    }

    public String getDraftName() { return prefs.getString("draft_name", ""); }
    public String getDraftQty() { return prefs.getString("draft_qty", ""); }
    public String getDraftDate() { return prefs.getString("draft_date", ""); }
    public void clearFridgeDraft() {
        prefs.edit().remove("draft_name").remove("draft_qty").remove("draft_date").apply();
    }

    public void logout() {
        String url = getBaseUrl();
        prefs.edit().clear().putString("baseUrl", url).apply();
    }
}