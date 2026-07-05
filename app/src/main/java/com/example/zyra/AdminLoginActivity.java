package com.example.zyra;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class AdminLoginActivity extends AppCompatActivity {

    // SHA-256 of "1234" — update this hash when you change the admin password
    private static final String ADMIN_USERNAME  = "admin";
    private static final String ADMIN_PASS_HASH =
            "03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4";

    private static final String PREF_ADMIN    = "zyra_admin_session";
    private static final String KEY_LOGGED_IN = "isLoggedIn";

    private EditText          etUsername, etPassword;
    private Button            btnLogin;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_login);

        etUsername = findViewById(R.id.etAdminUser);
        etPassword = findViewById(R.id.etAdminPass);
        btnLogin   = findViewById(R.id.btnAdminLogin);
        prefs      = getSharedPreferences(PREF_ADMIN, MODE_PRIVATE);

        if (prefs.getBoolean(KEY_LOGGED_IN, false)) {
            goToDashboard();
            return;
        }

        btnLogin.setOnClickListener(v -> attemptLogin());
    }

    private void attemptLogin() {
        String user = etUsername.getText().toString().trim();
        String pass = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(user) || TextUtils.isEmpty(pass)) {
            Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        // FIX 3: No duplicate sha256 — reuse DatabaseHelper.sha256()
        String passHash = DatabaseHelper.sha256(pass);

        if (user.equals(ADMIN_USERNAME) && passHash != null && passHash.equals(ADMIN_PASS_HASH)) {
            prefs.edit().putBoolean(KEY_LOGGED_IN, true).apply();
            Toast.makeText(this, "Login Successful", Toast.LENGTH_SHORT).show();
            goToDashboard();
        } else {
            Toast.makeText(this, "Invalid Credentials", Toast.LENGTH_SHORT).show();
        }
    }

    private void goToDashboard() {
        startActivity(new Intent(this, AdminDashboardActivity.class));
        finish();
    }
}