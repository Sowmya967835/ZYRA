package com.example.zyra;

import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.IBinder;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat; // Updated to SwitchCompat

public class SettingsActivity extends AppCompatActivity {

    LinearLayout btnMode, btnHelp, btnAbout, btnLogout;
    TextView txtMode;
    SwitchCompat switchVoice, switchShake; // Updated Type

    SharedPreferences prefs;
    ProtectionService protectionService;
    boolean isBound = false;

    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            ProtectionService.LocalBinder binder = (ProtectionService.LocalBinder) service;
            protectionService = binder.getService();
            isBound = true;
            // Sync UI with current service state
            switchVoice.setChecked(protectionService.isVoiceEnabled());
            switchShake.setChecked(protectionService.isShakeEnabled());
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            isBound = false;
        }
    };

    @SuppressWarnings("SpellCheckingInspection") // Clears the 'Zyra' typo warning
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        // Initialize Views - IDs now match XML exactly
        btnMode = findViewById(R.id.btnMode);
        btnHelp = findViewById(R.id.btnHelp);
        btnAbout = findViewById(R.id.btnAbout);
        btnLogout = findViewById(R.id.btnLogout);
        txtMode = findViewById(R.id.txtMode);
        switchVoice = findViewById(R.id.switchVoice);
        switchShake = findViewById(R.id.switchShake);

        prefs = getSharedPreferences("ZyraPrefs", MODE_PRIVATE);

        // Load saved states
        String mode = prefs.getString("mode", "Normal Mode");
        txtMode.setText(mode);
        switchVoice.setChecked(prefs.getBoolean("voiceEnabled", true));
        switchShake.setChecked(prefs.getBoolean("shakeEnabled", true));

        // Bind to the Protection Background Service
        Intent serviceIntent = new Intent(this, ProtectionService.class);
        bindService(serviceIntent, connection, BIND_AUTO_CREATE);

        // Toggle Mode logic
        btnMode.setOnClickListener(v -> {
            String current = txtMode.getText().toString();
            String newMode = current.equals("Normal Mode") ? "Silent Mode" : "Normal Mode";
            txtMode.setText(newMode);
            prefs.edit().putString("mode", newMode).apply();
            if (isBound) {
                protectionService.setSilentMode(newMode.equals("Silent Mode"));
            }
            Toast.makeText(this, "Mode: " + newMode, Toast.LENGTH_SHORT).show();
        });

        switchVoice.setOnCheckedChangeListener((btn, isChecked) -> {
            prefs.edit().putBoolean("voiceEnabled", isChecked).apply();
            if (isBound) protectionService.setVoiceEnabled(isChecked);
        });

        switchShake.setOnCheckedChangeListener((btn, isChecked) -> {
            prefs.edit().putBoolean("shakeEnabled", isChecked).apply();
            if (isBound) protectionService.setShakeEnabled(isChecked);
        });

        btnHelp.setOnClickListener(v -> startActivity(new Intent(this, HelpActivity.class)));

        btnAbout.setOnClickListener(v -> Toast.makeText(this, "Zyra Secure v1.0", Toast.LENGTH_SHORT).show());

        btnLogout.setOnClickListener(v -> {
            prefs.edit().clear().apply();
            // Assuming SessionManager handles database clear
            new SessionManager(this).logout(this);
            Intent i = new Intent(this, RoleSelectActivity.class);
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
        });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (isBound) {
            unbindService(connection);
            isBound = false;
        }
    }
}