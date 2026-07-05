package com.example.zyra;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;

public class HomeActivity extends AppCompatActivity {

    private static final int REQUEST_SAFETY_PERMISSIONS = 700;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        Button sosBtn        = findViewById(R.id.btnSOS);
        Button voiceBtn      = findViewById(R.id.btnVoice);
        Button mapBtn        = findViewById(R.id.btnMap);
        Button protectionBtn = findViewById(R.id.protectionBtn);
        Button historyBtn    = findViewById(R.id.btnHistory);
        Button settingsBtn   = findViewById(R.id.btnSettings);
        Button helpBtn       = findViewById(R.id.btnHelp);

        requestSafetyPermissions();

        // SEND SOS
        sosBtn.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, SOSActivity.class)));

        // VOICE SOS
        voiceBtn.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, VoiceActivationActivity.class)));

        // SAFETY MAP
        mapBtn.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, SafetyMapsActivity.class)));

        // PROTECTION MODE
        protectionBtn.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, ShakeDetectionActivity.class)));

        // ALERT HISTORY
        historyBtn.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, HistoryActivity.class)));

        // SETTINGS
        settingsBtn.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, SettingsActivity.class)));

        // HELP
        helpBtn.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, ContactActivity.class)));
    }

    private void requestSafetyPermissions() {
        ArrayList<String> missing = new ArrayList<>();

        addIfMissing(missing, Manifest.permission.ACCESS_FINE_LOCATION);
        addIfMissing(missing, Manifest.permission.RECORD_AUDIO);
        addIfMissing(missing, Manifest.permission.SEND_SMS);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            addIfMissing(missing, Manifest.permission.POST_NOTIFICATIONS);
        }

        if (!missing.isEmpty()) {
            ActivityCompat.requestPermissions(this,
                    missing.toArray(new String[0]),
                    REQUEST_SAFETY_PERMISSIONS);
        }
    }

    private void addIfMissing(ArrayList<String> missing, String permission) {
        if (ContextCompat.checkSelfPermission(this, permission)
                != PackageManager.PERMISSION_GRANTED) {
            missing.add(permission);
        }
    }
}
