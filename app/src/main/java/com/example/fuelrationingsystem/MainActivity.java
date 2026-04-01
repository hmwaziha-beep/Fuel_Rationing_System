package com.example.fuelrationingsystem;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import android.text.Editable;
import android.text.TextWatcher;

public class MainActivity extends AppCompatActivity {

    private EditText etVehicleNumber, etRestrictionTime;
    private SwitchCompat swVerify;
    private DatabaseHelper db;
    private static final int SCAN_REQUEST_CODE = 123;
    private static final int CAMERA_PERMISSION_CODE = 101;

    private LinearLayout layoutResult;
    private TextView tvResultIcon, tvResultMessage;
    private TextView tvPumpName, tvPumpAddress;
    private ImageButton btnEditPump;

    // নতুন বাটন ডিক্লেয়ার
    private Button btnViewHistory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // UI Initialization
        tvPumpName = findViewById(R.id.tvPumpName);
        tvPumpAddress = findViewById(R.id.tvPumpAddress);
        btnEditPump = findViewById(R.id.btnEditPump);
        etVehicleNumber = findViewById(R.id.etVehicleNumber);
        etRestrictionTime = findViewById(R.id.etRestrictionTime);
        swVerify = findViewById(R.id.swVerify);
        layoutResult = findViewById(R.id.layoutResult);
        tvResultIcon = findViewById(R.id.tvResultIcon);
        tvResultMessage = findViewById(R.id.tvResultMessage);

        // হিস্ট্রি বাটন আইডি সেট (XML এ এই আইডিটা দিবি)
        btnViewHistory = findViewById(R.id.btnViewHistory);

        db = new DatabaseHelper(this);
        loadPumpDetails();

        btnEditPump.setOnClickListener(v -> showEditDialog());

        Button btnScan = findViewById(R.id.btnScan);
        Button btnCheck = findViewById(R.id.btnCheck);

        // হিস্ট্রি বাটন ক্লিক লজিক
        btnViewHistory.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, HistoryActivity.class);
            startActivity(intent);
        });

        // গাড়ির নম্বর টাইপ করলে অটো ভেরিফিকেশন চেক
        etVehicleNumber.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                checkVerificationStatus(s.toString().trim());
                layoutResult.setVisibility(View.GONE);
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        // স্ক্যান বাটন লজিক
        btnScan.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(MainActivity.this, Manifest.permission.CAMERA)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(MainActivity.this,
                        new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_CODE);
            } else {
                Intent intent = new Intent(MainActivity.this, ScannerActivity.class);
                startActivityForResult(intent, SCAN_REQUEST_CODE);
            }
        });

        // ফুয়েল চেক বাটন লজিক
        btnCheck.setOnClickListener(v -> {
            hideKeyboard();
            String number = etVehicleNumber.getText().toString().trim();
            String hourInput = etRestrictionTime.getText().toString().trim();
            boolean isVerifiedNow = swVerify.isChecked();

            if (number.isEmpty() || hourInput.isEmpty()) {
                Toast.makeText(this, "গাড়ির নম্বর এবং সময় দিন", Toast.LENGTH_SHORT).show();
                return;
            }

            // ডাটাবেজ চেক
            if (!db.isVehicleAlreadyVerified(number) && !isVerifiedNow) {
                showResult(false, "কাগজপত্র সঠিক নয়!");
                return;
            }

            try {
                int hours = Integer.parseInt(hourInput);
                boolean canGetFuel = db.checkFuelStatus(number, hours);

                if (canGetFuel) {
                    showResult(true, "অনুমতি আছে\nতেল পাবে");
                    db.addFuelEntry(number, isVerifiedNow ? 1 : 0);
                    checkVerificationStatus(number);
                } else {
                    showResult(false, "দুঃখিত!\nসময় হয়নি");
                }
            } catch (Exception e) {
                Toast.makeText(this, "সঠিক তথ্য দিন", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void hideKeyboard() {
        View view = this.getCurrentFocus();
        if (view != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    private void loadPumpDetails() {
        SharedPreferences sharedPreferences = getSharedPreferences("PumpSettings", MODE_PRIVATE);
        tvPumpName.setText(sharedPreferences.getString("pump_name", "পাম্পের নাম সেট করুন"));
        tvPumpAddress.setText(sharedPreferences.getString("pump_address", "ঠিকানা সেট করুন"));
    }

    private void showEditDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("পাম্পের তথ্য পরিবর্তন");
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 20, 50, 20);

        final EditText inputName = new EditText(this);
        inputName.setHint("পাম্পের নাম");
        inputName.setText(tvPumpName.getText().toString());
        layout.addView(inputName);

        final EditText inputAddress = new EditText(this);
        inputAddress.setHint("ঠিকানা");
        inputAddress.setText(tvPumpAddress.getText().toString());
        layout.addView(inputAddress);

        builder.setView(layout);
        builder.setPositiveButton("সেভ", (dialog, which) -> {
            String name = inputName.getText().toString().trim();
            String address = inputAddress.getText().toString().trim();
            if (!name.isEmpty()) {
                SharedPreferences.Editor editor = getSharedPreferences("PumpSettings", MODE_PRIVATE).edit();
                editor.putString("pump_name", name);
                editor.putString("pump_address", address);
                editor.apply();
                loadPumpDetails();
            }
        });
        builder.setNegativeButton("বাতিল", null);
        builder.show();
    }

    private void showResult(boolean success, String message) {
        layoutResult.setVisibility(View.VISIBLE);
        tvResultIcon.setText(success ? "✓" : "✕");
        tvResultIcon.setTextColor(success ? Color.parseColor("#2E7D32") : Color.RED);
        tvResultMessage.setText(message);
        tvResultMessage.setTextColor(success ? Color.parseColor("#2E7D32") : Color.RED);
    }

    private void checkVerificationStatus(String number) {
        if (db.isVehicleAlreadyVerified(number)) {
            swVerify.setChecked(true);
            swVerify.setEnabled(false);
        } else {
            swVerify.setChecked(false);
            swVerify.setEnabled(true);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == SCAN_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            String scannedText = data.getStringExtra("scanned_text");

            if (scannedText != null) {
                etVehicleNumber.setText(scannedText);
                checkVerificationStatus(scannedText);
            }
            layoutResult.setVisibility(View.GONE);
        }
    }
}