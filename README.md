# 打卡助手 (Daka Assistant)

基于 [GoGoGo](https://github.com/zcshou/GoGoGo) 二次开发的 Android 虚拟定位工具，
新增地点管理、日程提醒、代码混淆等优化。

## 功能

- **地图定位** — 百度地图，点击/搜索/坐标输入多模式定位
- **模拟移动** — 摇杆控制，步行/跑步/自行车多档速度
- **地点管理** — 收藏常用地点（支持填写坐标），一键跳转
- **日程提醒** — 按周重复的定时打卡提醒；地点上下班提醒，支持工作日模式
- **历史记录** — 自动保存定位历史，支持搜索

## 原作者

本应用基于 [GoGoGo](https://github.com/zcshou/GoGoGo) 开源项目修改和扩展，
感谢原作者的贡献。原始项目地址：
- GitHub: https://github.com/zcshou/GoGoGo

## 快速开始

1. 编译 APK：`./gradlew assembleRelease`
2. 安装到 Android 设备（系统 ≥ 8.1，arm64-v8a）
3. 首次进入应用，**手动填写百度地图 API Key**
4. 开启「开发者选项 → 选择模拟位置信息应用 → 打卡助手」
5. 授予定位权限和悬浮窗权限

## 百度地图 Key 配置

本应用基于百度地图 SDK，你需要自己申请 Key：

1. 前往 [百度地图开放平台](https://lbsyun.baidu.com/) 注册并创建应用
2. 选择 **Android SDK** 类型
3. 填写 **包名** 和 **SHA1 签名指纹**（首次启动弹窗会显示当前安装包的实际包名与 SHA1，可点击复制）

### 当前应用的包名和签名

| 配置项 | 当前值 |
|--------|--------|
| **包名** | `com.daka.assistant` |
| **签名文件** | 编译时使用的 `.jks` 签名文件（由你自己生成）；未配置时 release 回退为 debug 签名 |
| **SHA1 指纹** | 应用内运行时读取当前安装包证书显示 |

### 获取 SHA1 方法

用你的签名文件：
```bash
keytool -list -v -keystore your_keystore.jks -alias your_alias
```

或安装 APK 后用：
```bash
keytool -printcert -jarfile app/build/outputs/apk/release/Daka_1.1.0_release.apk
```

然后登录百度地图开放平台 → 应用管理 → 在安全码中输入 `你的SHA1;com.daka.assistant`。

## 使用说明

首次打开打卡助手 → 弹出对话框输入百度地图 API Key（同时显示包名与当前签名 SHA1）→ 确定后应用会初始化地图 SDK 并刷新界面。若 SDK 初始化失败，请检查 Key 与安全码是否匹配后重启应用。

详细使用说明见 [docs/使用说明.md](docs/使用说明.md)

## 构建

```bash
# 需要 Android SDK（compileSdk 35）+ JDK 17+；Gradle Wrapper 会下载 Gradle 8.13
# 配置 local.properties（见下方说明）
./gradlew assembleRelease
# 输出: app/build/outputs/apk/release/Daka_1.1.0_release.apk
```

### local.properties 配置

复制以下模板，修改自己的 SDK 与签名信息（**不要提交到 git**）：

```properties
sdk.dir=/Users/你的用户名/Library/Android/sdk

# 签名配置（release 使用；不配置时会回退为 debug 签名并打印警告）
KEYSTORE_FILE=../keystore/your_keystore.jks
KEYSTORE_PASSWORD=你的签名密码
KEY_ALIAS=你的别名
KEY_PASSWORD=你的别名密码
```

## 版本管理

- 发布版本以注释标签标记：`v1.0.0`（整改基线）、`v1.1.0`（当前版本）
- 版本元数据位于 `app/build.gradle` 的 `versionCode` / `versionName`，变更记录见 [CHANGELOG.md](CHANGELOG.md)
- 开发流程：从 `main` 拉取 `fix/*` 或 `feat/*` 分支，按单一主题提交，验证通过后合并并打版本标签

## 技术栈

- Java + Android SDK 35（targetSdk 34）
- 百度地图 SDK 7.x
- GoGoGo 开源项目二次开发
- R8 代码混淆；`Obs` 提供轻量字符串混淆（Base64+XOR，仅用于降低明文检索，不构成加密安全）
- JUnit 4 单元测试（`./gradlew testDebugUnitTest`）

## 免责声明

本软件专为学习 Android 开发使用，应用不会主动收集或上传个人数据；地图展示与可选的反向地理编码会向百度地图服务发送位置相关请求。严禁用于违规用途。
