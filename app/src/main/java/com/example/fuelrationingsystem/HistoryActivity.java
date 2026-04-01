package com.example.fuelrationingsystem;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import java.util.ArrayList;

public class HistoryActivity extends AppCompatActivity {
    DatabaseHelper myDb;
    ListView listView;
    ArrayList<String> displayList;
    ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        myDb = new DatabaseHelper(this);
        listView = findViewById(R.id.historyListView);
        FloatingActionButton btnPrint = findViewById(R.id.btnPrint);

        displayList = new ArrayList<>();
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, displayList);
        listView.setAdapter(adapter);

        loadReportData();

        btnPrint.setOnClickListener(v -> {
            Cursor res = myDb.getAllData();
            if (res != null && res.getCount() > 0) {
                new PrintHelper(this).printReport(res);
            } else {
                Toast.makeText(this, "কোন ডাটা নেই", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadReportData() {
        Cursor res = myDb.getAllData();
        displayList.clear();
        String lastDate = "";
        int serial = 1;

        if (res != null && res.moveToFirst()) {
            do {
                String plate = res.getString(1);
                String date = res.getString(2);

                if (!date.equals(lastDate)) {
                    displayList.add("--- তারিখ: " + date + " ---");
                    lastDate = date;
                    serial = 1; // নতুন তারিখের জন্য সিরিয়াল ১ থেকে শুরু
                }
                displayList.add(serial + ". গাড়ি নং: " + plate);
                serial++;
            } while (res.moveToNext());
            res.close();
        }
        adapter.notifyDataSetChanged();
    }
}