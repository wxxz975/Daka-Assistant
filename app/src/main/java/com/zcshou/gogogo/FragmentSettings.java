package com.zcshou.gogogo;

import android.os.Bundle;
import android.text.InputType;

import androidx.preference.EditTextPreference;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;
import androidx.preference.SwitchPreferenceCompat;

import com.zcshou.utils.GoUtils;

import java.util.Objects;

public class FragmentSettings extends PreferenceFragmentCompat {

    /**
     * 带范围校验的 EditTextPreference。
     * @param min       最小允许值（含）
     * @param max       最大允许值（含）
     * @param rangeHint 范围说明，如 "0 ~ 100"，null 时不附加提示
     */
    private void setupRangedDecimalPreference(EditTextPreference preference,
                                              double min, double max, String rangeHint) {
        if (preference == null) return;
        preference.setSummaryProvider(
                (Preference.SummaryProvider<EditTextPreference>) EditTextPreference::getText);
        preference.setOnBindEditTextListener(editText -> {
            editText.setInputType(InputType.TYPE_CLASS_NUMBER
                    | InputType.TYPE_NUMBER_FLAG_DECIMAL
                    | InputType.TYPE_NUMBER_FLAG_SIGNED);
            editText.setSelection(editText.length());
        });
        preference.setOnPreferenceChangeListener((pref, newValue) -> {
            String raw = newValue.toString().trim();
            if (raw.isEmpty()) {
                GoUtils.DisplayToast(getContext(),
                        getResources().getString(R.string.app_error_input_null));
                return false;
            }
            try {
                double v = Double.parseDouble(raw);
                if (v < min || v > max) {
                    String msg = rangeHint != null
                            ? "请输入 " + rangeHint + " 范围内的值"
                            : "输入值超出允许范围";
                    GoUtils.DisplayToast(getContext(), msg);
                    return false;
                }
            } catch (NumberFormatException e) {
                GoUtils.DisplayToast(getContext(), "请输入有效的数字");
                return false;
            }
            return true;
        });
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        // Load the preferences from an XML resource
        addPreferencesFromResource(R.xml.preferences_main);

        ListPreference pfJoystick = findPreference("setting_joystick_type");
        if (pfJoystick != null) {
            // 使用自定义 SummaryProvider
            pfJoystick.setSummaryProvider((Preference.SummaryProvider<ListPreference>) preference -> Objects.requireNonNull(preference.getEntry()));
            pfJoystick.setOnPreferenceChangeListener((preference, newValue) -> !newValue.toString().trim().isEmpty());
        }

        // 步行速度 0.1 ~ 5 m/s
        EditTextPreference pfWalk = findPreference("setting_walk");
        setupRangedDecimalPreference(pfWalk, 0.1, 5.0, "0.1 ~ 5.0");

        // 跑步速度 1 ~ 15 m/s
        EditTextPreference pfRun = findPreference("setting_run");
        setupRangedDecimalPreference(pfRun, 1.0, 15.0, "1.0 ~ 15.0");

        // 骑车速度 1 ~ 30 m/s
        EditTextPreference pfBike = findPreference("setting_bike");
        setupRangedDecimalPreference(pfBike, 1.0, 30.0, "1.0 ~ 30.0");

        // 海拔 -500 ~ 9999 m
        EditTextPreference pfAltitude = findPreference("setting_altitude");
        setupRangedDecimalPreference(pfAltitude, -500.0, 9999.0, "-500 ~ 9999");

        // 随机偏移（单位：米），与 HistoryActivity.randomOffset 保持一致
        EditTextPreference pfLatOffset = findPreference("setting_lat_max_offset");
        setupRangedDecimalPreference(pfLatOffset, 0.0, 1000.0, "0 ~ 1000");

        EditTextPreference pfLonOffset = findPreference("setting_lon_max_offset");
        setupRangedDecimalPreference(pfLonOffset, 0.0, 1000.0, "0 ~ 1000");

        SwitchPreferenceCompat pLog = findPreference("setting_log_off");
        if (pLog != null) {
            pLog.setOnPreferenceChangeListener((preference, newValue) -> {
                boolean logOff = (Boolean) newValue;
                // 先写入再刷新，refreshLogging 会读取该偏好
                if (getContext() != null) {
                    PreferenceManager.getDefaultSharedPreferences(requireContext())
                            .edit().putBoolean(preference.getKey(), logOff).apply();
                    GoApplication.refreshLogging(requireContext());
                }
                return true;
            });
        }

        // 历史记录有效期 1 ~ 3650 天，避免 0/负值清空全部记录
        EditTextPreference pfPosHisValid = findPreference("setting_history_expiration");
        setupRangedDecimalPreference(pfPosHisValid, 1.0, 3650.0, "1 ~ 3650");

        // 设置版本号
        String verName;
        verName = GoUtils.getVersionName(FragmentSettings.this.getContext());
        Preference pfVersion = findPreference("setting_version");
        if (pfVersion != null) {
            pfVersion.setSummary(verName);
        }
    }
}