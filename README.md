# 打卡助手 (Daka Assistant)

Android 虚拟定位工具，支持地图定位、模拟移动、地点管理、日程提醒。

## 功能

- **地图定位** — 百度地图，点击/搜索/坐标输入多模式定位
- **模拟移动** — 摇杆控制，步行/跑步/自行车多档速度
- **地点管理** — 收藏常用地点，一键跳转
- **日程提醒** — 每日定时打卡提醒，支持工作日模式
- **历史记录** — 自动保存定位历史，支持搜索

## 快速开始

1. 编译 APK：`./gradlew assembleRelease`
2. 安装到 Android 设备（系统 ≥ 7.0，arm64-v8a）
3. 开启「开发者选项 → 选择模拟位置信息应用 → 打卡助手」
4. 授予定位权限和悬浮窗权限

## 使用文档

详细使用说明见 [docs/使用说明.md](docs/使用说明.md)

## 配套工具

`assets/dingding.apk` 是经过验证可配合本应用正常使用的钉钉版本。

## 构建

```bash
# 需要 Android SDK + NDK 26+
# 配置 local.properties 中的签名信息和百度地图 API Key
./gradlew assembleRelease
# 输出: app/build/outputs/apk/release/Daka_x.x.x_release.apk
```

## 技术栈

- Java + Android SDK 32
- 百度地图 SDK 7.x
- XLog 日志框架
- R8 代码混淆

## 免责声明

本软件专为学习 Android 开发使用，不会收集任何用户数据。严禁用于违规用途。
