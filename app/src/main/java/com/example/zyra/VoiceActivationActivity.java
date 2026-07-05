package com.example.zyra;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class VoiceActivationActivity extends AppCompatActivity {

    private static final int REQUEST_RECORD_AUDIO = 101;
    private static final String PREFS_NAME = "zyra_prefs";
    private static final String KEY_VOICE_ENABLED = "voice_enabled";
    private static final String KEY_CUSTOM_KEYWORDS = "custom_keywords";

    private static final List<String> DEFAULT_KEYWORDS = Arrays.asList(
            "help me", "sos", "emergency", "danger", "call for help", "save me", "help"
    );

    private SpeechRecognizer speechRecognizer;
    private Intent recognizerIntent;
    private Switch switchVoice;
    private TextView tvStatus;
    private TextView tvLastHeard;
    private TextView tvKeywords;
    private EditText etCustomKeyword;
    private Button btnAddKeyword;
    private Button btnTestMic;
    private boolean voiceEnabled = false;
    private final ArrayList<String> activeKeywords = new ArrayList<>();
    private final Handler restartHandler = new Handler(Looper.getMainLooper());
    private final Runnable restartRunnable = this::startListening;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_voice_detection);

        bindViews();
        loadPrefs();
        buildRecognizerIntent();
        showKeywords();

        switchVoice.setOnCheckedChangeListener((btn, isChecked) -> {
            voiceEnabled = isChecked;
            savePrefs();
            if (isChecked) {
                requestMicAndStart();
            } else {
                stopListening();
                setStatus("Voice detection OFF", false);
            }
        });

        btnAddKeyword.setOnClickListener(v -> addCustomKeyword());
        btnTestMic.setOnClickListener(v -> testMicOnce());

        if (voiceEnabled) {
            requestMicAndStart();
        }
    }

    private void bindViews() {
        switchVoice = findViewById(R.id.switch_voice);
        tvStatus = findViewById(R.id.tv_voice_status);
        tvLastHeard = findViewById(R.id.tv_last_heard);
        tvKeywords = findViewById(R.id.tv_keywords);
        etCustomKeyword = findViewById(R.id.et_custom_keyword);
        btnAddKeyword = findViewById(R.id.btn_add_keyword);
        btnTestMic = findViewById(R.id.btn_test_mic);
    }

    private void loadPrefs() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        voiceEnabled = prefs.getBoolean(KEY_VOICE_ENABLED, false);
        switchVoice.setChecked(voiceEnabled);
    }

    private void savePrefs() {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_VOICE_ENABLED, voiceEnabled)
                .apply();
    }

    private void showKeywords() {
        activeKeywords.clear();
        activeKeywords.addAll(DEFAULT_KEYWORDS);

        String saved = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .getString(KEY_CUSTOM_KEYWORDS, "");
        if (saved != null && !saved.trim().isEmpty()) {
            for (String item : saved.split(",")) {
                String keyword = item.trim().toLowerCase(Locale.getDefault());
                if (!keyword.isEmpty() && !activeKeywords.contains(keyword)) {
                    activeKeywords.add(keyword);
                }
            }
        }

        tvKeywords.setText(String.join(" | ", activeKeywords));
    }

    private void addCustomKeyword() {
        String keyword = etCustomKeyword.getText().toString().trim().toLowerCase(Locale.getDefault());
        if (keyword.isEmpty()) {
            Toast.makeText(this, "Enter a voice keyword", Toast.LENGTH_SHORT).show();
            return;
        }

        Set<String> all = new LinkedHashSet<>(activeKeywords);
        all.add(keyword);
        StringBuilder custom = new StringBuilder();
        for (String item : all) {
            if (!DEFAULT_KEYWORDS.contains(item)) {
                if (custom.length() > 0) custom.append(",");
                custom.append(item);
            }
        }

        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putString(KEY_CUSTOM_KEYWORDS, custom.toString())
                .apply();

        etCustomKeyword.setText("");
        showKeywords();
        Toast.makeText(this, "Voice keyword added", Toast.LENGTH_SHORT).show();
    }

    private void setStatus(String msg, boolean active) {
        tvStatus.setText(msg);
        tvStatus.setTextColor(ContextCompat.getColor(this,
                active ? R.color.colorAccent : android.R.color.darker_gray));
    }

    private void buildRecognizerIntent() {
        recognizerIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        recognizerIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        recognizerIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        recognizerIntent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        recognizerIntent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L);
        recognizerIntent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L);
    }

    private void requestMicAndStart() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            initRecognizerAndStart();
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    REQUEST_RECORD_AUDIO);
        }
    }

    private void initRecognizerAndStart() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Speech recognition is not available on this device", Toast.LENGTH_LONG).show();
            switchVoice.setChecked(false);
            return;
        }
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
        }
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechRecognizer.setRecognitionListener(new VoiceListener());
        startListening();
    }

    private void startListening() {
        if (!voiceEnabled || speechRecognizer == null) return;
        speechRecognizer.startListening(recognizerIntent);
        setStatus("Listening for SOS keywords...", true);
    }

    private void stopListening() {
        restartHandler.removeCallbacks(restartRunnable);
        if (speechRecognizer != null) {
            speechRecognizer.stopListening();
        }
    }

    private void testMicOnce() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestMicAndStart();
            return;
        }
        tvLastHeard.setText("Testing mic - speak now");
        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        }
        speechRecognizer.setRecognitionListener(new TestListener());
        speechRecognizer.startListening(recognizerIntent);
    }

    private void checkForKeyword(ArrayList<String> results) {
        for (String result : results) {
            String lower = result.toLowerCase(Locale.getDefault()).trim();
            tvLastHeard.setText("Heard: \"" + result + "\"");
            for (String keyword : activeKeywords) {
                if (lower.contains(keyword)) {
                    triggerSOS(keyword);
                    return;
                }
            }
        }
    }

    private void triggerSOS(String triggeredWord) {
        setStatus("SOS TRIGGERED via voice: \"" + triggeredWord + "\"", true);
        Toast.makeText(this, "SOS triggered!", Toast.LENGTH_SHORT).show();

        DatabaseHelper db = new DatabaseHelper(this);
        String time = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault())
                .format(new Date());
        db.insertHistory("[SOS] Voice keyword: \"" + triggeredWord + "\" | No location | " + time);
        db.insertAlert("Voice keyword: \"" + triggeredWord + "\"", "No location", time);
        db.close();

        Intent sos = new Intent(this, SOSActivity.class);
        sos.putExtra("triggered_by", "voice");
        sos.putExtra("trigger_word", triggeredWord);
        startActivity(sos);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_RECORD_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                initRecognizerAndStart();
            } else {
                switchVoice.setChecked(false);
                voiceEnabled = false;
                savePrefs();
                Toast.makeText(this, "Microphone permission is required", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onDestroy() {
        restartHandler.removeCallbacks(restartRunnable);
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
        }
        super.onDestroy();
    }

    private class VoiceListener implements RecognitionListener {
        @Override public void onReadyForSpeech(Bundle params) { setStatus("Listening for SOS keywords...", true); }
        @Override public void onBeginningOfSpeech() { setStatus("Hearing speech...", true); }
        @Override public void onRmsChanged(float rmsdB) {}
        @Override public void onBufferReceived(byte[] buffer) {}
        @Override public void onEndOfSpeech() { setStatus("Processing...", false); }
        @Override public void onPartialResults(Bundle partialResults) {}
        @Override public void onEvent(int eventType, Bundle params) {}

        @Override
        public void onResults(Bundle results) {
            ArrayList<String> heard = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            if (heard != null) checkForKeyword(heard);
            if (voiceEnabled) restartHandler.postDelayed(restartRunnable, 300);
        }

        @Override
        public void onError(int error) {
            if (voiceEnabled) restartHandler.postDelayed(restartRunnable, 1000);
        }
    }

    private class TestListener implements RecognitionListener {
        @Override public void onReadyForSpeech(Bundle params) {}
        @Override public void onBeginningOfSpeech() {}
        @Override public void onRmsChanged(float rmsdB) {}
        @Override public void onBufferReceived(byte[] buffer) {}
        @Override public void onEndOfSpeech() {}
        @Override public void onPartialResults(Bundle partialResults) {}
        @Override public void onEvent(int eventType, Bundle params) {}

        @Override
        public void onResults(Bundle results) {
            ArrayList<String> heard = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            if (heard != null && !heard.isEmpty()) {
                tvLastHeard.setText("Mic test heard: \"" + heard.get(0) + "\"");
            } else {
                tvLastHeard.setText("Mic test: nothing heard");
            }
            if (voiceEnabled) {
                speechRecognizer.setRecognitionListener(new VoiceListener());
                restartHandler.postDelayed(restartRunnable, 500);
            }
        }

        @Override
        public void onError(int error) {
            tvLastHeard.setText("Mic test error " + error + ". Try again.");
            if (voiceEnabled) {
                speechRecognizer.setRecognitionListener(new VoiceListener());
                restartHandler.postDelayed(restartRunnable, 1000);
            }
        }
    }
}
