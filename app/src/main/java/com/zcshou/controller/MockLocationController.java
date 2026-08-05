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
    private ServiceGo.ServiceGoBinder mServiceBinder;
    private final ServiceConnection mConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            mServiceBinder = (ServiceGo.ServiceGoBinder) service;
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
    }

    public boolean isRunning() { return mIsRunning; }

    /**
     * 主操作入口：根据当前状态执行启动/停止/更新位置。
     * @param targetBd09 当前地图标记的 BD09 坐标，null 表示无选中点
     * @param anchorView 用于 Snackbar 挂载
     */
    public void toggle(LatLng targetBd09, View anchorView) {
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
        if (targetBd09 == null) {
            stop();
            Snackbar.make(anchorView, Obs.svcStopped(), Snackbar.LENGTH_LONG).show();
            mButtonStart.setImageResource(R.drawable.ic_position);
            if (mCallback != null) mCallback.onServiceStopped();
        } else {
            double[] wgs = MapUtils.bd2wgs(targetBd09.longitude, targetBd09.latitude);
            double alt   = parseAltitude();
            if (mServiceBinder != null) {
                mServiceBinder.setPosition(wgs[0], wgs[1], alt);
            }
            Snackbar.make(anchorView, Obs.posUpdated(), Snackbar.LENGTH_LONG).show();
            if (mCallback != null) mCallback.onPositionUpdated();
            if (GoUtils.isWifiEnabled(mActivity)) GoUtils.showDisableWifiDialog(mActivity);
        }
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
        start(targetBd09);
        mButtonStart.setImageResource(R.drawable.ic_fly);
        Snackbar.make(anchorView, Obs.svcStarted(), Snackbar.LENGTH_LONG).show();
        if (mCallback != null) mCallback.onServiceStarted();
        if (GoUtils.isWifiEnabled(mActivity)) GoUtils.showDisableWifiDialog(mActivity);
    }

    private void start(LatLng bd09) {
        double[] wgs = MapUtils.bd2wgs(bd09.longitude, bd09.latitude);
        double alt   = parseAltitude();

        Intent intent = new Intent(mActivity, ServiceGo.class);
        mActivity.bindService(intent, mConnection, Context.BIND_AUTO_CREATE);
        intent.putExtra(MainActivity.LNG_MSG_ID, wgs[0]);
        intent.putExtra(MainActivity.LAT_MSG_ID, wgs[1]);
        intent.putExtra(MainActivity.ALT_MSG_ID, alt);
        mActivity.startForegroundService(intent);

        mIsRunning = true;
        XLog.d(Obs.tag());
    }

    public void stop() {
        try {
            mActivity.unbindService(mConnection);
        } catch (Exception e) {
            XLog.w(Obs.tag(), e.getMessage());
        }
        mActivity.stopService(new Intent(mActivity, ServiceGo.class));
        mIsRunning = false;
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
