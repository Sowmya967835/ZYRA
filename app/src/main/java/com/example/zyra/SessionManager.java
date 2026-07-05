package com.example.zyra;

import android.content.*;

public class SessionManager {

    private static final String PREF_NAME    = "ZyraSession";
    private static final String KEY_LOGGED_IN = "isLoggedIn";
    private static final String KEY_PHONE     = "userPhone";
    private static final String KEY_IS_ADMIN  = "isAdmin";

    private final SharedPreferences prefs;
    private final SharedPreferences.Editor editor;

    public SessionManager(Context context) {
        prefs  = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = prefs.edit();
    }

    public void createUserSession(String phone) {
        editor.putBoolean(KEY_LOGGED_IN, true);
        editor.putString(KEY_PHONE, phone);
        editor.putBoolean(KEY_IS_ADMIN, false);
        editor.apply();
    }

    public void createAdminSession() {
        editor.putBoolean(KEY_LOGGED_IN, true);
        editor.putBoolean(KEY_IS_ADMIN, true);
        editor.apply();
    }

    public boolean isLoggedIn()  { return prefs.getBoolean(KEY_LOGGED_IN, false); }
    public boolean isAdmin()     { return prefs.getBoolean(KEY_IS_ADMIN, false); }
    public String  getUserPhone(){ return prefs.getString(KEY_PHONE, ""); }

    public void logout(Context context) {
        editor.clear();
        editor.apply();
        // Stop protection service on logout
        context.stopService(new Intent(context, ProtectionService.class));
    }
}