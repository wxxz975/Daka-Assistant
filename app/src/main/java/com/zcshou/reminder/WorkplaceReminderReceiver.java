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
 * 接收每日定时签到提醒，并发出系统通知。
 *
 * 通知点击后跳转到 MainActivity，方便用户查看位置信息。
 * 不包含任何自动签到逻辑。
 */
public class WorkplaceReminderReceiver extends BroadcastReceiver {

    private static final int NOTIF_ID_IN  = 2001;
    private static final int NOTIF_ID_OUT = 2002;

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
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVibrate(new long[]{0, 300, 200, 300})
                .build();

        NotificationManager nm = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            int notifId = "in".equals(type) ? NOTIF_ID_IN : NOTIF_ID_OUT;
            nm.notify(notifId, notification);
            XLog.d("WorkplaceReminderReceiver: notification sent - " + title);
        }

        // 仅地点签到提醒需要重排下次；通用日程提醒不需要
        if (!"schedule".equals(type)) {
            new WorkplaceReminderManager(context).scheduleAll();
        }
    }
}
