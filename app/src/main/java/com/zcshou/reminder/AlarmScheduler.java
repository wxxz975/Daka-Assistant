package com.zcshou.reminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.os.Build;

import com.elvishew.xlog.XLog;
import com.zcshou.utils.Obs;

/**
 * 精确闹钟兼容调度：Android 12+ 未授予精确闹钟权限时退化为非精确闹钟，避免 SecurityException 崩溃。
 */
final class AlarmScheduler {

    private AlarmScheduler() {
    }

    static void setAlarm(AlarmManager am, long triggerAtMillis, PendingIntent pi) {
        if (am == null) {
            return;
        }
        try {
            boolean canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                    || am.canScheduleExactAlarms();
            if (canExact) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
                } else {
                    am.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
                }
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
            }
        } catch (SecurityException e) {
            try {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
            } catch (Exception ex) {
                XLog.e(Obs.tag(), ex);
            }
        }
    }
}
