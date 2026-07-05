package com.example.zyra;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

public class SignUpActivity extends AppCompatActivity {

    private EditText etPhone, etPassword, etConfirmPassword;
    private ImageButton btnTogglePass, btnToggleConfirm, btnBack;
    private Button btnSignUp;
    private TextView tvLogin;
    private DatabaseHelper db;

    private boolean passVisible = false;
    private boolean confirmVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);

        db = new DatabaseHelper(this);

        etPhone           = findViewById(R.id.etPhone);
        etPassword        = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        btnTogglePass     = findViewById(R.id.btnTogglePass);
        btnToggleConfirm  = findViewById(R.id.btnToggleConfirm);
        btnSignUp         = findViewById(R.id.btnSignUp);
        tvLogin           = findViewById(R.id.tvLogin);
        btnBack           = findViewById(R.id.btnBack);

        // Toggle password visibility
        btnTogglePass.setOnClickListener(v -> {
            passVisible = !passVisible;
            etPassword.setTransformationMethod(
                    passVisible ? HideReturnsTransformationMethod.getInstance()
                            : PasswordTransformationMethod.getInstance());
            etPassword.setSelection(etPassword.getText().length());
        });

        btnToggleConfirm.setOnClickListener(v -> {
            confirmVisible = !confirmVisible;
            etConfirmPassword.setTransformationMethod(
                    confirmVisible ? HideReturnsTransformationMethod.getInstance()
                            : PasswordTransformationMethod.getInstance());
            etConfirmPassword.setSelection(etConfirmPassword.getText().length());
        });

        btnSignUp.setOnClickListener(v -> attemptSignUp());

        tvLogin.setOnClickListener(v -> {
            startActivity(new Intent(this, UserLoginActivity.class));
            finish();
        });

        btnBack.setOnClickListener(v -> finish());
    }

    private void attemptSignUp() {
        String phone    = etPhone.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirm  = etConfirmPassword.getText().toString().trim();

        // Validations
        if (TextUtils.isEmpty(phone)) {
            etPhone.setError("Enter mobile number");
            etPhone.requestFocus();
            return;
        }
        if (phone.length() != 10) {
            etPhone.setError("Enter valid 10-digit number");
            etPhone.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Enter password");
            etPassword.requestFocus();
            return;
        }
        if (password.length() < 4) {
            etPassword.setError("Password must be at least 4 characters");
            etPassword.requestFocus();
            return;
        }
        if (!password.equals(confirm)) {
            etConfirmPassword.setError("Passwords do not match");
            etConfirmPassword.requestFocus();
            return;
        }
        if (db.phoneExists(phone)) {
            etPhone.setError("This number is already registered");
            etPhone.requestFocus();
            return;
        }

        // Register
        boolean success = db.registerUser(phone, password);
        if (success) {
            db.insertHistory("New user registered: " + phone);
            Toast.makeText(this, "Account created! Please login.", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, UserLoginActivity.class));
            finish();
        } else {
            Toast.makeText(this, "Registration failed. Try again.", Toast.LENGTH_SHORT).show();
        }
    }
}