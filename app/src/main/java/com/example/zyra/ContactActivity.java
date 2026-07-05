package com.example.zyra;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class ContactActivity extends AppCompatActivity {

    EditText etName, etNumber;
    Button btnAdd;
    ListView listContacts;

    DatabaseHelper dbHelper;
    ArrayList<String> contactList;
    ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contacts);

        dbHelper = new DatabaseHelper(this);
        dbHelper.ensureEmergencyContacts();

        // Fixed IDs to match activity_contacts.xml
        etName = findViewById(R.id.etName);
        etNumber = findViewById(R.id.etNumber);
        btnAdd = findViewById(R.id.btnAdd);
        listContacts = findViewById(R.id.listContacts);

        listContacts.setOnItemLongClickListener((parent, view, position, id) -> {
            String selected = contactList.get(position);
            // Extract phone number (after " - ")
            String[] parts = selected.split(" - ");
            if (parts.length > 1) {
                String phoneNum = parts[1];
                SQLiteDatabase db = dbHelper.getWritableDatabase();
                db.delete("contacts", "phone=?", new String[]{phoneNum});
                Toast.makeText(this, "Contact Deleted", Toast.LENGTH_SHORT).show();
                loadContacts(); // refresh list
            }
            return true;
        });

        contactList = new ArrayList<>();
        adapter = new ArrayAdapter<String>(
                ContactActivity.this,
                android.R.layout.simple_list_item_1,
                contactList) {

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
        listContacts.setAdapter(adapter);

        loadContacts();

        btnAdd.setOnClickListener(v -> {
            String n = etName.getText().toString().trim();
            String p = etNumber.getText().toString().trim();

            if (n.isEmpty() || p.isEmpty()) {
                Toast.makeText(this, "Enter all fields", Toast.LENGTH_SHORT).show();
            } else if (p.length() < 3) {
                Toast.makeText(this, "Enter a valid phone number", Toast.LENGTH_SHORT).show();
            } else {
                if (dbHelper.insertContact(n, p)) {
                    Toast.makeText(this, "Contact Saved", Toast.LENGTH_SHORT).show();
                    etName.setText("");
                    etNumber.setText("");
                    loadContacts(); // refresh list
                } else {
                    Toast.makeText(this, "Failed to save contact", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void loadContacts() {
        contactList.clear();
        
        Cursor cursor = dbHelper.getContacts();

        if (cursor != null && cursor.moveToFirst()) {
            do {
                // Using column name constants from DatabaseHelper
                String n = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_NAME));
                String p = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_PHONE));
                contactList.add(n + " - " + p);
            } while (cursor.moveToNext());
        }

        if (cursor != null) {
            cursor.close();
        }
        adapter.notifyDataSetChanged();
    }
}
