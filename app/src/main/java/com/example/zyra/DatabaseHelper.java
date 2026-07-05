package com.example.zyra;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class DatabaseHelper extends SQLiteOpenHelper {

    // Only constants actually used outside this file
    public static final String COL_NAME        = "name";
    public static final String COL_PHONE       = "phone";
    public static final String COL_HIST_ACTION = "hist_action"; // FIX: "action" is a reserved keyword

    public DatabaseHelper(Context context) {
        super(context, "zyra.db", null, 5); // version 5 forces onUpgrade
    }

    // =========================================================================
    //  SCHEMA
    // =========================================================================

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "phone TEXT UNIQUE, " +
                "password TEXT)");

        // FIX: renamed column "action" → "hist_action" ("action" is reserved in SQLite)
        db.execSQL("CREATE TABLE history (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "hist_action TEXT)");

        db.execSQL("CREATE TABLE contacts (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT, " +
                "phone TEXT)");

        db.execSQL("CREATE TABLE alerts (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "reason TEXT, " +
                "location TEXT, " +
                "time TEXT, " +
                "status TEXT DEFAULT 'unresolved')");

        // Seed user — password stored as SHA-256 hash
        db.execSQL("INSERT INTO users (phone, password) VALUES ('9876543210', '"
                + sha256("1234") + "')");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS users");
        db.execSQL("DROP TABLE IF EXISTS history");
        db.execSQL("DROP TABLE IF EXISTS contacts");
        db.execSQL("DROP TABLE IF EXISTS alerts");
        onCreate(db);
    }

    // =========================================================================
    //  PASSWORD HASHING
    // =========================================================================

    public static String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes());
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                String h = Integer.toHexString(0xff & b);
                if (h.length() == 1) hex.append('0');
                hex.append(h);
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            return input;
        }
    }

    // =========================================================================
    //  USERS
    // =========================================================================

    public boolean checkUser(String phone, String password) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id FROM users WHERE phone=? AND password=?",
                new String[]{phone, sha256(password)});
        boolean exists = c.getCount() > 0;
        c.close();
        return exists;
    }

    public boolean phoneExists(String phone) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id FROM users WHERE phone=?",
                new String[]{phone});
        boolean exists = c.getCount() > 0;
        c.close();
        return exists;
    }

    public boolean registerUser(String phone, String password) {
        ContentValues cv = new ContentValues();
        cv.put("phone",    phone);
        cv.put("password", sha256(password));
        return getWritableDatabase().insert("users", null, cv) != -1;
    }

    public boolean deleteUser(int id) {
        return getWritableDatabase().delete("users", "id=?",
                new String[]{String.valueOf(id)}) > 0;
    }

    public int getTotalUsers() {
        Cursor c = getReadableDatabase().rawQuery("SELECT id FROM users", null);
        int count = c.getCount();
        c.close();
        return count;
    }

    public Cursor getAllUsers() {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM users ORDER BY id DESC", null);
    }

    // =========================================================================
    //  HISTORY
    // =========================================================================

    public void insertHistory(String action) {
        ContentValues cv = new ContentValues();
        cv.put(COL_HIST_ACTION, action);
        getWritableDatabase().insert("history", null, cv);
    }

    public Cursor getHistory() {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM history ORDER BY id DESC", null);
    }

    // =========================================================================
    //  CONTACTS
    // =========================================================================

    public boolean insertContact(String name, String phone) {
        ContentValues cv = new ContentValues();
        cv.put("name",  name);
        cv.put("phone", phone);
        return getWritableDatabase().insert("contacts", null, cv) != -1;
    }

    public void ensureEmergencyContacts() {
        insertContactIfMissing("Police", "100");
        insertContactIfMissing("Ambulance", "108");
        insertContactIfMissing("Women Helpline", "1091");
        insertContactIfMissing("Emergency", "112");
    }

    private void insertContactIfMissing(String name, String phone) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id FROM contacts WHERE phone=?",
                new String[]{phone});
        boolean exists = c.getCount() > 0;
        c.close();
        if (!exists) {
            insertContact(name, phone);
        }
    }

    public Cursor getContacts() {
        return getReadableDatabase().rawQuery("SELECT * FROM contacts", null);
    }

    // =========================================================================
    //  ALERTS
    // =========================================================================

    public boolean insertAlert(String reason, String location, String time) {
        ContentValues cv = new ContentValues();
        cv.put("reason",   reason);
        cv.put("location", location);
        cv.put("time",     time);
        cv.put("status",   "unresolved");
        return getWritableDatabase().insert("alerts", null, cv) != -1;
    }

    public Cursor getAlerts() {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM alerts ORDER BY id DESC", null);
    }

    public boolean resolveAlert(int id) {
        ContentValues cv = new ContentValues();
        cv.put("status", "resolved");
        return getWritableDatabase().update("alerts", cv, "id=?",
                new String[]{String.valueOf(id)}) > 0;
    }

    public int getUnresolvedAlertCount() {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id FROM alerts WHERE status='unresolved'", null);
        int count = c.getCount();
        c.close();
        return count;
    }
}
