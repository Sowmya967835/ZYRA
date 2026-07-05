package com.example.zyra;

import android.Manifest;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class SOSActivity extends AppCompatActivity {

    private static final int REQUEST_SOS_PERMISSIONS = 500;

    ImageView         btnSOS;
    Button            btnTestSiren, btnStopSiren;
    TextView          txtStatus;
    ProtectionService protectionService;
    boolean           isBound = false;

    ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            ProtectionService.LocalBinder binder =
                    (ProtectionService.LocalBinder) service;
            protectionService = binder.getService();
            isBound           = true;
            updateStatus();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            isBound = false;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sos);

        btnSOS    = findViewById(R.id.btnSOS);
        txtStatus = findViewById(R.id.txtStatus);
        btnTestSiren = findViewById(R.id.btnTestSiren);
        btnStopSiren = findViewById(R.id.btnStopSiren);

        startProtectionServiceIfAllowed();

        // Manual SOS button
        btnSOS.setOnClickListener(v -> {
            if (isBound) {
                protectionService.triggerSOS("Manual SOS button pressed");
                txtStatus.setText("SOS SENT!");
                txtStatus.setTextColor(android.graphics.Color.RED);
                Toast.makeText(this, "SOS Triggered!", Toast.LENGTH_SHORT).show();
            } else {
                // Service not bound yet — trigger directly via DB
                DatabaseHelper db = new DatabaseHelper(this);
                String time = new java.text.SimpleDateFormat(
                        "dd-MM-yyyy HH:mm:ss", java.util.Locale.getDefault())
                        .format(new java.util.Date());
                db.insertHistory("[SOS] Manual SOS | No location | " + time);
                db.insertAlert("Manual SOS", "No location", time);
                db.close();
                Toast.makeText(this, "SOS recorded!", Toast.LENGTH_SHORT).show();
            }
        });

        btnTestSiren.setOnClickListener(v -> {
            if (isBound) {
                protectionService.startSirenForTest();
                Toast.makeText(this, "Siren started", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Protection service is starting. Try again.", Toast.LENGTH_SHORT).show();
                startProtectionServiceIfAllowed();
            }
        });

        btnStopSiren.setOnClickListener(v -> {
            if (isBound) {
                protectionService.stopSiren();
                Toast.makeText(this, "Siren stopped", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void startProtectionServiceIfAllowed() {
        if (!hasCorePermissions()) {
            ActivityCompat.requestPermissions(this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.SEND_SMS
                    },
                    REQUEST_SOS_PERMISSIONS);
            txtStatus.setText("Permissions needed for SOS");
            txtStatus.setTextColor(android.graphics.Color.YELLOW);
            return;
        }

        Intent serviceIntent = new Intent(this, ProtectionService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.startForegroundService(this, serviceIntent);
        } else {
            startService(serviceIntent);
        }
        bindService(serviceIntent, connection, BIND_AUTO_CREATE);
    }

    private boolean hasCorePermissions() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void updateStatus() {
        if (!isBound) return;
        SharedPreferences prefs = getSharedPreferences("ZyraPrefs", MODE_PRIVATE);
        boolean voice = prefs.getBoolean("voiceEnabled", true);
        boolean shake = prefs.getBoolean("shakeEnabled", true);
        boolean protection = protectionService.isProtectionActive();

        txtStatus.setText(protection ? "Protection Active" : "Protection Inactive");
        txtStatus.setTextColor(protection
                ? android.graphics.Color.GREEN
                : android.graphics.Color.RED);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_SOS_PERMISSIONS && hasCorePermissions()) {
            startProtectionServiceIfAllowed();
        }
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
