package com.zcshou.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.elvishew.xlog.XLog;
import com.zcshou.utils.Obs;

/**
 * 地点数据库。
 * 每条记录对应一个地点配置，可保存多个地点。
 */
public class DataBaseWorkplace extends SQLiteOpenHelper {

    public static final String TABLE_NAME = "wp";
    public static final String COLUMN_ID           = "_id";
    public static final String COLUMN_NAME         = "name";
    public static final String COLUMN_BD09_LNG     = "bd09_lng";
    public static final String COLUMN_BD09_LAT     = "bd09_lat";
    public static final String COLUMN_CHECK_IN_TIME  = "check_in_time";   // "HH:mm" 格式
    public static final String COLUMN_CHECK_OUT_TIME = "check_out_time";  // "HH:mm" 格式
    public static final String COLUMN_ENABLED      = "enabled";           // 1=启用 0=禁用

    private static final int    DB_VERSION = 1;
    private static final String DB_NAME    = "Workplace.db";

    private static final String CREATE_TABLE =
            "CREATE TABLE IF NOT EXISTS " + TABLE_NAME + " (" +
            COLUMN_ID            + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
            COLUMN_NAME          + " TEXT NOT NULL, " +
            COLUMN_BD09_LNG      + " REAL NOT NULL DEFAULT 0, " +
            COLUMN_BD09_LAT      + " REAL NOT NULL DEFAULT 0, " +
            COLUMN_CHECK_IN_TIME + " TEXT NOT NULL DEFAULT '09:00', " +
            COLUMN_CHECK_OUT_TIME+ " TEXT NOT NULL DEFAULT '18:00', " +
            COLUMN_ENABLED       + " INTEGER NOT NULL DEFAULT 1" +
            ")";

    public DataBaseWorkplace(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // 保留用户数据；后续版本在此按 oldVersion 增量迁移。当前建表语句为 IF NOT EXISTS。
        onCreate(db);
    }

    // ======================== 增删改查 ========================

    public long insert(String name, double bd09Lng, double bd09Lat,
                       String checkInTime, String checkOutTime) {
        try {
            // 不关闭 SQLiteOpenHelper 缓存的数据库连接，避免使其它 Cursor/SQLiteDatabase 失效
            SQLiteDatabase db = getWritableDatabase();
            ContentValues cv = new ContentValues();
            cv.put(COLUMN_NAME,          name);
            cv.put(COLUMN_BD09_LNG,      bd09Lng);
            cv.put(COLUMN_BD09_LAT,      bd09Lat);
            cv.put(COLUMN_CHECK_IN_TIME,  checkInTime);
            cv.put(COLUMN_CHECK_OUT_TIME, checkOutTime);
            cv.put(COLUMN_ENABLED,       1);
            return db.insert(TABLE_NAME, null, cv);
        } catch (Exception e) {
            XLog.e("DataBaseWorkplace: insert error - " + e.getMessage());
            return -1;
        }
    }

    public boolean update(long id, String name, double bd09Lng, double bd09Lat,
                          String checkInTime, String checkOutTime, int enabled) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues cv = new ContentValues();
            cv.put(COLUMN_NAME,          name);
            cv.put(COLUMN_BD09_LNG,      bd09Lng);
            cv.put(COLUMN_BD09_LAT,      bd09Lat);
            cv.put(COLUMN_CHECK_IN_TIME,  checkInTime);
            cv.put(COLUMN_CHECK_OUT_TIME, checkOutTime);
            cv.put(COLUMN_ENABLED,       enabled);
            int rows = db.update(TABLE_NAME, cv, COLUMN_ID + " = ?",
                    new String[]{String.valueOf(id)});
            return rows > 0;
        } catch (Exception e) {
            XLog.e("DataBaseWorkplace: update error - " + e.getMessage());
            return false;
        }
    }

    public boolean delete(long id) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            int rows = db.delete(TABLE_NAME, COLUMN_ID + " = ?",
                    new String[]{String.valueOf(id)});
            return rows > 0;
        } catch (Exception e) {
            XLog.e("DataBaseWorkplace: delete error - " + e.getMessage());
            return false;
        }
    }

    /**
     * 查询所有启用的地点。
     * 调用方负责关闭返回的 Cursor。
     */
    public Cursor queryEnabled(SQLiteDatabase db) {
        return db.query(TABLE_NAME, null,
                COLUMN_ENABLED + " = ?", new String[]{"1"},
                null, null, COLUMN_NAME + " ASC");
    }

    /**
     * 查询全部地点（含禁用）。
     */
    public Cursor queryAll(SQLiteDatabase db) {
        return db.query(TABLE_NAME, null, null, null,
                null, null, COLUMN_NAME + " ASC");
    }
}
