package com.example.zyra;

import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.IBinder;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class ShakeDetectionActivity extends AppCompatActivity implements SensorEventListener {

    Switch            switchShakeLocal;
    TextView          tvShakeStatus, tvShakeIndicator;
    Button            btnTestShake;
    ProtectionService protectionService;
    boolean           isBound = false;
    SharedPreferences prefs;

    SensorManager sensorManager;
    Sensor        accelerometer;

    float lastX = 0, lastY = 0, lastZ = 0;
    long  lastShakeTime  = 0;
    int   shakeCount     = 0;
    boolean firstRead    = true;

    private static final float SHAKE_THRESHOLD    = 800f;
    private static final int   SHAKE_WAIT_MS      = 1000;
    private static final int   SHAKE_COUNT_NEEDED = 3;

    ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            ProtectionService.LocalBinder binder =
                    (ProtectionService.LocalBinder) service;
            protectionService = binder.getService();
            isBound           = true;
            switchShakeLocal.setChecked(protectionService.isShakeEnabled());
            updateShakeStatus(protectionService.isShakeEnabled());
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            isBound = false;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shake_detection);

        prefs            = getSharedPreferences("ZyraPrefs", MODE_PRIVATE);
        switchShakeLocal = findViewById(R.id.switchShakeLocal);
        tvShakeStatus    = findViewById(R.id.tvShakeStatus);
        tvShakeIndicator = findViewById(R.id.tvShakeIndicator);
        btnTestShake     = findViewById(R.id.btnTestShake);

        switchShakeLocal.setChecked(prefs.getBoolean("shakeEnabled", true));
        updateShakeStatus(prefs.getBoolean("shakeEnabled", true));

        // Bind service
        Intent serviceIntent = new Intent(this, ProtectionService.class);
        bindService(serviceIntent, connection, BIND_AUTO_CREATE);

        // Start accelerometer for live indicator
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (accelerometer != null) {
                sensorManager.registerListener(this, accelerometer,
                        SensorManager.SENSOR_DELAY_UI);
            }
        }

        // Toggle shake on/off
        switchShakeLocal.setOnCheckedChangeListener((btn, isChecked) -> {
            prefs.edit().putBoolean("shakeEnabled", isChecked).apply();
            if (isBound) protectionService.setShakeEnabled(isChecked);
            updateShakeStatus(isChecked);
            Toast.makeText(this,
                    "Shake detection " + (isChecked ? "ON" : "OFF"),
                    Toast.LENGTH_SHORT).show();
        });

        // Simulate shake test
        btnTestShake.setOnClickListener(v -> {
            tvShakeIndicator.setText("SHAKE SIMULATED!");
            tvShakeIndicator.setTextColor(android.graphics.Color.RED);
            Toast.makeText(this, "Shake test triggered!", Toast.LENGTH_SHORT).show();
            if (isBound) {
                protectionService.triggerSOS("Test — shake simulated");
            }
        });
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) return;

        float x = event.values[0];
        float y = event.values[1];
        float z = event.values[2];

        if (firstRead) {
            lastX = x; lastY = y; lastZ = z;
            firstRead = false;
            return;
        }

        long now      = System.currentTimeMillis();
        long timeDiff = now - lastShakeTime;
        if (timeDiff < 1) timeDiff = 1;

        float deltaX = x - lastX;
        float deltaY = y - lastY;
        float deltaZ = z - lastZ;
        float speed  = Math.abs(deltaX + deltaY + deltaZ) / timeDiff * 10000;

        if (speed > SHAKE_THRESHOLD) {
            if (timeDiff > SHAKE_WAIT_MS) {
                shakeCount++;
                lastShakeTime = now;
                tvShakeIndicator.setText("Shake detected! Count: " + shakeCount);
                tvShakeIndicator.setTextColor(android.graphics.Color.YELLOW);

                if (shakeCount >= SHAKE_COUNT_NEEDED) {
                    shakeCount = 0;
                    tvShakeIndicator.setText("SOS TRIGGERED!");
                    tvShakeIndicator.setTextColor(android.graphics.Color.RED);
                    if (isBound) {
                        protectionService.triggerSOS("Phone shaken " + SHAKE_COUNT_NEEDED + " times");
                    }
                }
            }
        } else {
            if (shakeCount == 0) {
                tvShakeIndicator.setText("No shake detected");
                tvShakeIndicator.setTextColor(android.graphics.Color.WHITE);
            }
        }

        lastX = x; lastY = y; lastZ = z;
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    void updateShakeStatus(boolean active) {
        if (active) {
            tvShakeStatus.setText("Active");
            tvShakeStatus.setTextColor(android.graphics.Color.GREEN);
        } else {
            tvShakeStatus.setText("Inactive");
            tvShakeStatus.setTextColor(android.graphics.Color.GRAY);
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (sensorManager != null) sensorManager.unregisterListener(this);
        if (isBound) {
            unbindService(connection);
            isBound = false;
        }
    }
}
