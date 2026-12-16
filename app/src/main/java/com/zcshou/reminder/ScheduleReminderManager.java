package com.zcshou.reminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import java.util.Calendar;

/**
 * 通用日程提醒（按周重复）。
 * 配置保存在 schedule_prefs；每次触发后由 WorkplaceReminderReceiver 调用 scheduleAll 重新安排
 * 所有选中星期的下一次闹钟，开机后由 BootReceiver 恢复。
 */
public final class ScheduleReminderManager {

    public static final String PREFS_NAME = "schedule_prefs";
    public static final String KEY_HOUR = "reminder_hour";
    public static final String KEY_MIN = "reminder_min";
    public static final String KEY_TITLE = "reminder_title";
    public static final String KEY_DAYS_BIT = "reminder_days_bit"; // bit0=周日, bit1=周一... bit6=周六
    public static final String TYPE_SCHEDULE = "schedule";
    public static final int BASE_REQUEST_CODE = 30000; // 30000~30006
    private static final int NOTIF_ID_BASE = 3000;

    private ScheduleReminderManager() {
    }

    public static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** 根据已保存配置重新安排所有选中星期的下一次闹钟；未配置或已取消则只执行取消。 */
    public static void scheduleAll(Context context) {
        Context app = context.getApplicationContext();
        cancelAll(app);
        SharedPreferences prefs = prefs(app);
        int hour = prefs.getInt(KEY_HOUR, -1);
        int min = prefs.getInt(KEY_MIN, -1);
        long daysBit = prefs.getLong(KEY_DAYS_BIT, 0);
        if (hour < 0 || min < 0 || daysBit == 0) {
            return;
        }
        String title = prefs.getString(KEY_TITLE, "");
        if (title == null || title.isEmpty()) {
            title = "打卡";
        }
        AlarmManager am = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        for (int dayIdx = 0; dayIdx < 7; dayIdx++) {
            if ((daysBit & (1L << dayIdx)) == 0) {
                continue;
            }
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, hour);
            cal.set(Calendar.MINUTE, min);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);

            int currentDay = cal.get(Calendar.DAY_OF_WEEK) - 1;
            int diff = dayIdx - currentDay;
            if (diff < 0) {
                diff += 7;
            }
            if (diff == 0 && cal.getTimeInMillis() <= System.currentTimeMillis()) {
                diff = 7;
            }
            if (diff > 0) {
                cal.add(Calendar.DAY_OF_YEAR, diff);
            }

            Intent intent = new Intent(app, WorkplaceReminderReceiver.class);
            intent.putExtra(WorkplaceReminderManager.EXTRA_TITLE, "⏰ " + title);
            intent.putExtra(WorkplaceReminderManager.EXTRA_MESSAGE, "到提醒时间了: " + title);
            intent.putExtra(WorkplaceReminderManager.EXTRA_TYPE, TYPE_SCHEDULE);
            intent.putExtra(WorkplaceReminderManager.EXTRA_NOTIF_ID, NOTIF_ID_BASE + dayIdx);

            PendingIntent pi = PendingIntent.getBroadcast(app,
                    BASE_REQUEST_CODE + dayIdx, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            AlarmScheduler.setAlarm(am, cal.getTimeInMillis(), pi);
        }
    }

    public static void cancelAll(Context context) {
        Context app = context.getApplicationContext();
        AlarmManager am = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        for (int dayIdx = 0; dayIdx < 7; dayIdx++) {
            Intent intent = new Intent(app, WorkplaceReminderReceiver.class);
            PendingIntent pi = PendingIntent.getBroadcast(app,
                    BASE_REQUEST_CODE + dayIdx, intent,
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
            if (pi != null) {
                am.cancel(pi);
                pi.cancel();
            }
        }
    }
}
