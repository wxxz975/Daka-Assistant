package com.zcshou.controller;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.os.IBinder;
import android.provider.Settings;
import android.view.View;

import androidx.preference.PreferenceManager;

import com.baidu.mapapi.model.LatLng;
import com.elvishew.xlog.XLog;
import com.zcshou.utils.Obs;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.zcshou.gogogo.MainActivity;
import com.zcshou.gogogo.R;
import com.zcshou.service.ServiceGo;
import com.zcshou.utils.GoUtils;
import com.zcshou.utils.MapUtils;

/**
 * 位置辅助服务控制器，负责：
 * - 前置检查（网络/GPS/悬浮窗/位置权限）
 * - 启动/停止 ServiceGo 前台服务
 * - 通过 Binder 更新服务内部坐标
 * - 与 Activity 生命周期解耦（onDestroy 调用 release 仅解绑，不停止服务）
 */
public class MockLocationController {

    public interface Callback {
        /** 服务启动成功后回调，可刷新 UI */
        void onServiceStarted();
        /** 服务停止后回调，可刷新 UI */
        void onServiceStopped();
        /** 坐标更新后回调 */
        void onPositionUpdated();
    }

    private final Activity mActivity;
    private final SharedPreferences mPreferences;
    private final FloatingActionButton mButtonStart;
    private final Callback mCallback;

    private boolean mIsRunning = false;
    private boolean mBound = false;
    private ServiceGo.ServiceGoBinder mServiceBinder;
    /** bindService 是异步的，连接建立前提交的目标位置先暂存 */
    private double[] mPendingPosition;
    private final ServiceConnection mConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            mServiceBinder = (ServiceGo.ServiceGoBinder) service;
            if (mPendingPosition != null) {
                mServiceBinder.setPosition(mPendingPosition[0], mPendingPosition[1], mPendingPosition[2]);
                mPendingPosition = null;
            }
        }
        @Override
        public void onServiceDisconnected(ComponentName name) {
            mServiceBinder = null;
        }
    };

    public MockLocationController(Activity activity, FloatingActionButton button, Callback callback) {
        mActivity     = activity;
        mButtonStart  = button;
        mCallback     = callback;
        mPreferences  = PreferenceManager.getDefaultSharedPreferences(activity);
        // Activity 重建后根据持久化状态恢复运行标记，并重新绑定仍在运行的前台服务
        mIsRunning = mPreferences.getBoolean(ServiceGo.PREF_RUNNING, false);
        if (mIsRunning) {
            bindService();
        }
    }

    public boolean isRunning() { return mIsRunning; }

    /**
     * 主操作入口：根据当前状态执行启动/停止/更新位置。
     * @param targetBd09 当前地图标记的 BD09 坐标，null 表示无选中点
     * @param anchorView 用于 Snackbar 挂载
     */
    public void toggle(LatLng targetBd09, View anchorView) {
        // 停止操作不需要网络/GPS/悬浮窗前置条件，避免离线或权限被撤回后无法停止
        if (mIsRunning && targetBd09 == null) {
            stop();
            Snackbar.make(anchorView, Obs.svcStopped(), Snackbar.LENGTH_LONG).show();
            mButtonStart.setImageResource(R.drawable.ic_position);
            if (mCallback != null) mCallback.onServiceStopped();
            return;
        }
        if (!GoUtils.isNetworkAvailable(mActivity)) {
            GoUtils.DisplayToast(mActivity, mActivity.getString(R.string.app_error_network));
            return;
        }
        if (!GoUtils.isGpsOpened(mActivity)) {
            GoUtils.showEnableGpsDialog(mActivity);
            return;
        }
        if (!Settings.canDrawOverlays(mActivity.getApplicationContext())) {
            GoUtils.showEnableFloatWindowDialog(mActivity);
            XLog.e(Obs.tag(), Obs.noOverlayPerm());
            return;
        }

        if (mIsRunning) {
            handleRunningState(targetBd09, anchorView);
        } else {
            handleStoppedState(targetBd09, anchorView);
        }
    }

    /** 已在运行时：无选中点则停止，有选中点则传送到新位置 */
    private void handleRunningState(LatLng targetBd09, View anchorView) {
        double[] wgs = MapUtils.bd2wgs(targetBd09.longitude, targetBd09.latitude);
        double alt   = parseAltitude();
        if (mServiceBinder != null) {
            mServiceBinder.setPosition(wgs[0], wgs[1], alt);
        } else {
            mPendingPosition = new double[]{wgs[0], wgs[1], alt};
            bindService();
        }
        Snackbar.make(anchorView, Obs.posUpdated(), Snackbar.LENGTH_LONG).show();
        if (mCallback != null) mCallback.onPositionUpdated();
        if (GoUtils.isWifiEnabled(mActivity)) GoUtils.showDisableWifiDialog(mActivity);
    }

    /** 未在运行时：检查模拟权限后启动 */
    private void handleStoppedState(LatLng targetBd09, View anchorView) {
        if (!GoUtils.isAllowMockLocation(mActivity)) {
            GoUtils.showEnableMockLocationDialog(mActivity);
            XLog.e(Obs.tag(), Obs.noMockPerm());
            return;
        }
        if (targetBd09 == null) {
            Snackbar.make(anchorView, mActivity.getString(R.string.dialog_select_location_first), Snackbar.LENGTH_LONG).show();
            return;
        }
        if (start(targetBd09)) {
            mButtonStart.setImageResource(R.drawable.ic_fly);
            Snackbar.make(anchorView, Obs.svcStarted(), Snackbar.LENGTH_LONG).show();
            if (mCallback != null) mCallback.onServiceStarted();
            if (GoUtils.isWifiEnabled(mActivity)) GoUtils.showDisableWifiDialog(mActivity);
        }
    }

    private boolean start(LatLng bd09) {
        double[] wgs = MapUtils.bd2wgs(bd09.longitude, bd09.latitude);
        double alt   = parseAltitude();
        mPendingPosition = new double[]{wgs[0], wgs[1], alt};

        Intent intent = new Intent(mActivity, ServiceGo.class);
        intent.putExtra(MainActivity.LNG_MSG_ID, wgs[0]);
        intent.putExtra(MainActivity.LAT_MSG_ID, wgs[1]);
        intent.putExtra(MainActivity.ALT_MSG_ID, alt);
        bindService();
        try {
            mActivity.startForegroundService(intent);
        } catch (Exception e) {
            XLog.e(Obs.tag(), e);
            unbindService();
            mPendingPosition = null;
            mIsRunning = false;
            mPreferences.edit().putBoolean(ServiceGo.PREF_RUNNING, false).apply();
            GoUtils.DisplayToast(mActivity, "启动位置服务失败，请稍后重试");
            return false;
        }

        mIsRunning = true;
        mPreferences.edit().putBoolean(ServiceGo.PREF_RUNNING, true).apply();
        XLog.d(Obs.tag());
        return true;
    }

    public void stop() {
        unbindService();
        mActivity.stopService(new Intent(mActivity, ServiceGo.class));
        mIsRunning = false;
        mServiceBinder = null;
        mPendingPosition = null;
        mPreferences.edit().putBoolean(ServiceGo.PREF_RUNNING, false).apply();
    }

    /**
     * Activity 销毁时调用：只解绑连接，不停止前台服务。
     * 用户主动停止由 toggle/stop 负责。
     */
    public void release() {
        unbindService();
        mServiceBinder = null;
    }

    private void bindService() {
        if (mBound) return;
        Intent intent = new Intent(mActivity, ServiceGo.class);
        try {
            mBound = mActivity.bindService(intent, mConnection, Context.BIND_AUTO_CREATE);
        } catch (Exception e) {
            XLog.e(Obs.tag(), e);
            mBound = false;
        }
    }

    private void unbindService() {
        if (!mBound) return;
        try {
            mActivity.unbindService(mConnection);
        } catch (Exception e) {
            XLog.w(Obs.tag(), e.getMessage());
        }
        mBound = false;
        mServiceBinder = null;
    }

    private double parseAltitude() {
        try {
            return Double.parseDouble(mPreferences.getString("setting_altitude", "55.0"));
        } catch (NumberFormatException e) {
            return 55.0;
        }
    }
}
