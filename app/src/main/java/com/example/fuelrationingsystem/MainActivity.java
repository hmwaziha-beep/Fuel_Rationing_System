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

    // পাম্পের নাম ও ঠিকানার নতুন ভিউ
    private TextView tvPumpName, tvPumpAddress;
    private ImageButton btnEditPump;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // ১. পাম্পের নাম ও ঠিকানার আইডিগুলো খুঁজে বের করা
        tvPumpName = findViewById(R.id.tvPumpName);
        tvPumpAddress = findViewById(R.id.tvPumpAddress);
        btnEditPump = findViewById(R.id.btnEditPump);

        // ২. সেভ করা পাম্পের নাম লোড করা
        loadPumpDetails();

        // ৩. এডিট বাটনে ক্লিক করলে ডায়ালগ বক্স দেখানো
        btnEditPump.setOnClickListener(v -> showEditDialog());

        // তোমার আগের আইডিগুলো
        etVehicleNumber = findViewById(R.id.etVehicleNumber);
        etRestrictionTime = findViewById(R.id.etRestrictionTime);
        swVerify = findViewById(R.id.swVerify);

        layoutResult = findViewById(R.id.layoutResult);
        tvResultIcon = findViewById(R.id.tvResultIcon);
        tvResultMessage = findViewById(R.id.tvResultMessage);

        db = new DatabaseHelper(this);

        Button btnScan = findViewById(R.id.btnScan);
        Button btnCheck = findViewById(R.id.btnCheck);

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

        btnCheck.setOnClickListener(v -> {
            View view = this.getCurrentFocus();
            if (view != null) {
                InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
            }

            String number = etVehicleNumber.getText().toString().trim();
            String hourInput = etRestrictionTime.getText().toString().trim();
            boolean isVerifiedNow = swVerify.isChecked();

            if (number.isEmpty() || hourInput.isEmpty()) {
                Toast.makeText(this, "গাড়ির নম্বর এবং সময় দিন", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!db.isVehicleAlreadyVerified(number) && !isVerifiedNow) {
                showResult(false, "কাগজপত্র সঠিক নয়!");
                return;
            }

            try {
                int hours = Integer.parseInt(hourInput);
                boolean canGetFuel = db.checkFuelStatus(number, hours);

                if (canGetFuel) {
                    showResult(true, "অনুমতি আছে\nতেল পাবে");
                    int verificationValue = isVerifiedNow ? 1 : 0;
                    db.addFuelEntry(number, verificationValue);
                    checkVerificationStatus(number);
                } else {
                    showResult(false, "দুঃখিত!\nসময় হয়নি");
                }
            } catch (NumberFormatException e) {
                Toast.makeText(this, "সঠিক ঘণ্টা লিখুন", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // পাম্পের নাম ও ঠিকানা সেভ করার মেথড
    private void savePumpDetails(String name, String address) {
        SharedPreferences sharedPreferences = getSharedPreferences("PumpSettings", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString("pump_name", name);
        editor.putString("pump_address", address);
        editor.apply();
        Toast.makeText(this, "তথ্য সেভ হয়েছে", Toast.LENGTH_SHORT).show();
    }

    // পাম্পের নাম ও ঠিকানা লোড করার মেথড
    private void loadPumpDetails() {
        SharedPreferences sharedPreferences = getSharedPreferences("PumpSettings", MODE_PRIVATE);
        String name = sharedPreferences.getString("pump_name", "পাম্পের নাম সেট করুন");
        String address = sharedPreferences.getString("pump_address", "ঠিকানা সেট করুন");
        tvPumpName.setText(name);
        tvPumpAddress.setText(address);
    }

    // এডিট ডায়ালগ বক্স দেখানোর মেথড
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
                savePumpDetails(name, address);
                loadPumpDetails();
            }
        });
        builder.setNegativeButton("বাতিল", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void showResult(boolean success, String message) {
        layoutResult.setVisibility(View.VISIBLE);
        if (success) {
            tvResultIcon.setText("✓");
            tvResultIcon.setTextColor(Color.parseColor("#2E7D32"));
            tvResultMessage.setText(message);
            tvResultMessage.setTextColor(Color.parseColor("#2E7D32"));
        } else {
            tvResultIcon.setText("✕");
            tvResultIcon.setTextColor(Color.RED);
            tvResultMessage.setText(message);
            tvResultMessage.setTextColor(Color.RED);
        }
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
            etVehicleNumber.setText(scannedText);
            checkVerificationStatus(scannedText);
            layoutResult.setVisibility(View.GONE);
        }
    }
}