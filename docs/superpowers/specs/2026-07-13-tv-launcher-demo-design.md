# Android TV Launcher Demo 设计规格

## 1. 目标

实现一个可独立构建和运行的 Android TV 风格横屏 Demo。核心验收目标是：首页卡片具有清晰可见的倒影，并且焦点位于任意首页卡片时，按遥控器确认键都能进入全部可启动应用列表。应用列表中的应用可以通过确认键实际启动。

本项目是初筛 Demo，不实现默认 Launcher、开机启动、系统签名、厂商投影功能或像素级复刻。

## 2. 已确认范围

### 2.1 首页

- 使用 Android XML Views 实现横屏页面。
- 蓝色背景，两行固定卡片：第一行 4 张大卡片，第二行 5 张小卡片。
- 第一张卡片在页面启动时自动获得焦点。
- 支持遥控器上、下、左、右方向键移动焦点。
- 边界焦点不循环；继续向边界外移动时，焦点保持不变。
- 焦点态使用白色描边、约 1.06 倍缩放和轻微层级抬升。
- 每张卡片下方显示与卡片对应的倒影。
- 首页任意卡片按 `DPAD_CENTER`、`ENTER` 或 `NUMPAD_ENTER` 都进入应用列表。
- 首页卡片本身不启动对应品牌应用。
- 从应用列表返回首页时恢复离开前的焦点。

### 2.2 卡片倒影

- 使用复用的 `ReflectiveCardView` 统一实现卡片和倒影。
- 倒影是卡片内容的缩短副本，设置垂直翻转和低透明度。
- 倒影上叠加向页面背景色渐隐的遮罩。
- 倒影不需要模糊、Shader 或真实光学模拟。
- 焦点切换时倒影保持可见，不应出现明显错位或裁剪。

### 2.3 全部应用列表

- 使用 `AppListActivity` 和 `RecyclerView` 网格展示。
- 通过 `ACTION_MAIN` 与 `CATEGORY_LAUNCHER` 查询具有启动入口的应用。
- Manifest 使用对应的 `<queries>` 声明，不申请 `QUERY_ALL_PACKAGES`。
- 每个应用项展示图标和名称，并具有清晰焦点态。
- 应用按显示名称排序；相同组件只保留一项。
- 数据加载结束后，第一项自动获得焦点。
- 确认键启动被选中的应用组件。
- 返回键关闭应用列表并回到首页。

### 2.4 异常与边界

- 应用查询在后台线程执行，加载期间显示加载状态。
- 查询为空时显示“暂无可启动应用”。
- 单个应用名称或图标读取失败不能使整个列表崩溃；图标失败时使用默认图标，无法形成有效组件的数据被跳过。
- 应用启动失败时显示 Toast，并保留当前页面。
- 首页跳转和应用启动都需要处理连续确认键，避免重复打开或重复启动。

## 3. 明确不做

- 不注册为系统默认 Home Launcher。
- 不实现开机启动、Home 键接管或任务栈定制。
- 不实现 Keystone、Miracast、Signal Source 或 Settings 的真实系统能力。
- 不引入数据库、网络、登录、依赖注入、多模块或完整 MVVM/Clean Architecture。
- 不要求 Netflix、YouTube 等品牌资源或应用必须存在。
- 不要求倒影模糊、实时位图截图或像素级视觉复刻。
- 不交付演示视频；本轮交付源码、APK 与 README。

## 4. 架构与职责

### `MainActivity`

- 装载固定首页布局。
- 创建和绑定 9 张首页卡片。
- 配置默认焦点与显式焦点导航关系。
- 记录最后焦点。
- 在 Activity 层统一识别确认键并打开 `AppListActivity`。

### `ReflectiveCardView`

- 接收标题、图标和颜色等显示数据。
- 同步绑定正常卡片与倒影内容。
- 管理聚焦和失焦的视觉动画。
- 不负责页面跳转。

### `AppListActivity`

- 显示加载、内容和空状态。
- 异步请求应用数据并提交给列表。
- 处理应用项启动结果和失败提示。

### `InstalledAppRepository`

- 封装 `PackageManager` 查询。
- 将 `ResolveInfo` 转换为稳定的应用模型。
- 负责无效数据过滤、组件去重与名称排序。
- 不持有 Activity 或 View。

### `AppListAdapter`

- 绑定应用图标、名称与焦点态。
- 将应用确认操作回调给 `AppListActivity`。

### 纯逻辑组件

- `ConfirmKeyPolicy`：定义哪些键属于确认键。
- `HomeFocusGraph`：定义 9 张卡片的确定性方向导航。
- `RepeatActionGuard`：阻止过短时间内的重复确认操作。

## 5. 数据与事件流

```text
MainActivity 创建
  → 绑定 9 张 ReflectiveCardView
  → 第一张卡片请求焦点
  → 方向键根据 HomeFocusGraph 移动
  → 任意卡片下确认键由 ConfirmKeyPolicy 识别
  → RepeatActionGuard 允许本次动作
  → 打开 AppListActivity
  → InstalledAppRepository 在后台查询 PackageManager
  → 过滤、去重、排序后返回 InstalledApp 列表
  → AppListAdapter 网格展示
  → 应用项确认键触发组件 Intent
  → 返回键关闭 AppListActivity
  → MainActivity 恢复最后焦点
```

## 6. 测试策略

纯逻辑采用测试先行，并在实现前确认测试因缺少行为而失败：

- `ConfirmKeyPolicyTest`：三个确认键被接受，方向键与返回键不被接受。
- `HomeFocusGraphTest`：覆盖 9 张卡片的上下左右映射和边界保持。
- `RepeatActionGuardTest`：首次动作允许，窗口内重复动作拒绝，窗口后再次允许。
- 应用整理逻辑测试：无效组件过滤、重复组件去重、名称不区分大小写排序。

Android 布局、资源和 Activity 接线采用以下验证：

- `testDebugUnitTest` 运行 JVM 测试。
- `assembleDebug` 验证 Kotlin、Manifest 和资源可编译，并生成 APK。
- 有可用设备或模拟器时，执行安装、启动、9 个首页入口、方向焦点、应用启动和返回焦点的交互验收。
- 如果环境没有可用设备，交付时明确标记未执行的设备验收项，不以构建通过替代设备验证。

## 7. 验收标准

### 自动化与构建

1. `testDebugUnitTest` 退出码为 0。
2. `assembleDebug` 退出码为 0。
3. 生成 `app/build/outputs/apk/debug/app-debug.apk`。

### 首页

1. 应用以横屏启动并显示 4+5 两行卡片。
2. 第一张卡片自动获得焦点。
3. 方向键可遍历所有卡片，边界操作不丢失焦点。
4. 聚焦卡片有白色描边和缩放反馈，放大内容不被明显裁剪。
5. 9 张卡片均显示肉眼可辨的垂直翻转低透明度倒影。

### 任意焦点跳转

1. 9 张卡片逐一获得焦点后按确认键，均进入同一个应用列表页面。
2. 长按或快速连续按确认键不会叠加打开多个应用列表页面。

### 应用列表

1. 显示设备中具有 Launcher Activity 的应用图标和名称。
2. 第一项默认获得焦点，方向键可浏览并在内容较多时滚动。
3. 应用项按确认键可以启动目标组件；失败时显示提示且 Demo 不崩溃。
4. 空结果显示明确空状态。
5. 返回键回到首页并恢复离开前焦点。

### 稳定性

1. 常规方向键和确认键连续操作不导致崩溃。
2. 单个应用元数据异常不阻断整个列表。

## 8. 交付物

- 可由 Android Studio 打开的完整源码。
- Debug APK：`app/build/outputs/apk/debug/app-debug.apk`。
- README：说明环境、构建、安装、遥控器操作、功能和限制。
- 自动化测试源码与测试结果说明。

## 9. 实施顺序

1. 先为确认键、焦点图和重复动作保护编写失败测试。
2. 实现最小纯逻辑使测试通过。
3. 创建主题、横屏 Manifest、首页资源与复用卡片。
4. 完成 `MainActivity` 焦点与任意确认键跳转。
5. 为应用整理逻辑编写失败测试并实现仓库。
6. 完成 `AppListActivity`、网格适配器和应用启动。
7. 编写 README，执行完整测试与 APK 构建。
8. 如有设备，逐项执行交互验收。

