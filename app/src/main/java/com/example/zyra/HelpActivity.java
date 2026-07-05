package com.example.zyra;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class HelpActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_help);

        // The help screen is a static guide — all steps and issues are shown
        // via string resources in the XML layout directly.
        // Only interactive element is the "Contact Support" button.
        Button btnContactSupport = findViewById(R.id.btnContactSupport);

        btnContactSupport.setOnClickListener(v -> {
            // Opens email client to contact support
            Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
            emailIntent.setData(Uri.parse("mailto:support@zyrasecure.com"));
            emailIntent.putExtra(Intent.EXTRA_SUBJECT, "ZYRA App Support Request");

            if (emailIntent.resolveActivity(getPackageManager()) != null) {
                startActivity(emailIntent);
            } else {
                Toast.makeText(this,
                        "No email app found. Contact: support@zyrasecure.com",
                        Toast.LENGTH_LONG).show();
            }
        });
    }
}