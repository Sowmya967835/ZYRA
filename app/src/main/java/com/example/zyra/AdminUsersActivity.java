package com.example.zyra;

import android.app.AlertDialog;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class AdminUsersActivity extends AppCompatActivity {

    DatabaseHelper     db;
    ListView           listUsers;
    ArrayList<Integer> userIds = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_users);

        db        = new DatabaseHelper(this);
        listUsers = findViewById(R.id.listUsers);

        loadUsers();

        listUsers.setOnItemLongClickListener((parent, view, position, id) -> {
            confirmDelete(position);
            return true;
        });
    }

    void loadUsers() {
        userIds.clear();
        ArrayList<String> data = new ArrayList<>();

        Cursor c = db.getAllUsers();
        int rowNum = 1;
        while (c.moveToNext()) {
            int    userId = c.getInt(c.getColumnIndexOrThrow("id"));
            String phone  = c.getString(c.getColumnIndexOrThrow("phone"));
            userIds.add(userId);
            data.add(rowNum + ".   User : " + phone);
            rowNum++;
        }
        c.close();

        if (data.isEmpty()) {
            Toast.makeText(this, "No users found", Toast.LENGTH_SHORT).show();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this,
                android.R.layout.simple_list_item_1, data) {

            @Override
            public android.view.View getView(int position,
                                             android.view.View convertView,
                                             android.view.ViewGroup parent) {

                android.view.View view =
                        super.getView(position, convertView, parent);

                android.widget.TextView text =
                        view.findViewById(android.R.id.text1);

                text.setTextColor(android.graphics.Color.WHITE);
                text.setTextSize(16f);
                text.setPadding(20, 18, 20, 18);

                view.setBackgroundColor(
                        android.graphics.Color.TRANSPARENT);

                return view;
            }
        };

        listUsers.setAdapter(adapter);
    }

    void confirmDelete(int position) {
        int userId = userIds.get(position);
        new AlertDialog.Builder(this)
                .setTitle("Delete User")
                .setMessage("Are you sure you want to delete this user?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    if (db.deleteUser(userId)) {
                        Toast.makeText(this, "User deleted", Toast.LENGTH_SHORT).show();
                        loadUsers();
                    } else {
                        Toast.makeText(this, "Failed to delete", Toast.LENGTH_SHORT).show();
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