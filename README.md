# TVLauncherDemo

一个面向 Android TV / 投影设备的轻量启动器界面 Demo，用于验证遥控器焦点导航、应用浏览与启动流程。

## 已实现功能

- 4+5 两行首页卡片布局：四张品牌卡使用底部透视采样、连续波移、真实模糊和渐隐模拟水中倒影；结果预生成并缓存，五张功能卡不显示倒影。
- 深蓝投影设备风格背景、实时英文日期/时间，以及静态 USB/Wi-Fi 状态图标。
- 首页任意卡片获得焦点后，按确认键均进入应用列表。
- 查询系统中具有 `MAIN` + `LAUNCHER` 入口的可启动应用。
- 以 6 列紧凑网格浏览应用，支持焦点移动、确认启动和空列表提示。
- 从应用列表返回首页时，恢复离开前的首页卡片焦点。
- 对确认键做重复触发保护，避免长按或连击造成重复打开。

## 技术栈与环境

- Kotlin、Android Views、AppCompat、Material Components、RecyclerView
- Gradle Wrapper、Android Gradle Plugin 9.2.1
- JDK 21
- Android SDK（`compileSdk` 36.1、`targetSdk` 36、`minSdk` 24）

请确保 JDK 21 和 Android SDK 已安装，并通过标准的 `JAVA_HOME`、`ANDROID_HOME` 或项目本地 SDK 配置让 Gradle 可找到它们。

## 构建与测试

在项目根目录先清理并构建 Debug APK，再运行单元测试：

```powershell
./gradlew.bat --no-configuration-cache :app:clean :app:assembleDebug
./gradlew.bat --no-configuration-cache :app:testDebugUnitTest --rerun-tasks
```

该顺序可确保构建产物和测试报告在两条命令完成后同时保留。

单元测试报告位于：

```text
app/build/reports/tests/testDebugUnitTest/index.html
```

Debug APK 位于：

```text
app/build/outputs/apk/debug/app-debug.apk
```

## 安装与启动

连接并授权 Android TV、投影设备或模拟器后执行：

```powershell
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.example.tvlauncherdemo/.MainActivity
```

## 遥控器按键

- 方向键：在首页卡片或应用网格中移动焦点。
- 确认键：支持 DPAD Center、Enter 和数字键盘 Enter；首页进入应用列表，列表中启动当前应用。
- 返回键：从应用列表返回首页，并恢复最近的首页焦点；后续行为遵循系统返回栈。

## 验收清单

- [ ] 首页横屏显示 4+5 张卡片，四张品牌卡倒影和焦点态可见。
- [ ] 品牌卡倒影限制在独立细带内，不与下方五张功能卡相交。
- [ ] 方向键能按预期在两行卡片间移动，边界焦点稳定。
- [ ] 任意首页卡片按确认键均进入应用列表。
- [ ] 应用列表能完成加载，并以 6 列网格展示设备上的可启动应用。
- [ ] 在应用项上按确认键可启动对应应用。
- [ ] 从应用列表返回首页后，离开前的卡片重新获得焦点。
- [ ] 连续或长按确认键不会重复打开页面或应用。

## 非目标与已知限制

本项目不是可设置为系统默认的 Launcher，不实现系统设置、信号源、投屏等系统功能，也不包含视频播放能力。顶部时间与日期为实时数据；USB 和 Wi-Fi 图标仅用于视觉展示，不读取设备硬件状态。

不同厂商设备在可查询应用、图标、焦点行为、按键映射、应用启动权限和系统返回栈方面可能存在差异，最终效果需在目标设备上验收。
