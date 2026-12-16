package com.zcshou.reminder;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationCompat;

import com.elvishew.xlog.XLog;
import com.zcshou.gogogo.MainActivity;
import com.zcshou.gogogo.R;

/**
 * 接收定时签到提醒/通用日程提醒，并发出系统通知。
 *
 * 通知点击后跳转到 MainActivity，方便用户查看位置信息。
 * 不包含任何自动签到逻辑。
 */
public class WorkplaceReminderReceiver extends BroadcastReceiver {

    private static final int DEFAULT_NOTIF_ID = 2000;

    @Override
    public void onReceive(Context context, Intent intent) {
        String title   = intent.getStringExtra(WorkplaceReminderManager.EXTRA_TITLE);
        String message = intent.getStringExtra(WorkplaceReminderManager.EXTRA_MESSAGE);
        String type    = intent.getStringExtra(WorkplaceReminderManager.EXTRA_TYPE);

        if (title == null || message == null) {
            XLog.w("WorkplaceReminderReceiver: missing extras");
            return;
        }

        // 通知点击后打开 MainActivity
        Intent mainIntent = new Intent(context, MainActivity.class);
        mainIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                context, 0, mainIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notification = new NotificationCompat.Builder(
                context, WorkplaceReminderManager.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_position)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build();

        NotificationManager nm = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            int notifId = intent.getIntExtra(
                    WorkplaceReminderManager.EXTRA_NOTIF_ID, DEFAULT_NOTIF_ID);
            nm.notify(notifId, notification);
            XLog.d("WorkplaceReminderReceiver: notification sent - " + title);
        }

        // 地点签到提醒：重排所有地点的下一次；通用日程提醒：重排所有选中星期的下一次
        if (ScheduleReminderManager.TYPE_SCHEDULE.equals(type)) {
            ScheduleReminderManager.scheduleAll(context);
        } else {
            new WorkplaceReminderManager(context).scheduleAll();
        }
    }
}
