package com.example.zyra;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.telephony.SmsManager;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.app.NotificationCompat;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class ProtectionService extends Service implements SensorEventListener {

    private static final String TAG                = "ProtectionService";
    private static final String CHANNEL_ID         = "zyra_channel";
    private static final int    NOTIF_ID           = 101;
    private static final int    ALERT_ID           = 102;
    private static final float  SHAKE_THRESHOLD    = 800f;
    private static final int    SHAKE_WAIT_MS      = 1000;
    private static final int    SHAKE_COUNT_NEEDED = 3;

    private static final String[] KEYWORDS = {
            "help", "sos", "emergency", "save me", "bachao", "danger"
    };

    private DatabaseHelper   dbHelper;
    private LocationManager  locationManager;
    private SpeechRecognizer speechRecognizer;
    private SensorManager    sensorManager;
    private Sensor           accelerometer;
    private ToneGenerator    toneGenerator;
    private Handler          sirenHandler;

    private double  lastLat          = 0.0;
    private double  lastLng          = 0.0;
    private float   lastX            = 0f;
    private float   lastY            = 0f;
    private float   lastZ            = 0f;
    private long    lastShakeTime    = 0;
    private int     shakeCount       = 0;
    private boolean firstShakeRead   = true;
    private boolean sirenRunning     = false;
    private boolean voiceEnabled     = true;
    private boolean shakeEnabled     = true;
    private boolean protectionActive = true;
    private boolean silentMode       = false;

    private final IBinder binder = new LocalBinder();

    public class LocalBinder extends Binder {
        public ProtectionService getService() {
            return ProtectionService.this;
        }
    }

    // =========================================================================
    //  LIFECYCLE
    // =========================================================================

    @Override
    public void onCreate() {
        super.onCreate();
        dbHelper     = new DatabaseHelper(this);
        sirenHandler = new Handler(Looper.getMainLooper());
        createChannel();
        startForeground(NOTIF_ID, buildNotification());
        if (hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)) {
            startLocationUpdates();
        }
        if (hasPermission(Manifest.permission.RECORD_AUDIO)) {
            startVoiceRecognition();
        }
        startShakeDetection();
        Log.d(TAG, "ProtectionService created");
    }

    private boolean hasPermission(String permission) {
        return ContextCompat.checkSelfPermission(this, permission)
                == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            protectionActive = intent.getBooleanExtra("protection_active", true);
            silentMode       = intent.getBooleanExtra("silent_mode",       false);
            voiceEnabled     = intent.getBooleanExtra("voice_enabled",     true);
            shakeEnabled     = intent.getBooleanExtra("shake_enabled",     true);
        }
        return START_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public void onDestroy() {
        stopLocationUpdates();
        stopVoiceRecognition();
        stopShakeDetection();
        stopSiren();
        if (dbHelper != null) dbHelper.close();
        super.onDestroy();
        Log.d(TAG, "ProtectionService destroyed");
    }

    // =========================================================================
    //  NOTIFICATION
    // =========================================================================

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "Zyra Protection", NotificationManager.IMPORTANCE_LOW
            );
            ch.setDescription("Zyra is monitoring your safety");
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    private Notification buildNotification() {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Zyra Secure Active")
                .setContentText("Protection mode is running. You are safe.")
                .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .build();
    }

    private void showAlertNotification(String msg) {
        Notification n = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("UNSAFE CONDITION DETECTED")
                .setContentText(msg)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setVibrate(new long[]{0, 500, 200, 500})
                .build();
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(ALERT_ID, n);
    }

    // =========================================================================
    //  LOCATION — FIX: Added NETWORK_PROVIDER fallback
    // =========================================================================

    private final LocationListener locationListener = new LocationListener() {
        @Override
        public void onLocationChanged(@NonNull Location loc) {
            lastLat = loc.getLatitude();
            lastLng = loc.getLongitude();
            Log.d(TAG, "Location updated: " + lastLat + ", " + lastLng);
        }
        @Override public void onProviderEnabled(@NonNull String p)       {}
        @Override public void onProviderDisabled(@NonNull String p)      {}
        @Override public void onStatusChanged(String p, int s, Bundle e) {}
    };

    private void startLocationUpdates() {
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (locationManager == null) return;

        try {
            // Primary: GPS (accurate, outdoor)
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER, 5000L, 5f, locationListener
                );
                Log.d(TAG, "GPS provider started");
            }

            // Fallback: Network (works indoors, faster first fix)
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER, 5000L, 5f, locationListener
                );
                Log.d(TAG, "Network provider started");
            }

            // If neither is available, try to use last known location
            if (lastLat == 0.0 && lastLng == 0.0) {
                Location lastKnown = getLastKnownLocation();
                if (lastKnown != null) {
                    lastLat = lastKnown.getLatitude();
                    lastLng = lastKnown.getLongitude();
                    Log.d(TAG, "Using last known location: " + lastLat + ", " + lastLng);
                }
            }

        } catch (SecurityException e) {
            Log.e(TAG, "No location permission: " + e.getMessage());
        }
    }

    private Location getLastKnownLocation() {
        Location best = null;
        try {
            for (String provider : new String[]{
                    LocationManager.GPS_PROVIDER,
                    LocationManager.NETWORK_PROVIDER}) {
                Location loc = locationManager.getLastKnownLocation(provider);
                if (loc == null) continue;
                if (best == null || loc.getAccuracy() < best.getAccuracy()) {
                    best = loc;
                }
            }
        } catch (SecurityException e) {
            Log.e(TAG, "Last known location failed: " + e.getMessage());
        }
        return best;
    }

    private void stopLocationUpdates() {
        if (locationManager != null) {
            locationManager.removeUpdates(locationListener);
            locationManager = null;
        }
    }

    // =========================================================================
    //  SHAKE DETECTION
    // =========================================================================

    private void startShakeDetection() {
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sensorManager == null) return;
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (accelerometer == null) {
            Log.w(TAG, "No accelerometer on this device");
            return;
        }
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
        Log.d(TAG, "Shake detection started");
    }

    private void stopShakeDetection() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
            sensorManager = null;
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!shakeEnabled || !protectionActive) return;
        if (event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) return;

        float x = event.values[0];
        float y = event.values[1];
        float z = event.values[2];

        if (firstShakeRead) {
            lastX = x; lastY = y; lastZ = z;
            firstShakeRead = false;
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
                Log.d(TAG, "Shake #" + shakeCount);
                if (shakeCount >= SHAKE_COUNT_NEEDED) {
                    shakeCount = 0;
                    triggerSOS("Phone shaken " + SHAKE_COUNT_NEEDED + " times");
                }
            }
        }

        lastX = x;
        lastY = y;
        lastZ = z;
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    // =========================================================================
    //  VOICE RECOGNITION
    // =========================================================================

    private void startVoiceRecognition() {
        if (!voiceEnabled) return;
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Log.w(TAG, "Speech recognition not available");
            return;
        }
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechRecognizer.setRecognitionListener(new RecognitionListener() {

            @Override
            public void onResults(Bundle results) {
                ArrayList<String> matches =
                        results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null) {
                    for (String phrase : matches) {
                        if (hasKeyword(phrase.toLowerCase(Locale.getDefault()))) {
                            triggerSOS("Voice keyword: \"" + phrase + "\"");
                            break;
                        }
                    }
                }
                if (voiceEnabled) listenAgain();
            }

            @Override
            public void onError(int error) {
                Log.w(TAG, "Voice error: " + error);
                if (voiceEnabled) {
                    new Handler(Looper.getMainLooper())
                            .postDelayed(() -> listenAgain(), 3000);
                }
            }

            @Override public void onReadyForSpeech(Bundle b)    {}
            @Override public void onBeginningOfSpeech()          {}
            @Override public void onRmsChanged(float v)          {}
            @Override public void onBufferReceived(byte[] b)     {}
            @Override public void onEndOfSpeech()                {}
            @Override public void onPartialResults(Bundle b)     {}
            @Override public void onEvent(int t, Bundle b)       {}
        });
        listenAgain();
    }

    private void listenAgain() {
        if (speechRecognizer == null) return;
        new Handler(Looper.getMainLooper()).post(() -> {
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
            i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
            speechRecognizer.startListening(i);
        });
    }

    private boolean hasKeyword(String text) {
        for (String kw : KEYWORDS) {
            if (text.contains(kw)) return true;
        }
        return false;
    }

    private void stopVoiceRecognition() {
        voiceEnabled = false;
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
            speechRecognizer = null;
        }
    }

    // =========================================================================
    //  SOS TRIGGER
    // =========================================================================

    public void triggerSOS(String reason) {
        if (!protectionActive) return;
        Log.d(TAG, "SOS TRIGGERED: " + reason);
        saveHistory(reason);
        showAlertNotification("SOS sent! Contacts are being notified.");
        if (!silentMode) startSiren();
        sendSMSToContacts(reason);
    }

    // =========================================================================
    //  HISTORY
    // =========================================================================

    private void saveHistory(String reason) {
        String time  = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault())
                .format(new Date());
        String link  = "https://maps.google.com/?q=" + lastLat + "," + lastLng;
        String entry = "[SOS] " + reason + " | " + link + " | " + time;
        dbHelper.insertHistory(entry);
        dbHelper.insertAlert(reason, link, time);
        Log.d(TAG, "History saved: " + entry);
    }

    // =========================================================================
    //  SMS — FIX: SmsManager.getDefault() replaced for Android 12+ compatibility
    // =========================================================================

    private void sendSMSToContacts(String reason) {
        if (!hasPermission(Manifest.permission.SEND_SMS)) {
            Log.w(TAG, "SMS permission missing; alert saved but SMS not sent");
            return;
        }
        Cursor cursor = dbHelper.getContacts();
        if (cursor == null) return;
        String link = "https://maps.google.com/?q=" + lastLat + "," + lastLng;
        String msg  = "ZYRA SOS ALERT\n"
                + "Someone needs help!\n"
                + "Reason: " + reason + "\n"
                + "Location: " + link;
        while (cursor.moveToNext()) {
            String name  = cursor.getString(
                    cursor.getColumnIndexOrThrow(DatabaseHelper.COL_NAME));
            String phone = cursor.getString(
                    cursor.getColumnIndexOrThrow(DatabaseHelper.COL_PHONE));
            sendSMS(phone, name, msg);
        }
        cursor.close();
    }

    private void sendSMS(String phone, String name, String message) {
        try {
            SmsManager sms = getSmsManager();
            ArrayList<String> parts = sms.divideMessage(message);
            sms.sendMultipartTextMessage(phone, null, parts, null, null);
            Log.d(TAG, "SMS sent to " + name + " [" + phone + "]");
        } catch (Exception e) {
            Log.e(TAG, "SMS failed to " + phone + ": " + e.getMessage());
        }
    }

    private SmsManager getSmsManager() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12+ — use context-based method
            return getSystemService(SmsManager.class);
        } else {
            // Below Android 12 — use legacy method
            return SmsManager.getDefault();
        }
    }

    // =========================================================================
    //  SIREN
    // =========================================================================

    private final Runnable sirenBeep = new Runnable() {
        @Override
        public void run() {
            if (!sirenRunning) return;
            if (toneGenerator != null) {
                toneGenerator.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 800);
            }
            sirenHandler.postDelayed(this, 1000);
        }
    };

    private void startSiren() {
        if (sirenRunning) return;
        sirenRunning  = true;
        toneGenerator = new ToneGenerator(AudioManager.STREAM_ALARM, 100);
        sirenHandler.post(sirenBeep);
        sirenHandler.postDelayed(this::stopSiren, 30000);
        Log.d(TAG, "Siren started");
    }

    public void startSirenForTest() {
        startSiren();
    }

    public void stopSiren() {
        sirenRunning = false;
        sirenHandler.removeCallbacks(sirenBeep);
        if (toneGenerator != null) {
            toneGenerator.release();
            toneGenerator = null;
        }
        Log.d(TAG, "Siren stopped");
    }

    // =========================================================================
    //  PUBLIC CONTROLS
    // =========================================================================

    public void setProtectionActive(boolean v) { protectionActive = v; }
    public void setSilentMode(boolean v)        { silentMode = v; }
    public void setShakeEnabled(boolean v)      { shakeEnabled = v; }
    public void setVoiceEnabled(boolean v) {
        voiceEnabled = v;
        if (v) startVoiceRecognition();
        else   stopVoiceRecognition();
    }

    public boolean isProtectionActive() { return protectionActive; }
    public boolean isShakeEnabled()     { return shakeEnabled; }
    public boolean isVoiceEnabled()     { return voiceEnabled; }
    public double  getLastLat()         { return lastLat; }
    public double  getLastLng()         { return lastLng; }
}
