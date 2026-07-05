package com.example.zyra;

import android.app.AlertDialog;
import android.database.Cursor;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class AdminAlertsActivity extends AppCompatActivity {

    private DatabaseHelper     db;
    private ListView           listAlerts;
    private ArrayList<Integer> alertIds;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_alerts);

        db         = new DatabaseHelper(this);
        listAlerts = findViewById(R.id.listAlerts);
        alertIds   = new ArrayList<>();

        loadAlerts();

        // Tap any alert to resolve it
        listAlerts.setOnItemClickListener((parent, view, position, id) ->
                confirmResolve(position));
    }

    private void loadAlerts() {
        alertIds.clear();
        ArrayList<String> data = new ArrayList<>();

        Cursor c = db.getAlerts();
        while (c.moveToNext()) {
            int    alertId  = c.getInt(c.getColumnIndexOrThrow("id"));
            String reason   = c.getString(c.getColumnIndexOrThrow("reason"));
            String location = c.getString(c.getColumnIndexOrThrow("location"));
            String time     = c.getString(c.getColumnIndexOrThrow("time"));
            String status   = c.getString(c.getColumnIndexOrThrow("status"));

            alertIds.add(alertId);
            data.add("Reason: "     + reason
                    + "\nLocation: " + location
                    + "\nTime: "     + time
                    + "\nStatus: "   + status.toUpperCase());
        }
        c.close();

        if (data.isEmpty()) {
            Toast.makeText(this, "No alerts yet", Toast.LENGTH_SHORT).show();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this,
                android.R.layout.simple_list_item_1, data) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);

                TextView text = view.findViewById(android.R.id.text1);

                text.setTextColor(Color.parseColor("#FFFFFF"));
                text.setTextSize(16f);
                text.setPadding(20, 18, 20, 18);

                view.setBackgroundColor(Color.TRANSPARENT);
                text.setBackgroundColor(Color.TRANSPARENT);

                return view;
            }
        };

        listAlerts.setAdapter(adapter);
    }

    private void confirmResolve(int position) {
        int alertId = alertIds.get(position);
        new AlertDialog.Builder(this)
                .setTitle("Resolve Alert")
                .setMessage("Mark this alert as resolved?")
                .setPositiveButton("Resolve", (dialog, which) -> {
                    if (db.resolveAlert(alertId)) {
                        Toast.makeText(this, "Resolved", Toast.LENGTH_SHORT).show();
                        loadAlerts();
                    } else {
                        Toast.makeText(this, "Failed", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        db.close();
        super.onDestroy();
    }
}
