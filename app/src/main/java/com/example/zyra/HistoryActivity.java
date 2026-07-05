package com.example.zyra;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class HistoryActivity extends AppCompatActivity {

    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        db = new DatabaseHelper(this);

        ListView list = findViewById(R.id.listHistory);
        if (list == null) {
            Toast.makeText(this, "Layout error: listHistory not found", Toast.LENGTH_LONG).show();
            return;
        }

        ArrayList<String> data = new ArrayList<>();
        Cursor c = db.getHistory();
        while (c.moveToNext()) {
            int col = c.getColumnIndexOrThrow("hist_action");
            data.add(c.getString(col));
        }
        c.close();

        if (data.isEmpty()) {
            Toast.makeText(this, "No history yet", Toast.LENGTH_SHORT).show();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this,
                android.R.layout.simple_list_item_1, data) {

            @Override
            public android.view.View getView(int position,
                                             android.view.View convertView,
                                             android.view.ViewGroup parent) {

                android.view.View view = super.getView(position, convertView, parent);

                android.widget.TextView text =
                        view.findViewById(android.R.id.text1);

                text.setTextColor(android.graphics.Color.WHITE);
                text.setTextSize(16f);
                text.setPadding(20, 18, 20, 18);

                view.setBackgroundColor(android.graphics.Color.TRANSPARENT);

                return view;
            }
        };

        list.setAdapter(adapter);
    }

    @Override
    protected void onDestroy() {
        if (db != null) db.close();
        super.onDestroy();
    }
}