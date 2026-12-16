package com.zcshou.gogogo;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;

import com.elvishew.xlog.XLog;
import com.zcshou.database.DataBaseWorkplace;
import com.zcshou.reminder.WorkplaceReminderManager;
import com.zcshou.utils.GoUtils;
import com.zcshou.utils.Obs;

import java.util.Locale;

/**
 * 地点管理界面。
 *
 * 功能：
 * - 查看/新增/编辑/删除地点
 * - 为每个地点设置上/下班签到提醒时间
 * - 保存后自动重新调度提醒
 *
 * 坐标选取：跳转到 MainActivity 地图选点后回传（预留 setResult 接口）。
 */
public class WorkplaceActivity extends BaseActivity {

    private DataBaseWorkplace mDbHelper;
    private SQLiteDatabase mDb;
    private SimpleCursorAdapter mAdapter;
    private Cursor mCursor;
    private ListView mListView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(getResources().getColor(R.color.colorPrimary, getTheme()));
        setContentView(R.layout.activity_workplace);

        ActionBar ab = getSupportActionBar();
        if (ab != null) {
            ab.setDisplayHomeAsUpEnabled(true);
            ab.setTitle(Obs.placeMgr());
        }

        mDbHelper = new DataBaseWorkplace(this);
        mDb       = mDbHelper.getWritableDatabase();
        mListView = findViewById(R.id.workplace_list);

        refreshList();

        findViewById(R.id.btn_add_workplace).setOnClickListener(v -> showEditDialog(-1));
    }

    @Override
    protected void onDestroy() {
        if (mCursor != null) mCursor.close();
        super.onDestroy();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void refreshList() {
        Cursor oldCursor = mCursor;
        mCursor = mDbHelper.queryAll(mDb);

        mAdapter = new SimpleCursorAdapter(
                this,
                android.R.layout.simple_list_item_2,
                mCursor,
                new String[]{DataBaseWorkplace.COLUMN_NAME,
                             DataBaseWorkplace.COLUMN_CHECK_IN_TIME},
                new int[]{android.R.id.text1, android.R.id.text2},
                0);
        mListView.setAdapter(mAdapter);
        if (oldCursor != null) oldCursor.close();

        mListView.setOnItemClickListener((parent, view, position, id) ->
                showEditDialog(id));

        mListView.setOnItemLongClickListener((parent, view, position, id) -> {
            new AlertDialog.Builder(this)
                    .setTitle("删除地点")
                    .setMessage(Obs.confirmDelete())
                    .setPositiveButton("删除", (d, w) -> {
                        // 删除前先取消该地点的闹钟，避免删除后查不到 id 导致旧闹钟残留
                        new WorkplaceReminderManager(this).cancelForWorkplace(id);
                        mDbHelper.delete(id);
                        reschedule();
                        refreshList();
                        GoUtils.DisplayToast(this, "已删除");
                    })
                    .setNegativeButton(getResources().getString(R.string.dialog_cancel), null)
                    .show();
            return true;
        });
    }

    /** 弹出新建/编辑对话框；id = -1 表示新建 */
    private void showEditDialog(long id) {
        View view = LayoutInflater.from(this)
                .inflate(R.layout.dialog_workplace_edit, null);

        EditText etName    = view.findViewById(R.id.et_workplace_name);
        EditText etLng     = view.findViewById(R.id.et_workplace_lng);
        EditText etLat     = view.findViewById(R.id.et_workplace_lat);
        TextView tvCheckIn = view.findViewById(R.id.tv_check_in_time);
        TextView tvCheckOut= view.findViewById(R.id.tv_check_out_time);
        Button btnPickIn   = view.findViewById(R.id.btn_pick_in_time);
        Button btnPickOut  = view.findViewById(R.id.btn_pick_out_time);

        final String[] checkInTime  = {"09:00"};
        final String[] checkOutTime = {"18:00"};

        final double[] bd09Lng = {0};
        final double[] bd09Lat  = {0};

        if (id > 0) {
            try (Cursor c = mDb.query(DataBaseWorkplace.TABLE_NAME, null,
                    DataBaseWorkplace.COLUMN_ID + " = ?",
                    new String[]{String.valueOf(id)}, null, null, null)) {
                if (c != null && c.moveToFirst()) {
                    etName.setText(c.getString(c.getColumnIndexOrThrow(DataBaseWorkplace.COLUMN_NAME)));
                    checkInTime[0]  = c.getString(c.getColumnIndexOrThrow(DataBaseWorkplace.COLUMN_CHECK_IN_TIME));
                    checkOutTime[0] = c.getString(c.getColumnIndexOrThrow(DataBaseWorkplace.COLUMN_CHECK_OUT_TIME));
                    bd09Lng[0] = c.getDouble(c.getColumnIndexOrThrow(DataBaseWorkplace.COLUMN_BD09_LNG));
                    bd09Lat[0] = c.getDouble(c.getColumnIndexOrThrow(DataBaseWorkplace.COLUMN_BD09_LAT));
                    if (bd09Lng[0] != 0 || bd09Lat[0] != 0) {
                        etLng.setText(String.valueOf(bd09Lng[0]));
                        etLat.setText(String.valueOf(bd09Lat[0]));
                    }
                }
            } catch (Exception e) {
                XLog.e("WorkplaceActivity: load record error - " + e.getMessage());
            }
        }

        tvCheckIn.setText(Obs.checkInLabel() + checkInTime[0]);
        tvCheckOut.setText(Obs.checkOutLabel() + checkOutTime[0]);

        btnPickIn.setOnClickListener(v -> {
            int[] hm = parseTime(checkInTime[0]);
            new TimePickerDialog(this, (tp, h, m) -> {
                checkInTime[0] = String.format(Locale.US, "%02d:%02d", h, m);
                tvCheckIn.setText(Obs.checkInLabel() + checkInTime[0]);
            }, hm[0], hm[1], true).show();
        });

        btnPickOut.setOnClickListener(v -> {
            int[] hm = parseTime(checkOutTime[0]);
            new TimePickerDialog(this, (tp, h, m) -> {
                checkOutTime[0] = String.format(Locale.US, "%02d:%02d", h, m);
                tvCheckOut.setText(Obs.checkOutLabel() + checkOutTime[0]);
            }, hm[0], hm[1], true).show();
        });

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(id > 0 ? Obs.editPlace() : Obs.newPlace())
                .setView(view)
                .setPositiveButton("保存", null)
                .setNegativeButton("取消", null)
                .create();
        dialog.show();
        // 校验失败时保持对话框不关闭
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) {
                GoUtils.DisplayToast(this, "地点名称不能为空");
                return;
            }
            String lngStr = etLng.getText().toString().trim();
            String latStr = etLat.getText().toString().trim();
            double lng = 0;
            double lat = 0;
            if (!lngStr.isEmpty() || !latStr.isEmpty()) {
                if (lngStr.isEmpty() || latStr.isEmpty()) {
                    GoUtils.DisplayToast(this, "经纬度需同时填写或同时留空");
                    return;
                }
                try {
                    lng = Double.parseDouble(lngStr);
                    lat = Double.parseDouble(latStr);
                } catch (NumberFormatException e) {
                    GoUtils.DisplayToast(this, "坐标格式不正确");
                    return;
                }
                if (lng < -180.0 || lng > 180.0) {
                    GoUtils.DisplayToast(this, getResources().getString(R.string.app_error_longitude));
                    return;
                }
                if (lat < -90.0 || lat > 90.0) {
                    GoUtils.DisplayToast(this, getResources().getString(R.string.app_error_latitude));
                    return;
                }
            }
            bd09Lng[0] = lng;
            bd09Lat[0] = lat;
            if (id > 0) {
                mDbHelper.update(id, name, bd09Lng[0], bd09Lat[0],
                        checkInTime[0], checkOutTime[0], 1);
            } else {
                mDbHelper.insert(name, bd09Lng[0], bd09Lat[0],
                        checkInTime[0], checkOutTime[0]);
            }
            reschedule();
            refreshList();
            GoUtils.DisplayToast(this, "已保存，提醒已更新");
            dialog.dismiss();
        });
    }

    private void reschedule() {
        new WorkplaceReminderManager(this).scheduleAll();
    }

    private int[] parseTime(String t) {
        try {
            String[] p = t.split(":");
            return new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1])};
        } catch (Exception e) {
            return new int[]{9, 0};
        }
    }
}
