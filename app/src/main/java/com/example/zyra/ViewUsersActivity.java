package com.example.zyra;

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

public class ViewUsersActivity extends AppCompatActivity {

    DatabaseHelper db;
    ListView       listViewUsers;
    TextView       tvUserCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_users);

        db            = new DatabaseHelper(this);
        listViewUsers = findViewById(R.id.listViewUsers);
        tvUserCount   = findViewById(R.id.tvUserCount);

        loadUsers();
    }

    void loadUsers() {
        ArrayList<String> data = new ArrayList<>();

        Cursor c = db.getAllUsers();
        int rowNum = 1;
        while (c.moveToNext()) {
            String phone = c.getString(c.getColumnIndexOrThrow("phone"));
            data.add(rowNum + ".   " + phone);
            rowNum++;
        }
        c.close();

        tvUserCount.setText("Total: " + data.size());

        if (data.isEmpty()) {
            Toast.makeText(this, "No users registered", Toast.LENGTH_SHORT).show();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this,
                android.R.layout.simple_list_item_1, data) {

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {

                View view = super.getView(position, convertView, parent);

                TextView text = view.findViewById(android.R.id.text1);

                text.setTextColor(Color.WHITE);
                text.setTextSize(16f);
                text.setPadding(20, 18, 20, 18);

                view.setBackgroundColor(Color.TRANSPARENT);
                text.setBackgroundColor(Color.TRANSPARENT);

                return view;
            }
        };

        listViewUsers.setAdapter(adapter);
    }

    @Override
    protected void onDestroy() {
        db.close();
        super.onDestroy();
    }
}