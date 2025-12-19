package com.secure.attendance;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.List;

public class AttendanceDatabase extends SQLiteOpenHelper {
    private static final String DB_NAME = "attendance.db";
    private static final int DB_VERSION = 1;
    
    private static final String TABLE_ATTENDANCE = "attendance";
    private static final String COL_ID = "id";
    private static final String COL_USER_ID = "user_id";
    private static final String COL_TIMESTAMP = "timestamp";
    private static final String COL_CONFIDENCE = "confidence";
    private static final String COL_LATITUDE = "latitude";
    private static final String COL_LONGITUDE = "longitude";
    
    public AttendanceDatabase(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }
    
    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_ATTENDANCE + " (" +
            COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
            COL_USER_ID + " TEXT NOT NULL, " +
            COL_TIMESTAMP + " INTEGER NOT NULL, " +
            COL_CONFIDENCE + " REAL NOT NULL, " +
            COL_LATITUDE + " REAL NOT NULL, " +
            COL_LONGITUDE + " REAL NOT NULL)";
        
        db.execSQL(createTable);
    }
    
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ATTENDANCE);
        onCreate(db);
    }
    
    public void insertRecord(AttendanceRecord record) {
        SQLiteDatabase db = this.getWritableDatabase();
        
        ContentValues values = new ContentValues();
        values.put(COL_USER_ID, record.userId);
        values.put(COL_TIMESTAMP, record.timestamp);
        values.put(COL_CONFIDENCE, record.confidence);
        values.put(COL_LATITUDE, record.latitude);
        values.put(COL_LONGITUDE, record.longitude);
        
        db.insert(TABLE_ATTENDANCE, null, values);
        db.close();
    }
    
    public List<AttendanceRecord> getRecordsForUser(String userId) {
        List<AttendanceRecord> records = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        Cursor cursor = db.query(TABLE_ATTENDANCE, null, 
            COL_USER_ID + "=?", new String[]{userId}, 
            null, null, COL_TIMESTAMP + " DESC");
        
        if (cursor.moveToFirst()) {
            do {
                AttendanceRecord record = new AttendanceRecord();
                record.userId = cursor.getString(cursor.getColumnIndex(COL_USER_ID));
                record.timestamp = cursor.getLong(cursor.getColumnIndex(COL_TIMESTAMP));
                record.confidence = cursor.getFloat(cursor.getColumnIndex(COL_CONFIDENCE));
                record.latitude = cursor.getDouble(cursor.getColumnIndex(COL_LATITUDE));
                record.longitude = cursor.getDouble(cursor.getColumnIndex(COL_LONGITUDE));
                
                records.add(record);
            } while (cursor.moveToNext());
        }
        
        cursor.close();
        db.close();
        
        return records;
    }
}

class AttendanceRecord {
    String userId;
    long timestamp;
    float confidence;
    double latitude;
    double longitude;
}