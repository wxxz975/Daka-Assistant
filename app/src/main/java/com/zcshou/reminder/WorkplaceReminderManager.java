package com.zcshou.reminder;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;

import com.elvishew.xlog.XLog;
import com.zcshou.utils.Obs;
import com.zcshou.database.DataBaseWorkplace;
import com.zcshou.utils.Obs;

import java.util.Calendar;

/**
 * 工作签到提醒管理器。
 *
 * 职责：
 * 1. 为每个启用的地点，在每天上班/下班时间触发系统通知，
 *    提醒用户完成签到。
 * 2. 不做任何自动签到或规避风控的操作。
 *
 * 使用方：Activity/Service 创建实例后调用 scheduleAll() 即可。
 */
public class WorkplaceReminderManager {

    public static final String CHANNEL_ID   = "WORK_REMINDER";
    public static final String CHANNEL_NAME = Obs.channelName();

    /** Intent extra keys */
    public static final String EXTRA_TITLE   = "reminder_title";
    public static final String EXTRA_MESSAGE = "reminder_message";
    public static final String EXTRA_TYPE    = "reminder_type";   // "in" | "out"

    private static final int BASE_REQUEST_CODE_IN  = 10000;
    private static final int BASE_REQUEST_CODE_OUT = 20000;

    private final Context mContext;
    private final DataBaseWorkplace mDbHelper;
    private final AlarmManager mAlarmManager;

    public WorkplaceReminderManager(Context context) {
        mContext      = context.getApplicationContext();
        mDbHelper     = new DataBaseWorkplace(mContext);
        mAlarmManager = (AlarmManager) mContext.getSystemService(Context.ALARM_SERVICE);
        ensureNotificationChannel();
    }

    // ======================== 公开接口 ========================

    /**
     * 为所有启用的地点重新安排每日提醒。
     * 应在：首次设置、设置更改、设备重启（BootReceiver）时调用。
     */
    public void scheduleAll() {
        cancelAll();
        SQLiteDatabase db = null;
        Cursor cursor = null;
        try {
            db     = mDbHelper.getReadableDatabase();
            cursor = mDbHelper.queryEnabled(db);
            while (cursor.moveToNext()) {
                long   id          = cursor.getLong(cursor.getColumnIndexOrThrow(DataBaseWorkplace.COLUMN_ID));
                String name        = cursor.getString(cursor.getColumnIndexOrThrow(DataBaseWorkplace.COLUMN_NAME));
                String checkInStr  = cursor.getString(cursor.getColumnIndexOrThrow(DataBaseWorkplace.COLUMN_CHECK_IN_TIME));
                String checkOutStr = cursor.getString(cursor.getColumnIndexOrThrow(DataBaseWorkplace.COLUMN_CHECK_OUT_TIME));

                scheduleDaily(id, name, checkInStr, "in");
                scheduleDaily(id, name, checkOutStr, "out");
            }
        } catch (Exception e) {
            XLog.e(Obs.tag(), e);
        } finally {
            if (cursor != null) cursor.close();
            if (db != null) db.close();
        }
    }

    /**
     * 取消所有已注册的提醒（通过重建相同 PendingIntent 来取消）。
     */
    public void cancelAll() {
        SQLiteDatabase db = null;
        Cursor cursor = null;
        try {
            db     = mDbHelper.getReadableDatabase();
            cursor = mDbHelper.queryEnabled(db);
            while (cursor.moveToNext()) {
                long id = cursor.getLong(cursor.getColumnIndexOrThrow(DataBaseWorkplace.COLUMN_ID));
                cancelForWorkplace(id);
            }
        } catch (Exception e) {
            XLog.e(Obs.tag(), e);
        } finally {
            if (cursor != null) cursor.close();
            if (db != null) db.close();
        }
    }

    // ======================== 私有方法 ========================

    private void scheduleDaily(long workplaceId, String workplaceName,
                               String timeStr, String type) {
        int[] hm = parseTime(timeStr);
        if (hm == null) {
            XLog.w(Obs.tag());
            return;
        }

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, hm[0]);
        cal.set(Calendar.MINUTE,      hm[1]);
        cal.set(Calendar.SECOND,      0);
        cal.set(Calendar.MILLISECOND, 0);

        // 若今天的时间已过，则从明天开始
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }

        String title   = "in".equals(type) ? Obs.notifWorkCheckIn() : Obs.notifWorkCheckOut();
        String message = "【" + workplaceName + "】 请记得" +
                ("in".equals(type) ? Obs.checkInPfx() : Obs.checkOutPfx()) + Obs.signIn();

        Intent intent = new Intent(mContext, WorkplaceReminderReceiver.class);
        intent.putExtra(EXTRA_TITLE,   title);
        intent.putExtra(EXTRA_MESSAGE, message);
        intent.putExtra(EXTRA_TYPE,    type);

        int requestCode = "in".equals(type)
                ? (int)(BASE_REQUEST_CODE_IN  + workplaceId)
                : (int)(BASE_REQUEST_CODE_OUT + workplaceId);

        PendingIntent pi = PendingIntent.getBroadcast(
                mContext, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                mAlarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
            } else {
                mAlarmManager.setExact(
                        AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
            }
            XLog.d(Obs.tag());
        } catch (Exception e) {
            XLog.e(Obs.tag(), e);
        }
    }

    private void cancelForWorkplace(long workplaceId) {
        for (String type : new String[]{"in", "out"}) {
            Intent intent = new Intent(mContext, WorkplaceReminderReceiver.class);
            int requestCode = "in".equals(type)
                    ? (int)(BASE_REQUEST_CODE_IN  + workplaceId)
                    : (int)(BASE_REQUEST_CODE_OUT + workplaceId);
            PendingIntent pi = PendingIntent.getBroadcast(
                    mContext, requestCode, intent,
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
            if (pi != null) {
                mAlarmManager.cancel(pi);
                pi.cancel();
            }
        }
    }

    private int[] parseTime(String timeStr) {
        if (timeStr == null) return null;
        String[] parts = timeStr.split(":");
        if (parts.length != 2) return null;
        try {
            return new int[]{Integer.parseInt(parts[0].trim()),
                             Integer.parseInt(parts[1].trim())};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void ensureNotificationChannel() {
        NotificationManager nm = (NotificationManager)
                mContext.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription(Obs.channelName());
            channel.enableVibration(true);
            nm.createNotificationChannel(channel);
        }
    }
}
