package com.zcshou.repository;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.elvishew.xlog.XLog;
import com.zcshou.utils.Obs;
import com.zcshou.database.DataBaseHistoryLocation;
import com.zcshou.model.Coordinate;
import com.zcshou.model.LocationRecord;

import java.util.ArrayList;
import java.util.List;

/**
 * 历史定位记录数据访问层。
 * 统一管理 SQLiteDatabase / Cursor 生命周期，对调用方屏蔽数据库细节。
 */
public class LocationRepository {

    private final DataBaseHistoryLocation mDbHelper;

    public LocationRepository(Context context) {
        mDbHelper = new DataBaseHistoryLocation(context.getApplicationContext());
    }

    // ======================== 查询 ========================

    /**
     * 查询全部记录，按时间降序排列。
     */
    public List<LocationRecord> queryAll() {
        List<LocationRecord> records = new ArrayList<>();
        SQLiteDatabase db = null;
        Cursor cursor = null;
        try {
            db = mDbHelper.getReadableDatabase();
            cursor = db.query(
                    DataBaseHistoryLocation.TABLE_NAME,
                    null,
                    DataBaseHistoryLocation.DB_COLUMN_ID + " > ?",
                    new String[]{"0"},
                    null, null,
                    DataBaseHistoryLocation.DB_COLUMN_TIMESTAMP + " DESC",
                    null);

            while (cursor.moveToNext()) {
                records.add(cursorToRecord(cursor));
            }
        } catch (Exception e) {
            XLog.e(Obs.tag(), e);
        } finally {
            if (cursor != null) cursor.close();
            if (db != null) db.close();
        }
        return records;
    }

    // ======================== 写入 ========================

    /**
     * 保存记录：若相同 WGS84 坐标已存在则先删后插（去重刷新时间戳）。
     */
    public void save(LocationRecord record) {
        SQLiteDatabase db = null;
        try {
            db = mDbHelper.getWritableDatabase();
            ContentValues cv = recordToValues(record);
            DataBaseHistoryLocation.saveHistoryLocation(db, cv);
        } catch (Exception e) {
            XLog.e(Obs.tag(), e);
        } finally {
            if (db != null) db.close();
        }
    }

    // ======================== 更新 ========================

    /**
     * 更新记录名称。
     */
    public void updateName(int id, String newName) {
        SQLiteDatabase db = null;
        try {
            db = mDbHelper.getWritableDatabase();
            DataBaseHistoryLocation.updateHistoryLocation(db, String.valueOf(id), newName);
        } catch (Exception e) {
            XLog.e(Obs.tag(), e);
        } finally {
            if (db != null) db.close();
        }
    }

    // ======================== 删除 ========================

    /**
     * 删除单条记录。
     */
    public boolean delete(int id) {
        SQLiteDatabase db = null;
        try {
            db = mDbHelper.getWritableDatabase();
            db.delete(DataBaseHistoryLocation.TABLE_NAME,
                    DataBaseHistoryLocation.DB_COLUMN_ID + " = ?",
                    new String[]{String.valueOf(id)});
            return true;
        } catch (Exception e) {
            XLog.e(Obs.tag(), e);
            return false;
        } finally {
            if (db != null) db.close();
        }
    }

    /**
     * 清空全部记录。
     */
    public boolean deleteAll() {
        SQLiteDatabase db = null;
        try {
            db = mDbHelper.getWritableDatabase();
            db.delete(DataBaseHistoryLocation.TABLE_NAME, null, null);
            return true;
        } catch (Exception e) {
            XLog.e(Obs.tag(), e);
            return false;
        } finally {
            if (db != null) db.close();
        }
    }

    /**
     * 清理超过指定天数的过期记录。
     */
    public void purgeExpired(double retainDays) {
        SQLiteDatabase db = null;
        try {
            db = mDbHelper.getWritableDatabase();
            long cutoff = System.currentTimeMillis() / 1000 - (long)(retainDays * 24 * 3600);
            db.delete(DataBaseHistoryLocation.TABLE_NAME,
                    DataBaseHistoryLocation.DB_COLUMN_TIMESTAMP + " < ?",
                    new String[]{String.valueOf(cutoff)});
        } catch (Exception e) {
            XLog.e(Obs.tag(), e);
        } finally {
            if (db != null) db.close();
        }
    }

    // ======================== 私有转换方法 ========================

    private LocationRecord cursorToRecord(Cursor cursor) {
        int    id        = cursor.getInt(0);
        String name      = cursor.getString(1);
        double wgsLng    = Double.parseDouble(cursor.getString(2));
        double wgsLat    = Double.parseDouble(cursor.getString(3));
        long   timestamp = cursor.getLong(4);
        double bd09Lng   = Double.parseDouble(cursor.getString(5));
        double bd09Lat   = Double.parseDouble(cursor.getString(6));

        Coordinate wgs84 = new Coordinate(wgsLng, wgsLat, Coordinate.Type.WGS84);
        Coordinate bd09  = new Coordinate(bd09Lng, bd09Lat, Coordinate.Type.BD09);
        return new LocationRecord(id, name, wgs84, bd09, timestamp);
    }

    private ContentValues recordToValues(LocationRecord record) {
        ContentValues cv = new ContentValues();
        if (record.getName() != null) {
            cv.put(DataBaseHistoryLocation.DB_COLUMN_LOCATION, record.getName());
        }
        cv.put(DataBaseHistoryLocation.DB_COLUMN_LONGITUDE_WGS84, String.valueOf(record.getWgs84().getLongitude()));
        cv.put(DataBaseHistoryLocation.DB_COLUMN_LATITUDE_WGS84,  String.valueOf(record.getWgs84().getLatitude()));
        cv.put(DataBaseHistoryLocation.DB_COLUMN_LONGITUDE_CUSTOM, String.valueOf(record.getBd09().getLongitude()));
        cv.put(DataBaseHistoryLocation.DB_COLUMN_LATITUDE_CUSTOM,  String.valueOf(record.getBd09().getLatitude()));
        cv.put(DataBaseHistoryLocation.DB_COLUMN_TIMESTAMP, record.getTimestamp() > 0
                ? record.getTimestamp()
                : System.currentTimeMillis() / 1000);
        return cv;
    }
}
