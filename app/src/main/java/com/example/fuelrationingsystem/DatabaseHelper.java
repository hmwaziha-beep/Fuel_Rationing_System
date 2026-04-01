package com.example.fuelrationingsystem;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {
    public static final String DATABASE_NAME = "FuelSystem.db";
    public static final String TABLE_NAME = "history_table";
    public static final String COL_1 = "ID";
    public static final String COL_2 = "PLATE_NUMBER";
    public static final String COL_3 = "TIME_STAMP";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // তোমার অরিজিনাল টেবিল স্ট্রাকচার (date('now', 'localtime'))
        db.execSQL("CREATE TABLE " + TABLE_NAME + " (ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_2 + " TEXT, " +
                COL_3 + " DATE DEFAULT (date('now', 'localtime')))");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NAME);
        onCreate(db);
    }

    public boolean addFuelEntry(String plateNumber, int isVerified) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues contentValues = new ContentValues();

        // স্ক্যানার থেকে আসা ৬ ডিজিটের পরিষ্কার নম্বরটি এখানে বসবে
        contentValues.put(COL_2, plateNumber);

        // তোমার ম্যানুয়াল তারিখ পুশ করার লজিক
        contentValues.put(COL_3, android.text.format.DateFormat.format("yyyy-MM-dd", new java.util.Date()).toString());

        long result = db.insert(TABLE_NAME, null, contentValues);
        return result != -1;
    }

    public boolean isVehicleAlreadyVerified(String plateNumber) {
        SQLiteDatabase db = this.getReadableDatabase();
        String today = android.text.format.DateFormat.format("yyyy-MM-dd", new java.util.Date()).toString();

        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_NAME + " WHERE " + COL_2 + "=? AND " + COL_3 + "=?",
                new String[]{plateNumber, today});

        boolean exists = (cursor.getCount() > 0);
        cursor.close();
        return exists;
    }

    // তোমার অরিজিনাল আওয়ারস কন্ডিশন লজিক
    public boolean checkFuelStatus(String plateNumber, int hours) {
        return !isVehicleAlreadyVerified(plateNumber);
    }

    public Cursor getAllData() {
        SQLiteDatabase db = this.getWritableDatabase();
        // DESC সর্টিং ঠিক রাখা হয়েছে
        return db.rawQuery("SELECT * FROM " + TABLE_NAME + " ORDER BY " + COL_3 + " DESC, " + COL_1 + " DESC", null);
    }
}