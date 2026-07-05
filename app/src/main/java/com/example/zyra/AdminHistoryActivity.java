package com.example.zyra;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class AdminHistoryActivity extends AppCompatActivity {

    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_history);

        db = new DatabaseHelper(this);

        ListView listHistory = findViewById(R.id.listHistory);
        if (listHistory == null) {
            Toast.makeText(this, "Layout error: listHistory not found", Toast.LENGTH_LONG).show();
            return;
        }

        ArrayList<String> data = new ArrayList<>();
        Cursor c = db.getHistory();
        int rowNum = 1;
        while (c.moveToNext()) {
            int col = c.getColumnIndexOrThrow("hist_action");
            data.add(rowNum + ".  " + c.getString(col));
            rowNum++;
        }
        c.close();

        if (data.isEmpty()) {
            Toast.makeText(this, "No history yet", Toast.LENGTH_SHORT).show();
        }

        listHistory.setAdapter(new ArrayAdapter<>(this,
                R.layout.item_history,
                R.id.txtHistory,
                data));
    }

    @Override
    protected void onDestroy() {
        if (db != null) db.close();
        super.onDestroy();
    }
}