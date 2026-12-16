# 更新日志

本项目的版本号遵循 `versionCode` 递增 + `versionName` 语义化版本；每个发布提交打 `vX.Y.Z` 注释标签。

## v1.1.0

版本管理：`versionCode 110` / `versionName 1.1.0`（基线 `v1.0.0` 为 `versionCode 100`）。

### 功能修复

- 统一百度地图 API Key 存储键（`baidu_map_prefs/api_key`）；首次保存 Key 后真正初始化地图 SDK 再刷新界面，不再只 `recreate()`；反查地址与主流程共用同一 Key。
- 首启配置弹窗展示的 SHA1 改为运行时读取当前安装包签名，不再硬编码。
- 日程提醒改为按周真正重复：触发后自动重排下一次，设备重启后由 `BootReceiver` 恢复；不再因缺少精确闹钟权限在 Android 12+ 崩溃（无权限时自动退化为非精确闹钟）。
- 修复日程提醒对话框标题错误、校验失败仍关闭对话框的问题。
- 地点管理新增坐标输入（BD09，可选），"常用地点" 一键跳转可用。
- 删除地点前先取消对应上下班闹钟；取消逻辑覆盖已禁用地点；多地点/日程通知使用独立通知 ID，不再互相覆盖。
- 模拟定位服务：运行状态与最后坐标持久化，进程被系统重建后恢复上次位置而非默认坐标；Activity 销毁仅解绑不停止前台服务，重建后自动恢复按钮状态并重连；绑定完成前的目标位置先暂存后补发。
- 模拟注入循环改用延时消息替代 `Thread.sleep` 阻塞 HandlerThread；兼容处理测试 Provider 开关与移除。
- 修复随机偏移的经度余弦修正、经纬度设置项标签互换、单位/校验范围不一致；设置页"关闭日志"开关立即生效。
- 修复历史记录有效期偏好读取键不一致的问题，并校验 1~3650 天范围。
- 修复地图 Key 弹窗配置后 `finish()` 仍继续初始化的流程问题。

### 数据与稳定性

- 修复 `DataBaseWorkplace` 通过 try-with-resources 关闭共享数据库连接、导致同连接 Cursor 失效的问题；三个数据库 `onUpgrade` 不再直接删表丢数据。
- 历史/搜索去重写入改为事务保护；历史反查地址回调改用 `LocationRepository`，不再在 OkHttp 后台线程使用 Activity 持有的数据库与可变字段，并修复 JSON 异常分支名称被覆盖、响应体未关闭等问题。
- 修复搜索历史、定位历史等 Cursor 在异常路径泄漏；历史页搜索支持索引 0 匹配与忽略大小写，移除逐键 Toast。
- `WelcomeActivity` 去除静态共享状态、修复协议取消勾选未落盘、离线无法进入应用、外链文案索引越界风险等问题。
- `JoyStick` 合并三份重复构造器，回调前判空；`ShareUtils` 修正文本分享 MIME 并校验分享文件存在。

### 构建、发布与权限

- Release 签名支持从 `local.properties` 读取 `KEYSTORE_FILE/KEYSTORE_PASSWORD/KEY_ALIAS/KEY_PASSWORD`；未配置时回退 debug 签名并输出警告，README 与实际行为一致。
- Gradle wrapper 恢复官方下载地址，移除本机绝对路径依赖；`compileSdk` 升至 35，`targetSdk` 升至 34。
- 移除失效的在线更新死代码及相关权限；清理 Manifest 中无用/不存在/过度权限（`READ_PHONE_STATE`、`CHANGE_WIFI_STATE`、`WRITE_SETTINGS`、`READ_EXTERNAL_STORAGE`、`REQUEST_INSTALL_PACKAGES`、`ACCESS_MOCK_LOCATION` 等），移除 `<application>` 上无效的 `launchMode`，增加 `allowBackup="false"`。
- FileProvider 仅暴露日志目录，删除重复/过宽的路径声明。
- 清理未使用的更新菜单项；单元测试弱断言改为 `assertTrue`；更新 README 与使用说明。

## v1.0.0

- 初始基线（标签 `v1.0.0`）：地图定位、摇杆移动、历史记录、地点管理、签到提醒、首次启动 Key 配置。
