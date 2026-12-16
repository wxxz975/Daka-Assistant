package com.zcshou.reminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.elvishew.xlog.XLog;
import com.zcshou.utils.Obs;

/**
 * 监听设备重启，重新注册签到提醒闹钟。
 * AlarmManager 闹钟在系统重启后会失效，必须重新安排。
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction()) ||
            "android.intent.action.QUICKBOOT_POWERON".equals(intent.getAction())) {
            XLog.d(Obs.tag());
            new WorkplaceReminderManager(context).scheduleAll();
            ScheduleReminderManager.scheduleAll(context);
        }
    }
}
