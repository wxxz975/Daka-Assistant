package com.zcshou.gogogo;

import android.os.Bundle;
import android.text.InputType;

import androidx.preference.EditTextPreference;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SwitchPreferenceCompat;

import com.baidu.mapapi.SDKInitializer;
import com.elvishew.xlog.XLog;
import com.zcshou.utils.GoUtils;

import java.util.Objects;

public class FragmentSettings extends PreferenceFragmentCompat {

    /**
     * 基础设置：只检查非空。
     */
    private void setupDecimalEditTextPreference(EditTextPreference preference) {
        setupRangedDecimalPreference(preference, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, null);
    }

    /**
     * 带范围校验的 EditTextPreference。
     * @param min       最小允许値（含）
     * @param max       最大允许値（含）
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
                            ? "请输入 " + rangeHint + " 范围内的値"
                            : "输入値超出允许范围";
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

        // 纬度随机偏移 0 ~ 0.01°（归一度约 111m）
        EditTextPreference pfLatOffset = findPreference("setting_lat_max_offset");
        setupRangedDecimalPreference(pfLatOffset, 0.0, 0.01, "0 ~ 0.01");

        // 经度随机偏移 0 ~ 0.01°
        EditTextPreference pfLonOffset = findPreference("setting_lon_max_offset");
        setupRangedDecimalPreference(pfLonOffset, 0.0, 0.01, "0 ~ 0.01");

        SwitchPreferenceCompat pLog = findPreference("setting_log_off");
        if (pLog != null) {
            pLog.setOnPreferenceChangeListener((preference, newValue) -> {
                if(((SwitchPreferenceCompat) preference).isChecked() != (Boolean) newValue) {
                    XLog.d(preference.getKey() + newValue);

                    if (Boolean.parseBoolean(newValue.toString())) {
                        XLog.d("on");
                    } else {
                        XLog.d("off");
                    }
                    return true;
                } else {
                    return false;
                }
            });
        }

        EditTextPreference pfPosHisValid = findPreference("setting_history_expiration");
        setupDecimalEditTextPreference(pfPosHisValid);

        // 设置版本号
        String verName;
        verName = GoUtils.getVersionName(FragmentSettings.this.getContext());
        Preference pfVersion = findPreference("setting_version");
        if (pfVersion != null) {
            pfVersion.setSummary(verName);
        }
    }
}