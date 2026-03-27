package com.example.fuelrationingsystem;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "FuelDB";
    // ডাটাবেজ কলাম পরিবর্তন করায় ভার্সন ২ রাখা হলো
    private static final int DATABASE_VERSION = 2;

    private static final String TABLE_RECORDS = "fuel_records";
    private static final String COL_ID = "id";
    private static final String COL_NUMBER = "vehicle_number";
    private static final String COL_TIMESTAMP = "timestamp";

    // ভেরিফিকেশন স্ট্যাটাসের জন্য নতুন কলাম (০ = Not Verified, ১ = Verified)
    private static final String COL_IS_VERIFIED = "is_verified";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // নতুন টেবিল তৈরির সময় COL_IS_VERIFIED সহ তৈরি হবে
        String createTable = "CREATE TABLE " + TABLE_RECORDS + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_NUMBER + " TEXT, " +
                COL_IS_VERIFIED + " INTEGER DEFAULT 0, " +
                COL_TIMESTAMP + " DATETIME DEFAULT (datetime('now','localtime')))";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // অত্যন্ত সাবধানে আপডেট করার লজিক: যাতে আগের ডাটা ডিলিট না হয়
        if (oldVersion < 2) {
            try {
                // টেবিল না মুছেই নতুন কলাম যোগ করা হচ্ছে (ALTER TABLE)
                db.execSQL("ALTER TABLE " + TABLE_RECORDS + " ADD COLUMN " + COL_IS_VERIFIED + " INTEGER DEFAULT 0");
                Log.d("DB_UPDATE", "Database upgraded to version 2 with new column.");
            } catch (Exception e) {
                Log.e("DB_UPDATE", "Alter table failed, recreating table: " + e.getMessage());
                // যদি কোনো কারণে ALTER ফেল করে, তবেই কেবল রি-ক্রিয়েট হবে (বিকল্প ব্যবস্থা)
                db.execSQL("DROP TABLE IF EXISTS " + TABLE_RECORDS);
                onCreate(db);
            }
        }
    }

    // তেল দেওয়ার সময় রেকর্ড সেভ করা
    public void addFuelEntry(String vehicleNumber, int isVerified) {
        SQLiteDatabase db = null;
        try {
            db = this.getWritableDatabase();
            ContentValues values = new ContentValues();
            values.put(COL_NUMBER, vehicleNumber);
            values.put(COL_IS_VERIFIED, isVerified);
            db.insert(TABLE_RECORDS, null, values);
        } catch (Exception e) {
            Log.e("DB_ERROR", "Error adding entry: " + e.getMessage());
        } finally {
            if (db != null && db.isOpen()) {
                db.close(); // মেমোরি লিক বন্ধ করতে ডাটাবেস ক্লোজ করা হয়েছে
            }
        }
    }

    // চেক করা যে গাড়িটি আগে কখনো Verified হয়েছে কি না
    public boolean isVehicleAlreadyVerified(String vehicleNumber) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT * FROM " + TABLE_RECORDS + " WHERE " + COL_NUMBER + " = ? AND " + COL_IS_VERIFIED + " = 1";
        Cursor cursor = db.rawQuery(query, new String[]{vehicleNumber});
        boolean verified = (cursor != null && cursor.getCount() > 0);
        if (cursor != null) cursor.close();
        db.close();
        return verified;
    }

    // সময় এবং রুলস চেক করার মেইন লজিক (২৪/৪৮/৭২ ঘণ্টা)
    public boolean checkFuelStatus(String vehicleNumber, int hours) {
        SQLiteDatabase db = this.getReadableDatabase();
        // 'localtime' ব্যবহার করা হয়েছে যাতে ডিভাইসের লোকাল সময়ের সাথে মিলে যায়
        String query = "SELECT * FROM " + TABLE_RECORDS + " WHERE " + COL_NUMBER + " = ? " +
                "AND " + COL_TIMESTAMP + " > datetime('now', 'localtime', '-" + hours + " hours')";

        Cursor cursor = db.rawQuery(query, new String[]{vehicleNumber});
        boolean canTakeFuel = (cursor != null && cursor.getCount() == 0);
        if (cursor != null) cursor.close();
        db.close();
        return canTakeFuel;
    }
}