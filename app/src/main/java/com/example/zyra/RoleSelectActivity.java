package com.example.zyra;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class RoleSelectActivity extends AppCompatActivity {

    Button btnUser, btnAdmin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_role_select);

        btnUser = findViewById(R.id.btnUser);
        btnAdmin = findViewById(R.id.btnAdmin);

        btnUser.setOnClickListener(v -> {

            Toast.makeText(this,
                    "Opening User Login",
                    Toast.LENGTH_SHORT).show();

            Intent intent = new Intent(
                    RoleSelectActivity.this,
                    UserLoginActivity.class);

            startActivity(intent);
        });

        btnAdmin.setOnClickListener(v -> {

            Toast.makeText(this,
                    "Opening Admin Login",
                    Toast.LENGTH_SHORT).show();

            Intent intent = new Intent(
                    RoleSelectActivity.this,
                    AdminLoginActivity.class);

            startActivity(intent);
        });
    }
}