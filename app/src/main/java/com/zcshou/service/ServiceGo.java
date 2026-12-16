package com.zcshou.service;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationManager;
import android.location.provider.ProviderProperties;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Message;
import android.os.Process;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.preference.PreferenceManager;

import com.elvishew.xlog.XLog;
import com.zcshou.gogogo.MainActivity;
import com.zcshou.gogogo.R;
import com.zcshou.joystick.JoyStick;
import com.zcshou.utils.Obs;

public class ServiceGo extends Service {
    /** 服务是否在运行（供 Activity 重建后同步按钮状态） */
    public static final String PREF_RUNNING = "mock_service_running";
    private static final String PREF_LNG = "mock_last_lng";
    private static final String PREF_LAT = "mock_last_lat";
    private static final String PREF_ALT = "mock_last_alt";

    // 首次启动默认坐标（济南），之后始终从持久化恢复，避免进程重建后静默回到错误位置
    private static final double DEFAULT_LAT = 36.667662;
    private static final double DEFAULT_LNG = 117.027707;
    private static final double DEFAULT_ALT = 55.0D;

    private volatile double mCurLat = DEFAULT_LAT;
    private volatile double mCurLng = DEFAULT_LNG;
    private volatile double mCurAlt = DEFAULT_ALT;
    private volatile float mCurBea = 0.0F;
    private volatile double mSpeed = 1.2;        /* 默认的速度，单位 m/s */
    private static final int HANDLER_MSG_ID = 0;
    private static final int INJECT_INTERVAL_MS = 100;
    // 使用通用线程名，避免暴露"ServiceGo"特征
    private static final String SERVICE_GO_HANDLER_NAME = Obs.worker();
    private LocationManager mLocManager;
    private HandlerThread mLocHandlerThread;
    private Handler mLocHandler;
    private volatile boolean isStop = false;
    private SharedPreferences mPreferences;
    // 通知栏消息
    private static final int SERVICE_GO_NOTE_ID = 1;
    // 通用化的action/channel名，避免暴露"JoyStick"/"ServiceGo"特征
    private static final String SERVICE_GO_NOTE_ACTION_JOYSTICK_SHOW = Obs.overlayShow();
    private static final String SERVICE_GO_NOTE_ACTION_JOYSTICK_HIDE = Obs.overlayHide();
    private static final String SERVICE_GO_NOTE_CHANNEL_ID = "NAV_HELPER_CHAN";
    private static final String SERVICE_GO_NOTE_CHANNEL_NAME = "NAV_HELPER_CHAN";
    private NoteActionReceiver mActReceiver;
    // 摇杆相关
    private JoyStick mJoyStick;

    private final ServiceGoBinder mBinder = new ServiceGoBinder();

    @Override
    public IBinder onBind(Intent intent) {
        return mBinder;
    }

    @Override
    public void onCreate() {
        super.onCreate();

        mPreferences = PreferenceManager.getDefaultSharedPreferences(this);
        restoreLastPosition();

        try {
            mLocManager = (LocationManager) this.getSystemService(Context.LOCATION_SERVICE);
            removeTestProviderNetwork();
            addTestProviderNetwork();
            removeTestProviderGPS();
            addTestProviderGPS();
        } catch (Exception e) {
            XLog.e(Obs.tag(), e);
        }

        try {
            initNotification();
        } catch (Exception e) {
            XLog.e(Obs.tag(), e);
        }

        try {
            initJoyStick();
        } catch (Exception e) {
            XLog.e(Obs.tag(), e);
            mJoyStick = null;
        }

        try {
            initGoLocation();
        } catch (Exception e) {
            XLog.e(Obs.tag(), e);
        }

        mPreferences.edit().putBoolean(PREF_RUNNING, true).apply();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // START_STICKY 重启时 intent 为 null，使用持久化的上次坐标继续注入
        if (intent != null) {
            mCurLng = intent.getDoubleExtra(MainActivity.LNG_MSG_ID, mCurLng);
            mCurLat = intent.getDoubleExtra(MainActivity.LAT_MSG_ID, mCurLat);
            mCurAlt = intent.getDoubleExtra(MainActivity.ALT_MSG_ID, mCurAlt);
            persistPosition();
        }
        if (mJoyStick != null) {
            mJoyStick.setCurrentPosition(mCurLng, mCurLat, mCurAlt);
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        isStop = true;
        if (mPreferences != null) {
            mPreferences.edit().putBoolean(PREF_RUNNING, false).apply();
        }
        if (mLocHandler != null) mLocHandler.removeMessages(HANDLER_MSG_ID);
        if (mLocHandlerThread != null) mLocHandlerThread.quit();

        if (mJoyStick != null) {
            try {
                mJoyStick.destroy();
            } catch (Exception e) {
                XLog.e(Obs.tag(), e);
            }
        }

        removeTestProviderNetwork();
        removeTestProviderGPS();

        try { unregisterReceiver(mActReceiver); } catch (Exception ignored) {}
        stopForeground(STOP_FOREGROUND_REMOVE);

        super.onDestroy();
    }

    private void restoreLastPosition() {
        if (mPreferences == null) return;
        if (mPreferences.contains(PREF_LNG)) {
            mCurLng = Double.longBitsToDouble(mPreferences.getLong(
                    PREF_LNG, Double.doubleToRawLongBits(mCurLng)));
        }
        if (mPreferences.contains(PREF_LAT)) {
            mCurLat = Double.longBitsToDouble(mPreferences.getLong(
                    PREF_LAT, Double.doubleToRawLongBits(mCurLat)));
        }
        if (mPreferences.contains(PREF_ALT)) {
            mCurAlt = Double.longBitsToDouble(mPreferences.getLong(
                    PREF_ALT, Double.doubleToRawLongBits(mCurAlt)));
        }
    }

    private void persistPosition() {
        if (mPreferences == null) return;
        mPreferences.edit()
                .putLong(PREF_LNG, Double.doubleToRawLongBits(mCurLng))
                .putLong(PREF_LAT, Double.doubleToRawLongBits(mCurLat))
                .putLong(PREF_ALT, Double.doubleToRawLongBits(mCurAlt))
                .apply();
    }

    private void initNotification() {
        mActReceiver = new NoteActionReceiver();
        IntentFilter filter = new IntentFilter();
        filter.addAction(SERVICE_GO_NOTE_ACTION_JOYSTICK_SHOW);
        filter.addAction(SERVICE_GO_NOTE_ACTION_JOYSTICK_HIDE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(mActReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(mActReceiver, filter);
        }

        NotificationChannel mChannel = new NotificationChannel(SERVICE_GO_NOTE_CHANNEL_ID, SERVICE_GO_NOTE_CHANNEL_NAME, NotificationManager.IMPORTANCE_DEFAULT);
        NotificationManager notificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

        if (notificationManager != null) {
            notificationManager.createNotificationChannel(mChannel);
        }

        //准备intent
        Intent clickIntent = new Intent(this, MainActivity.class);
        PendingIntent clickPI = PendingIntent.getActivity(this, 1, clickIntent, PendingIntent.FLAG_IMMUTABLE);
        Intent showIntent = new Intent(SERVICE_GO_NOTE_ACTION_JOYSTICK_SHOW);
        PendingIntent showPendingPI = PendingIntent.getBroadcast(this, 0, showIntent, PendingIntent.FLAG_IMMUTABLE);
        Intent hideIntent = new Intent(SERVICE_GO_NOTE_ACTION_JOYSTICK_HIDE);
        PendingIntent hidePendingPI = PendingIntent.getBroadcast(this, 0, hideIntent, PendingIntent.FLAG_IMMUTABLE);

        Notification notification = new NotificationCompat.Builder(this, SERVICE_GO_NOTE_CHANNEL_ID)
                .setChannelId(SERVICE_GO_NOTE_CHANNEL_ID)
                .setContentTitle(getResources().getString(R.string.app_name))
                .setContentText(getResources().getString(R.string.app_service_tips))
                .setContentIntent(clickPI)
                .addAction(new NotificationCompat.Action(null, getResources().getString(R.string.note_show), showPendingPI))
                .addAction(new NotificationCompat.Action(null, getResources().getString(R.string.note_hide), hidePendingPI))
                .setSmallIcon(R.drawable.ic_position)
                .build();

        startForeground(SERVICE_GO_NOTE_ID, notification);
    }

    private void initJoyStick() {
        mJoyStick = new JoyStick(this);
        mJoyStick.setListener(new JoyStick.JoyStickClickListener() {
            @Override
            public void onMoveInfo(double speed, double disLng, double disLat, double angle) {
                mSpeed = speed;
                // 根据当前的经纬度和距离，计算下一个经纬度
                // Latitude: 1 deg = 110.574 km
                // Longitude: 1 deg = 111.320*cos(latitude) km
                mCurLng += disLng / (111.320 * Math.cos(Math.abs(mCurLat) * Math.PI / 180));
                mCurLat += disLat / 110.574;
                mCurBea = (float) angle;
                persistPosition();
            }

            @Override
            public void onPositionInfo(double lng, double lat, double alt) {
                mCurLng = lng;
                mCurLat = lat;
                mCurAlt = alt;
                persistPosition();
            }
        });
        mJoyStick.show();
    }

    private void initGoLocation() {
        // 创建 HandlerThread 实例，第一个参数是线程的名字
        mLocHandlerThread = new HandlerThread(SERVICE_GO_HANDLER_NAME, Process.THREAD_PRIORITY_FOREGROUND);
        // 启动 HandlerThread 线程
        mLocHandlerThread.start();
        // Handler 对象与 HandlerThread 的 Looper 对象的绑定
        mLocHandler = new Handler(mLocHandlerThread.getLooper()) {
            @Override
            public void handleMessage(@NonNull Message msg) {
                if (isStop) {
                    return;
                }
                setLocationNetwork();
                setLocationGPS();
                // 不阻塞 HandlerThread，用延时消息代替 Thread.sleep
                sendEmptyMessageDelayed(HANDLER_MSG_ID, INJECT_INTERVAL_MS);
            }
        };

        mLocHandler.sendEmptyMessage(HANDLER_MSG_ID);
    }

    private void removeTestProviderGPS() {
        try {
            mLocManager.setTestProviderEnabled(LocationManager.GPS_PROVIDER, false);
        } catch (Exception ignored) {
        }
        try {
            mLocManager.removeTestProvider(LocationManager.GPS_PROVIDER);
        } catch (Exception e) {
            XLog.e(Obs.tag());
        }
    }

    // 注意下面临时添加 @SuppressLint("wrongconstant") 以处理 addTestProvider 参数值的 lint 错误
    @SuppressLint("wrongconstant")
    private void addTestProviderGPS() {
        try {
            // 注意，由于 android api 问题，下面的参数会提示错误(以下参数是通过相关API获取的真实GPS参数，不是随便写的)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                mLocManager.addTestProvider(LocationManager.GPS_PROVIDER, false, true, false,
                        false, true, true, true, ProviderProperties.POWER_USAGE_HIGH, ProviderProperties.ACCURACY_FINE);
            } else {
                mLocManager.addTestProvider(LocationManager.GPS_PROVIDER, false, true, false,
                        false, true, true, true, Criteria.POWER_HIGH, Criteria.ACCURACY_FINE);
            }
            mLocManager.setTestProviderEnabled(LocationManager.GPS_PROVIDER, true);
        } catch (Exception e) {
            XLog.e(Obs.tag());
        }
    }

    private void setLocationGPS() {
        try {
            // 尽可能模拟真实的 GPS 数据
            Location loc = new Location(LocationManager.GPS_PROVIDER);
            loc.setAccuracy(5.0f);                         // 水平精度（米）
            loc.setAltitude(mCurAlt);                     // 设置高度，在 WGS 84 参考坐标系中的米
            loc.setBearing(mCurBea);                       // 方向（度）
            loc.setLatitude(mCurLat);                   // 纬度（度）
            loc.setLongitude(mCurLng);                  // 经度（度）
            loc.setTime(System.currentTimeMillis());    // 本地时间
            loc.setSpeed((float) mSpeed);
            loc.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
            Bundle bundle = new Bundle();
            // 卫星数量使用随机值(4~12)，避免固定7被检测
            bundle.putInt("satellites", 4 + (int)(Math.random() * 9));
            loc.setExtras(bundle);

            mLocManager.setTestProviderLocation(LocationManager.GPS_PROVIDER, loc);
        } catch (Exception e) {
            XLog.e(Obs.tag());
        }
    }

    private void removeTestProviderNetwork() {
        try {
            mLocManager.setTestProviderEnabled(LocationManager.NETWORK_PROVIDER, false);
        } catch (Exception ignored) {
        }
        try {
            mLocManager.removeTestProvider(LocationManager.NETWORK_PROVIDER);
        } catch (Exception e) {
            XLog.e(Obs.tag());
        }
    }

    // 注意下面临时添加 @SuppressLint("wrongconstant") 以处理 addTestProvider 参数值的 lint 错误
    @SuppressLint("wrongconstant")
    private void addTestProviderNetwork() {
        try {
            // 注意，由于 android api 问题，下面的参数会提示错误(以下参数是通过相关API获取的真实NETWORK参数，不是随便写的)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                mLocManager.addTestProvider(LocationManager.NETWORK_PROVIDER, true, false,
                        true, true, true, true,
                        true, ProviderProperties.POWER_USAGE_LOW, ProviderProperties.ACCURACY_COARSE);
            } else {
                mLocManager.addTestProvider(LocationManager.NETWORK_PROVIDER, true, false,
                        true, true, true, true,
                        true, Criteria.POWER_LOW, Criteria.ACCURACY_COARSE);
            }
            mLocManager.setTestProviderEnabled(LocationManager.NETWORK_PROVIDER, true);
        } catch (Exception e) {
            XLog.e(Obs.tag());
        }
    }

    private void setLocationNetwork() {
        try {
            // 尽可能模拟真实的 NETWORK 数据
            Location loc = new Location(LocationManager.NETWORK_PROVIDER);
            loc.setAccuracy(35.0f);                         // 水平精度（米）
            loc.setAltitude(mCurAlt);                     // 设置高度，在 WGS 84 参考坐标系中的米
            loc.setBearing(mCurBea);                       // 方向（度）
            loc.setLatitude(mCurLat);                   // 纬度（度）
            loc.setLongitude(mCurLng);                  // 经度（度）
            loc.setTime(System.currentTimeMillis());    // 本地时间
            loc.setSpeed((float) mSpeed);
            loc.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
            // Network定位不含satellites字段，但添加合理的时间戳等extras
            Bundle bundle = new Bundle();
            bundle.putInt("networkType", 1); // LTE
            loc.setExtras(bundle);

            mLocManager.setTestProviderLocation(LocationManager.NETWORK_PROVIDER, loc);
        } catch (Exception e) {
            XLog.e(Obs.tag());
        }
    }

    public class NoteActionReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (action != null && mJoyStick != null) {
                if (action.equals(SERVICE_GO_NOTE_ACTION_JOYSTICK_SHOW)) {
                    mJoyStick.show();
                }

                if (action.equals(SERVICE_GO_NOTE_ACTION_JOYSTICK_HIDE)) {
                    mJoyStick.hide();
                }
            }
        }
    }

    public class ServiceGoBinder extends Binder {
        public void setPosition(double lng, double lat, double alt) {
            if (mLocHandler != null) {
                mLocHandler.removeMessages(HANDLER_MSG_ID);
                mCurLng = lng;
                mCurLat = lat;
                mCurAlt = alt;
                persistPosition();
                mLocHandler.sendEmptyMessage(HANDLER_MSG_ID);
            } else {
                mCurLng = lng;
                mCurLat = lat;
                mCurAlt = alt;
                persistPosition();
            }
            if (mJoyStick != null) {
                mJoyStick.setCurrentPosition(mCurLng, mCurLat, mCurAlt);
            }
        }
    }
}
