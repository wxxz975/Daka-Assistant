package com.zcshou.utils;

import java.util.Base64;

/**
 * 字符串混淆工具（仿 skCrypter 思路）。
 * 源码中只存储 Base64 编码后的 XOR 密文，运行时解码还原。
 * 仅用于降低明文字符串可直接检索的概率，属于轻量混淆，不构成安全加密。
 *
 * 加密：每个字节 XOR 0x5A 后 Base64 编码
 * 解密：Base64 解码后每个字节 XOR 0x5A 还原
 *
 * 添加新字符串：
 * python3 -c "import base64; s='你的字符串'; k=0x5A; print(base64.b64encode(bytes([c^k for c in s.encode('utf-8')])).decode())"
 */
public final class Obs {
    private static final int K = 0x5A;

    private Obs() {}

    private static String d(String enc) {
        try {
            byte[] raw = Base64.getDecoder().decode(enc);
            byte[] out = new byte[raw.length];
            for (int i = 0; i < raw.length; i++) {
                out[i] = (byte) (raw[i] ^ K);
            }
            return new String(out, "UTF-8");
        } catch (Exception e) {
            return enc;
        }
    }

    // ========== 应用内部标识 ==========

    /** "NavHelper" — 日志TAG / APP_NAME */
    public static String tag()              { return d("FDssEj82Kj8o"); }

    /** "NavHelper: " — XLog tag 前缀 */
    public static String logPfx()           { return d("FDssEj82Kj8oYHo="); }

    /** "NavHelperWorker" — Handler线程名 */
    public static String worker()           { return d("FDssEj82Kj8oDTUoMT8o"); }

    /** "NavOverlayShow" — 广播Action */
    public static String overlayShow()      { return d("FDssFSw/KDY7IwkyNS0="); }

    /** "NavOverlayHide" — 广播Action */
    public static String overlayHide()      { return d("FDssFSw/KDY7IxIzPj8="); }

    /** "NavNote" — 广播Action */
    public static String note()             { return d("FDssFDUuPw=="); }

    /** "nav_trace.log" — 日志文件名 */
    public static String logFile()          { return d("NDssBS4oOzk/dDY1PQ=="); }

    // ========== 用户可见提示文本 ==========

    /** "位置服务已启动" */
    public static String svcStarted()       { return d("vufXvef0vMbXv9D7v+3ov8r1v9Dy"); }

    /** "位置服务已终止" */
    public static String svcStopped()       { return d("vufXvef0vMbXv9D7v+3oveHSvPf4"); }

    /** "位置辅助权限" */
    public static String permMock()         { return d("vufXvef0suTfv9DzvMfZs8PK"); }

    /** "导航辅助服务运行中" */
    public static String svcRunning()       { return d("v/XmstLwsuTfv9DzvMbXv9D7suXKsvvWvuL3"); }

    /** "地点管理" */
    public static String placeMgr()         { return d("v8bqvdjjvfT7vcrc"); }

    /** "启用位置辅助" */
    public static String enableMock()       { return d("v8r1vc7yvufXvef0suTfv9Dz"); }

    /** "定位服务的稳定性" */
    public static String svcStability()     { return d("v/TAvufXvMbXv9D7vcDevfLpv/TAvNr9"); }

    /** "位置辅助可用" */
    public static String mockAvailable()    { return d("vufXvef0suTfv9Dzv9X1vc7y"); }

    /** "地图服务初始化失败" */
    public static String mapInitFail()      { return d("v8bqv8HkvMbXv9D7v9LHv/3Rv9bMv/7rsu7/"); }

    /** "地图服务初始化失败，请检查网络或重新安装应用" */
    public static String mapInitFailFull()  { return d("v8bqv8HkvMbXv9D7v9LHv/3Rv9bMv/7rsu7/tebWsvXtvPnavMX/vefLveHGvNLMs93XvMzqv/TTsvnfv+DOvc7y"); }

    /** "无悬浮窗权限" */
    public static String noOverlayPerm()    { return d("vM36vNj2vO/0vfDNvMfZs8PK"); }

    /** "无位置辅助权限" */
    public static String noMockPerm()       { return d("vM36vufXvef0suTfv9DzvMfZs8PK"); }

    /** "工作提醒" */
    public static String channelName()      { return d("v+3/vufGvNXKs9zI"); }

    /** "上班" */
    public static String checkInPfx()       { return d("vuLQvdX3"); }

    /** "下班" */
    public static String checkOutPfx()      { return d("vuLRvdX3"); }

    /** "签到！" */
    public static String signIn()           { return d("vffkv9Lqtebb"); }

    /** "百度地图SDK初始化失败" */
    public static String baiduMapInitFail() { return d("vcPkv+D8v8bqv8HkCR4Rv9LHv/3Rv9bMv/7rsu7/"); }

    /** "更新检查已禁用" */
    public static String updateDisabled()   { return d("vMHuvMzqvPnavMX/v+3ovfzbvc7y"); }

    /** "确认删除该地点及其提醒？" */
    public static String confirmDelete()    { return d("vfv0svT+v9L6s8P+svX/v8bqvdjjv9XQv9/svNXKs9zItebF"); }

    /** "编辑地点" */
    public static String editPlace()        { return d("vebMsuTLv8bqvdjj"); }

    /** "新增地点" */
    public static String newPlace()         { return d("vMzqv/jEv8bqvdjj"); }

    /** "上班签到: " */
    public static String checkInLabel()     { return d("vuLQvdX3vffkv9LqYHo="); }

    /** "下班签到: " */
    public static String checkOutLabel()    { return d("vuLRvdX3vffkv9LqYHo="); }

    /** "⏰ 上班提醒" 通知标题 */
    public static String notifWorkCheckIn()  { return d("uNXqery2xslD9d/WyPPY"); }

    /** "⏰ 下班提醒" 通知标题 */
    public static String notifWorkCheckOut() { return d("uNXqer7i0b3VyPPY"); }

    /** "启用悬浮窗" */
    public static String enableFloatWin()   { return d("v8r1vc7yvNj2vO/0vfDN"); }

    /** "启用定位服务" */
    public static String enableLocate()     { return d("v8r1vc7yv/TAvufXvMbXv9D7"); }

    /** "是否开启GPS定位服务？" */
    public static String confirmGps()       { return d("vML1v8r8v+bav8r1HQoJv/TAvufXvMbXv9D7tebF"); }

    /** "开启WIFI后(即使没有连接热点)将导致..." */
    public static String wifiWarn()         { return d("v+bav8r1DRMcE7/K1HK/1+m+5+W86Pu8xtOy5cS81P+92fe92ONzv+rcv/Xmst3uv/TAvufXs83wv8HEvcbFv/TEvufXvef0udrYv+HgsvT0v9/ps833DRMcE7Xm1r7n5b3O8r394b/Q8rzv27Pd1bLlwbL71rzi4rzS1Xs="); }

    /** "请在开发者选项→选择模拟位置信息应用中选中本应用" */
    public static String mockAppGuide()     { return d("svXtv8byv+bav9XLstrfs9rTs/vjuNzIs9rTvNHzvPL7vNHFvufXvef0vuX7vNv1v+DOvc7yvuL3s9rTvuL3vMb2v+DOvc7y"); }

    /** "已传送到新位置" */
    public static String posUpdated()       { return d("v+3ovub6s9rbv9LqvMzqvufXvef0"); }

    /** "已定位到: " */
    public static String locatedTo()        { return d("v+3ov/TAvufXv9LqYHo="); }

    /** "暂无地点" */
    public static String noPlace()          { return d("vMDYvM36v8bqvdjj"); }

    /** "该地点暂无坐标" */
    public static String noCoord()          { return d("svX/v8bqvdjjvMDYvM36v8fKvPrd"); }

    /** "读取地点失败" */
    public static String readFavFail()      { return d("svXhv9XMv8bqvdjjv/7rsu7/"); }

    /** "请至少选择一天" */
    public static String pickOneDay()       { return d("svXtst3pv+rLs9rTvNHzvuLav/7z"); }

    /** "已取消每日提醒" */
    public static String cancelRemind()     { return d("v+3ov9XMvOzSvPXVvM3/vNXKs9zI"); }

    /** "请在「地点管理」中添加" */
    public static String addPlaceGuide()    { return d("svXtv8byudrWv8bqvdjjvfT7vcrcudrXvuL3vO3hv9D6"); }

    /** "请先在地图中选取" */
    public static String pickOnMap()        { return d("svXtv9/Sv8byv8bqv8HkvuL3s9rTv9XM"); }
}