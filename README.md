# TVLauncherDemo

面向 Android TV / 投影设备的轻量启动器 Demo:4 张品牌卡 + 5 张功能卡的横屏首页,焦点导航、应用列表与启动、防连击保护一应俱全。

## 效果演示

### 静态预览

![首页效果](images/效果.png)

### 动态演示

<video src="images/video/演示视频.mp4" controls width="100%"></video>

> 建议在仓库根目录用 IDE 预览,`images/video/演示视频.mp4` 与 `images/效果.png` 已纳入版本库。

## 功能需求

### 首页

| 项 | 说明 |
|---|---|
| 布局 | 4 张品牌卡 + 5 张功能卡(2 行,9 焦点) |
| 倒影 | 仅品牌卡显示:垂直翻转 + 向下渐隐 + 轻微水波;功能卡无倒影 |
| 焦点态 | 卡片缩放 1.08× + 双层焦点框,焦点框不进入倒影区 |
| 自适应 | 1280×720 参考视口等比缩放,720P / 1080P TV 保持同一构图 |
| 状态栏 | 深蓝背景、实时英文日期/时间、静态 USB/Wi-Fi 图标 |

### 遥控器按键

| 按键 | 行为 |
|---|---|
| 方向键 | 在首页两行卡片或应用网格间移动焦点 |
| MENU | 在首页任意焦点位置进入应用列表 |
| 确认键(DPAD Center / Enter) | My Apps 进入应用列表;列表中启动当前应用 |
| 返回键 | 从应用列表返回首页并恢复离开前的焦点 |

### 应用列表

- 合并查询 `MAIN + LAUNCHER` 与 `MAIN + LEANBACK_LAUNCHER` 的可启动应用
- 6 列紧凑网格,异步加载 + 空列表提示
- 启动失败(找不到 / 权限 / 运行时异常)统一 Toast 提示
- 600ms 时间窗防长按/连击重复打开

## 开发方式

### 开发流程:倒影的完整复刻

倒影是本 Demo 难度最高的部分,我的实现路径是「**原型图参考 → 技术调研 → 提示词驱动实现 → 迭代校验**」。

**1. 原型图参考**

先用 ChatGPT 生成多版首页仿真图,挑出最贴近目标的一版作为视觉锚点(分辨率 1280×720,4 张品牌卡 + 5 张功能卡 + 完整水波倒影),后续所有实现细节都围绕这张图对齐。

**2. 技术调研**

检索三类参考资料,综合出可在 Android 平台落地的方案:

| 来源 | 借鉴点 |
|---|---|
| NVIDIA 水面模拟 | 分层采样 + 屏幕空间扰动 → 拆解为「条带切片 + 双正弦相位合成」 |
| Microsoft 平面反射矩阵 | 离屏渲染反射目标 → 映射为「离屏 bitmap 捕获 + 垂直翻转矩阵」 |
| AOSP 官方文档(Launcher / RenderNode / RenderEffect) | 确认 `setRenderEffect(createBlurEffect)`、`ColorMatrix` 降饱和、`PorterDuff.DST_IN` mask 在原生 View 体系中的可用边界 |

**3. 提示词驱动实现**

把调研结论整理成结构化提示词,标注复现细节后落到代码:

- 离屏捕获源 View 内容 → `Canvas.scale(1f, -1f)` 垂直翻转
- `ColorMatrix`:饱和度 0.76 + 亮度 0.89 营造"水底压暗"质感
- SDK 31+ `RenderEffect.createBlurEffect(3, 0.5, CLAMP)` 模糊;旧版本用三趟错位 `drawBitmap` 兜底
- 双正弦合成水平偏移:`sin(y·0.12 + φ)·0.8 + sin(y·0.035 − φ·0.6)·0.4`
- 条带采样(上 1px / 下 2px)+ DST_IN 垂直渐隐 mask(0xB8 → 0x00)
- 仅 `HomeCardTier.BRAND` 显示,`FOCUS` 时才启动 `ValueAnimator`
- host `onResume` / `onPause` 控制 bitmap 与波形动画的释放,避免泄漏

**4. 迭代校验**

每版都用 `adb screencap` 在 720P / 1080P 两种 TV 密度下截屏,与原型图逐像素比对;偏差大的参数(正弦振幅、条带密度、Alpha 梯度)反向修正常量,直到与参考图一致。

---

### 技术栈

Kotlin · Android Views · AppCompat · Material Components · RecyclerView  
Gradle Wrapper · AGP 9.2.1 · JDK 21 · minSdk 24 / targetSdk 36 / compileSdk 36.1

### 模块划分

```
app/src/main/java/com/example/tvlauncherdemo/
├── MainActivity.kt              # 首页装配与按键派发
├── home/                        # 首页视觉与焦点
│   ├── ReflectiveCardView.kt    # 自定义卡片(渐变背景 + 焦点缩放)
│   ├── WaterReflectionView.kt   # 水波倒影(ColorMatrix + BlurRenderEffect + 条带扭曲)
│   ├── WaterReflectionGeometry.kt
│   ├── ReferenceLayoutSpec.kt   # 1280×720 参考视口常量
│   ├── ReferenceScaleLayout.kt  # 等比缩放容器
│   └── HomeFocusGraph.kt        # 9 卡片 × 4 方向 = 36 条跳转表
├── apps/                        # 应用网格与查询
│   ├── AppListActivity.kt       # 6 列 GridLayoutManager + 异步加载
│   ├── InstalledAppRepository.kt
│   ├── LauncherQueryPolicy.kt
│   ├── AppOrdering.kt / AppDescriptor.kt / InstalledApp.kt / AppListAdapter.kt
├── input/                       # 遥控器按键策略
│   ├── HomeInputPolicy.kt       # MENU 键开应用列表
│   ├── ConfirmKeyPolicy.kt      # DPAD Center / Enter
│   └── RepeatActionGuard.kt     # 600ms 时间窗防连击
└── status/                      # 顶部状态栏
    ├── LauncherStatusView.kt
    └── StatusDateTimeFormatter.kt
```

### 设计原则

- **关注点分离**:几何算法(`WaterReflectionGeometry`)、策略(`HomeInputPolicy`、`LauncherQueryPolicy`)、渲染(`WaterReflectionView`)与装配(`MainActivity`)各自独立,便于单测
- **可测试性**:纯函数/策略对象优先,UI 与逻辑解耦
- **参考视觉优先**:`ReferenceLayoutSpec` 给出 1280×720 标定常量,`ReferenceScaleLayout` 保证任意密度同构图

### 构建与测试

```powershell
./gradlew.bat --no-configuration-cache :app:clean :app:assembleDebug
./gradlew.bat --no-configuration-cache :app:testDebugUnitTest --rerun-tasks
```

产物:
- APK:`app/build/outputs/apk/debug/app-debug.apk`
- 单元测试报告:`app/build/reports/tests/testDebugUnitTest/index.html`

### 安装与启动

```powershell
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.example.tvlauncherdemo/.MainActivity
```

## 验收清单

- [ ] 首页横屏显示 4+5 张卡片,四张品牌卡完整倒影与焦点态可见
- [ ] 倒影垂直翻转、向下渐隐、有轻微水波;焦点框不进入倒影区
- [ ] 品牌卡倒影不与下方五张功能卡相交
- [ ] 方向键按预期在两行卡片间移动,边界焦点稳定
- [ ] 首页任意焦点按 MENU 进入应用列表;My Apps 确认键也可进入
- [ ] 应用列表能加载并以 6 列网格展示
- [ ] 列表项按确认键启动对应应用,失败有 Toast 提示
- [ ] 从应用列表返回首页后,离开前的卡片重新获得焦点
- [ ] 连续或长按入口键不会重复打开页面或应用

## 非目标与已知限制

本项目不是可设置为系统默认的 Launcher,不实现系统设置、信号源、投屏等系统功能,也不包含视频播放能力。顶部时间与日期为实时数据;USB 和 Wi-Fi 图标仅用于视觉展示,未读取设备硬件状态。

不同厂商设备在可查询应用、图标、焦点行为、按键映射、应用启动权限和系统返回栈方面可能存在差异,最终效果需在目标设备上验收。