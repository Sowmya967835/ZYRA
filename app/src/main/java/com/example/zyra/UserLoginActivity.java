package com.example.zyra;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

public class UserLoginActivity extends AppCompatActivity {

    private TextInputEditText etUsername, etPassword;
    private DatabaseHelper db;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_login);

        db = new DatabaseHelper(this);
        session = new SessionManager(this);

        // Auto login
        if (session.isLoggedIn() && !session.isAdmin()) {
            goToHome();
            return;
        }

        // Views
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);

        Button btnLogin = findViewById(R.id.btnLogin);
        TextView tvSignup = findViewById(R.id.tvSignup);

        // Login click
        btnLogin.setOnClickListener(v -> attemptLogin());

        // Signup click
        tvSignup.setOnClickListener(v -> {
            Intent i = new Intent(
                    UserLoginActivity.this,
                    SignUpActivity.class
            );
            startActivity(i);
        });
    }

    private void attemptLogin() {

        String phone = "";

        if (etUsername.getText() != null) {
            phone = etUsername.getText().toString().trim();
        }

        String password = "";

        if (etPassword.getText() != null) {
            password = etPassword.getText().toString().trim();
        }

        // Empty phone
        if (TextUtils.isEmpty(phone)) {
            etUsername.setError("Enter phone number");
            etUsername.requestFocus();
            return;
        }

        // Invalid phone
        if (phone.length() != 10) {
            etUsername.setError("Enter valid 10-digit number");
            etUsername.requestFocus();
            return;
        }

        // Empty password
        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Enter password");
            etPassword.requestFocus();
            return;
        }

        // Login success
        if (db.checkUser(phone, password)) {

            session.createUserSession(phone);

            Toast.makeText(
                    this,
                    "Login Successful",
                    Toast.LENGTH_SHORT
            ).show();

            goToHome();

        } else {

            Toast.makeText(
                    this,
                    "Invalid phone number or password",
                    Toast.LENGTH_SHORT
            ).show();

            etPassword.setText("");
        }
    }

    private void goToHome() {

        Intent i = new Intent(
                UserLoginActivity.this,
                com.example.zyra.HomeActivity.class
        );

        i.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(i);
        finish();
    }

    @Override
    protected void onDestroy() {

        if (db != null) {
            db.close();
        }

        super.onDestroy();
    }
}