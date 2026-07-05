package com.example.zyra;

import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class AdminDashboardActivity extends AppCompatActivity {

    private DatabaseHelper     db;
    private ListView           listUsers;
    private TextView           txtUsers;
    private TextView           txtAlerts;
    private ArrayList<Integer> userIds = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        db        = new DatabaseHelper(this);
        txtUsers  = findViewById(R.id.txtUsers);
        txtAlerts = findViewById(R.id.txtAlerts);
        listUsers = findViewById(R.id.listUsers);

        refreshCounts();
        loadUsers();

        listUsers.setOnItemLongClickListener((parent, view, position, id) -> {
            confirmDelete(position);
            return true;
        });

        Button usersBtn   = findViewById(R.id.navUsers);
        Button alertsBtn  = findViewById(R.id.navAlerts);
        Button historyBtn = findViewById(R.id.navHistory);
        Button logoutBtn  = findViewById(R.id.navLogout);

        usersBtn.setOnClickListener(v ->
                startActivity(new Intent(this, AdminUsersActivity.class)));

        alertsBtn.setOnClickListener(v ->
                startActivity(new Intent(this, AdminAlertsActivity.class)));

        historyBtn.setOnClickListener(v ->
                startActivity(new Intent(this, AdminHistoryActivity.class)));

        logoutBtn.setOnClickListener(v -> {
            getSharedPreferences("zyra_admin_session", MODE_PRIVATE)
                    .edit().clear().apply();
            Intent i = new Intent(this, RoleSelectActivity.class);
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
        });
    }

    private void refreshCounts() {
        txtUsers.setText(getString(R.string.dashboard_users_count,   db.getTotalUsers()));
        txtAlerts.setText(getString(R.string.dashboard_alerts_count, db.getUnresolvedAlertCount()));
    }

    private void loadUsers() {
        userIds.clear();
        ArrayList<String> data = new ArrayList<>();

        Cursor c = db.getAllUsers();
        int rowNum = 1;
        while (c.moveToNext()) {
            // getColumnIndexOrThrow returns int — passed directly to getInt/getString
            int    idCol    = c.getColumnIndexOrThrow("id");
            int    phoneCol = c.getColumnIndexOrThrow("phone");
            int    uid      = c.getInt(idCol);
            String phone    = c.getString(phoneCol);
            userIds.add(uid);
            data.add(rowNum + ".  " + phone);
            rowNum++;
        }
        c.close();

        if (data.isEmpty()) {
            Toast.makeText(this, "No registered users yet", Toast.LENGTH_SHORT).show();
        }

        listUsers.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, data));
    }

    private void confirmDelete(int position) {
        int uid = userIds.get(position);
        new AlertDialog.Builder(this)
                .setTitle("Delete User")
                .setMessage("Are you sure you want to delete this user?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    if (db.deleteUser(uid)) {
                        Toast.makeText(this, "User deleted", Toast.LENGTH_SHORT).show();
                        loadUsers();
                        refreshCounts();
                    } else {
                        Toast.makeText(this, "Failed to delete", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        if (db != null) db.close();
        super.onDestroy();
    }
}
