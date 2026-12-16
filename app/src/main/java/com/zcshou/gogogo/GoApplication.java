package com.zcshou.gogogo;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import com.baidu.location.LocationClient;
import com.baidu.mapapi.CoordType;
import com.baidu.mapapi.SDKInitializer;

import com.elvishew.xlog.LogConfiguration;
import com.elvishew.xlog.LogLevel;
import com.elvishew.xlog.XLog;
import com.zcshou.utils.Obs;
import com.elvishew.xlog.printer.ConsolePrinter;
import com.elvishew.xlog.printer.Printer;
import com.elvishew.xlog.printer.file.FilePrinter;
import com.elvishew.xlog.printer.file.backup.NeverBackupStrategy;
import com.elvishew.xlog.printer.file.clean.FileLastModifiedCleanStrategy;
import com.elvishew.xlog.printer.file.naming.ChangelessFileNameGenerator;

import java.io.File;

public class GoApplication extends Application {
    public static final String APP_NAME = Obs.tag();
    public static final String LOG_FILE_NAME = Obs.logFile();

    /** 百度地图 API Key 唯一存储位置 */
    public static final String PREFS_BAIDU = "baidu_map_prefs";
    public static final String KEY_BAIDU_API = "api_key";
    /** 设置页"关闭日志"开关 */
    public static final String KEY_LOG_OFF = "setting_log_off";

    private static final long MAX_TIME = 1000 * 60 * 60 * 24 * 3; // 3 days
    private static boolean sBaiduSdkReady = false;

    public static boolean isBaiduSdkReady() {
        return sBaiduSdkReady;
    }

    public static String getBaiduApiKey(Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_BAIDU, Context.MODE_PRIVATE);
        return prefs.getString(KEY_BAIDU_API, "");
    }

    /**
     * 初始化百度地图 SDK。
     * 应用启动时 Key 为空会跳过真正初始化；用户首次在弹窗保存 Key 后再调用本方法完成初始化，
     * 避免仅 recreate Activity 而不重新初始化 SDK 的问题。
     */
    public static synchronized boolean initBaiduSdk(Context context) {
        if (sBaiduSdkReady) {
            return true;
        }
        String apiKey = getBaiduApiKey(context);
        if (apiKey.isEmpty()) {
            return false;
        }
        try {
            Context app = context.getApplicationContext();
            // 百度地图 7.5 开始，要求必须同意隐私政策，默认为false
            SDKInitializer.setAgreePrivacy(app, true);
            // 百度定位 7.5 开始，要求必须同意隐私政策，定位需要单独设置
            LocationClient.setAgreePrivacy(true);
            SDKInitializer.setApiKey(apiKey);
            // 在使用 SDK 各组间之前初始化 context 信息，传入 ApplicationContext
            SDKInitializer.initialize(app);
            SDKInitializer.setCoordType(CoordType.BD09LL);
            sBaiduSdkReady = true;
            return true;
        } catch (Exception e) {
            sBaiduSdkReady = false;
            XLog.e(Obs.tag(), Obs.baiduMapInitFail() + " - " + e.getMessage());
            return false;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();

        // 新进程启动时服务尚未运行，清理可能残留的运行标记，避免误绑定并拉起已停止的服务
        PreferenceManager.getDefaultSharedPreferences(this)
                .edit()
                .putBoolean("mock_service_running", false)
                .apply();

        boolean logOff = PreferenceManager.getDefaultSharedPreferences(this)
                .getBoolean(KEY_LOG_OFF, false);
        initXlog(logOff);

        initBaiduSdk(this);
    }

    /**
     * 设置页切换"关闭日志"后立即生效：关闭时停止所有输出并释放文件写入器。
     */
    public static void refreshLogging(Context context) {
        Context app = context.getApplicationContext();
        boolean logOff = PreferenceManager.getDefaultSharedPreferences(app)
                .getBoolean(KEY_LOG_OFF, false);
        if (app instanceof GoApplication) {
            ((GoApplication) app).initXlog(logOff);
        }
    }

    /**
     * Initialize XLog.
     */
    private void initXlog(boolean logOff) {
        if (logOff) {
            LogConfiguration config = new LogConfiguration.Builder()
                    .logLevel(LogLevel.NONE)
                    .build();
            XLog.init(config);
            return;
        }

        File logPath = getExternalFilesDir("Logs");
        if (logPath != null) {
            LogConfiguration config = new LogConfiguration.Builder()
                    .logLevel(LogLevel.ALL)
                    .tag(APP_NAME)                                         // 指定 TAG，默认为 "X-LOG"
                    .enableThreadInfo()                                    // 允许打印线程信息，默认禁止
                    .enableStackTrace(2)                                   // 允许打印深度为 2 的调用栈信息，默认禁止
                    .enableBorder()                                        // 允许打印日志边框，默认禁止
                    .build();

            Printer consolePrinter = new ConsolePrinter();                  // 通过 System.out 打印日志到控制台的打印器
            Printer filePrinter = new FilePrinter                           // 打印日志到文件的打印器
                    .Builder(logPath.getPath())                             // 指定保存日志文件的路径
                    .fileNameGenerator(new ChangelessFileNameGenerator(LOG_FILE_NAME))         // 指定日志文件名生成器，默认为 ChangelessFileNameGenerator("log")
                    .backupStrategy(new NeverBackupStrategy())              // 指定日志文件备份策略，默认为 FileSizeBackupStrategy(1024 * 1024)
                    .cleanStrategy(new FileLastModifiedCleanStrategy(MAX_TIME))     // 指定日志文件清除策略，默认为 NeverCleanStrategy()
                    .build();
            XLog.init(config, consolePrinter, filePrinter);
        }
    }
}
