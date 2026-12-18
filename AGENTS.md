# 书签浏览器 — 开发文档

> 本文件为 AI 代理和开发者提供项目指引。任何对话都请使用中文。

---

## 项目概述

BookmarkHelper 是一个 Android 书签管理应用，内置浏览器，使用 Kotlin 和 Jetpack Compose 构建。

- **最低 SDK**: 23 (Android 6.0)
- **目标 SDK**: 34 (Android 14)
- **编译 SDK**: 36

---

## 技术栈

- **Kotlin** — 主要开发语言
- **Jetpack Compose** — 声明式 UI 框架
- **Room** — 本地数据库 ORM
- **Koin** — 依赖注入框架
- **Retrofit/OkHttp** — HTTP 客户端
- **Coil** — 图片加载
- **Jsoup** — HTML 解析
- **Media3/ExoPlayer** — 视频播放
- **ZXing** — 二维码扫描
- **Kotlinx Serialization** — JSON 序列化

---

## 构建与环境

### JDK 配置

- `:core` 模块需要 **JDK 21**（配置为 `kotlin { jvmToolchain(21) }`）
- Android 模块（`:app`, `:data`, `:ui`）需要 **Java 17**
- `gradle.properties` 中 `org.gradle.java.home=/usr` 大概率失效，建议本地覆盖：
  ```bash
  export JAVA_HOME=$(sdk env --java-version 21)
  # 或
  gradle -Dorg.gradle.java.home=/path/to/jdk21 assembleDebug
  ```

### Android SDK

- 构建需要 Android SDK，`local.properties` 中配置 `sdk.dir`（例如 `/root/android-sdk`）

### 构建命令

```bash
gradle assembleDebug    # 构建 Debug APK
gradle test             # 运行测试
gradle clean            # 清理构建
```

---

## 项目结构

```
BookmarkHelper/
├── app/                    # 应用入口 (MainActivity)
├── core/                   # 纯 JVM 业务逻辑 (JDK 21)
├── data/                   # Room 数据库、DAO、数据模型、Repository
├── ui/                     # Compose UI 组件、主题、ViewModel、DI
│   ├── browser/            # 内置浏览器核心
│   │   ├── BrowserScreenNew.kt      # 浏览器主界面（多标签页、地址栏、工具栏、菜单）
│   │   ├── MenuConfig.kt            # 菜单排序配置
│   │   ├── UserScriptParser.kt      # 用户脚本解析器
│   │   ├── 功能/浏览框/             # WebView 封装
│   │   │   ├── MWebView.kt          # WebView 核心
│   │   │   ├── MWebClient.kt        # 页面加载控制
│   │   │   ├── MVueChromeClient.kt  # Chrome 客户端
│   │   │   ├── 浏览框状态.kt        # 标签页状态管理
│   │   │   ├── 浏览框视图.kt        # Compose WebView 包装
│   │   │   └── 模型/                # 数据模型
│   │   ├── 工具/mlog.kt             # 浏览器日志工具
│   │   └── 数据/                    # 浏览器数据类
│   ├── screen/             # 页面（设置、书签管理、导入导出、历史记录等）
│   ├── viewmodel/          # ViewModel 层
│   ├── settings/AppSettings.kt      # 全局设置存储（DataStore）
│   ├── theme/              # 主题、颜色、字体、形状定义
│   ├── component/          # 可复用 UI 组件
│   ├── di/                 # Koin 依赖注入
│   └── download/           # 下载管理
└── gradle/                 # Gradle 配置
```

### 模块依赖

```
app → core, data, ui
data → core
ui → core, data
```

### 忽略目录

**请忽略 `lua/` 目录** — 它是无关的 AndroLua/Fa2 模板遗留产物。

---

## 架构设计

```
┌─────────────────────────────────────┐
│           UI 层 (Compose)           │
├─────────────────────────────────────┤
│         ViewModel 层                │
├─────────────────────────────────────┤
│    数据层 (Repository / Room)       │
└─────────────────────────────────────┘
```

### 数据层 (`data/`)

#### 数据模型
- **Bookmark** — 书签（标题、URL、文件夹、来源、有效性状态）
- **Folder** — 文件夹（支持多级嵌套）
- **OperationLog** — 操作日志（支持撤回）
- **SearchHistory** — 搜索历史
- **SearchEngine** — 搜索引擎配置

#### 数据库
- Room 数据库，自动迁移，Schema 导出

#### Repository
- **BookmarkRepository** — 书签 CRUD
- **HistoryRepository** — 浏览历史
- **SearchHistoryRepository** — 搜索历史
- **SearchEngineRepository** — 搜索引擎管理
- **OperationLogRepository** — 操作日志
- **UserScriptRepository** — 用户脚本
- **HomeTabRepository** — 首页配置

#### 导入导出
- 支持 Chrome、小米、UC、QQ、Via 等浏览器格式
- HTML 格式导出

### 页面 (`ui/screen/`)

- **BookmarkManagementScreen.kt** — 书签管理（树形结构、多选、检测）
- **BookmarkHomeScreen.kt** — 首页书签展示
- **SettingsScreen.kt** — 设置页面（通用、显示、隐私、数据管理、关于、帮助）
- **FirstLaunchScreen.kt** — 首次启动引导（用户协议勾选）
- **ImportExportScreen.kt** — 书签导入导出
- **BrowserBookmarkScreen.kt** — 浏览器内书签选择
- **OperationLogScreen.kt** — 操作日志
- **BackupRestoreScreen.kt** — 备份恢复
- **RuntimeLogScreen.kt** — 运行日志
- **UserScriptScreen.kt** — 用户脚本管理

### ViewModel (`ui/viewmodel/`)

- **BookmarkManagementViewModel.kt** — 书签管理状态
- **BookmarkHomeViewModel.kt** — 首页状态
- **SettingsViewModel.kt** — 设置、缓存清理、备份恢复
- **UserScriptViewModel.kt** — 用户脚本状态

### 主题 (`ui/theme/`)

- **Color.kt** — 颜色定义 + 8 种配色主题 (AccentThemes)
- **Theme.kt** — 浅色/深色/系统默认主题切换
- **Type.kt** — 字体样式

---

## 依赖注入

```kotlin
// AppModule (ui/di/AppModule.kt) 定义所有绑定
val appModule = module {
    single<AppDatabase> { DataModule.provideAppDatabase(androidContext()) }
    single<BookmarkRepository> { DataModule.provideBookmarkRepository(androidContext()) }
    viewModel { BookmarkManagementViewModel(get(), get()) }
    // ...
}

// Composable 中使用
@Composable
fun MyScreen(viewModel: MyViewModel = koinViewModel()) { ... }
```

---

## 主要功能

### 书签管理
- 多浏览器书签导入（Chrome、小米、UC、QQ、Via 等）
- 树形文件夹结构，支持多级嵌套
- 批量操作（移动、删除、全选）
- 书签有效性检测（HEAD 请求 + 并发控制）
- HTML 格式导出

### 浏览器功能
- 多标签页浏览（独立 WebView）
- 地址栏搜索面板（搜索历史 + 复制 URL）
- 新标签页搜索页面
- 桌面模式 / 无痕模式
- 页内搜索
- 视频播放（Media3/ExoPlayer）
- 源码查看
- 二维码扫描（ZXing）
- 用户脚本支持（Tampermonkey 兼容）

### 设置与数据
- 主题模式（浅色 / 深色 / 跟随系统）
- 配色主题（8 种可选）
- 备份与恢复
- 操作日志（支持撤回）
- 运行日志
- 数据清除（书签、历史、搜索记录）

---

## 内置浏览器设置功能

以下设置在 `AppSettings` 中定义，在 `SettingsScreen` 中展示，在浏览器中实际生效：

| 设置项 | AppSettings Key | 浏览器对接位置 | 状态 |
|--------|----------------|---------------|------|
| UA 标识 | `user_agent` | `BrowserScreenNew.createTabState()` | ✅ 已对接 |
| 电脑版标识 | `desktop_ua` | `BrowserScreenNew.createTabState()` | ✅ 已对接 |
| 全屏模式 | `fullscreen_mode` | `BrowserScreenNew` | ✅ 已对接 |
| 字体大小 | `font_scale` | `MWebView.kt` textZoom | ✅ 已对接 |
| 无图模式 | `no_image_mode` | `MWebView.kt` blockNetworkImage | ✅ 已对接 |
| 无痕模式 | `incognito_mode` | `MWebView.kt` cacheMode | ✅ 已对接 |
| 网页错误提醒 | `web_error_warning` | `MWebClient.kt` onReceivedError | ✅ 已对接 |
| 强制 HTTPS | `force_ssl` | `MWebClient.kt` shouldOverrideUrlLoading | ✅ 已对接 |
| 手势动画 | `gesture_animation` | `BrowserScreenNew` tab 切换动画 | ✅ 已对接 |
| 滑动导航 | `swipe_navigation` | `MWebView.kt` 手势处理 | ✅ 已对接 |
| 恢复上次会话 | `restore_last_session` | `BrowserScreenNew` SharedPreferences | ✅ 已对接 |
| 检测性能 | `detection_performance` | 书签检测模块 | ✅ 已对接 |
| 搜索补全-网络 | `search_complete_network` | 设置页面 | ⚠️ UI 已就绪，功能待完善 |
| 搜索补全-书签 | `search_complete_bookmark` | `BrowserScreenNew` 地址栏搜索 | ✅ 已对接 |
| 视频倍速 | `video_speed` | 设置页面 | ⚠️ UI 已就绪，功能待完善 |
| 存储位置 | `download_location` | 设置页面 | ⚠️ UI 已就绪，功能待完善 |

---

## 设计规范

### 配色

#### 浅色主题
- **Snow Canvas** (#FAFAFA) — 主背景
- **Pure Surface** (#FFFFFF) — 卡片和容器
- **Charcoal Ink** (#1C1C1E) — 主文字（永远不用纯黑 #000000）
- **Muted Steel** (#8E8E93) — 次要文字、描述、时间戳
- **Whisper Border** (#E5E5EA) — 分割线、卡片边框
- **Frost Tint** (#F2F2F7) — 背景色交替、禁用状态
- **Copper Accent** (#C47A3A) — 主色调（CTA、激活态、焦点）

#### 深色主题
- **Deep Charcoal** (#1C1C1E) — 主背景
- **Elevated Surface** (#2C2C2E) — 卡片和容器
- **Snow Text** (#F2F2F7) — 主文字
- **Muted Silver** (#636366) — 次要文字
- **Dim Border** (#3A3A3C) — 分割线
- **Copper Accent Dark** (#D4894A) — 深色模式主色调

### 字体

- Display: 28sp / Bold / -0.5sp tracking
- Title: 20sp / SemiBold
- Body Large: 16sp / Normal
- Body: 14sp / Normal
- Label: 12sp / Medium
- Caption: 11sp / Normal
- 地址栏：等宽字体 (Monospace)

### 组件规范

- **底部导航栏**: 64dp 高，8dp 底部安全间距，激活态 Copper Accent 药丸形
- **地址栏**: 40dp 高，20dp 圆角，等宽字体，锁图标
- **工具栏按钮**: 40dp 触控区，24dp 图标，圆形
- **进度条**: 2dp 高，Copper Accent 带微光动画
- **菜单网格**: 5 列，64×64dp 项，28dp 顶部圆角
- **模态对话框**: 28dp 圆角，32% 黑色遮罩
- **书签卡片**: 16dp 圆角，0.5dp 边框

### 动效

- 弹簧物理默认: stiffness: 300, damping: 30
- 页面转场: 滑动 + 淡入，250ms，ease-out
- 底部弹窗: 弹簧滑入，内容 50ms 交错淡入
- 按钮按压: 缩放到 0.95，弹簧动画
- Tab 切换: 交叉淡入，150ms 偏移

### 禁止事项

- 禁止 UI 中使用 emoji
- 禁止使用 Inter 字体，只用系统字体
- 禁止纯黑 (#000000)，用 Charcoal Ink (#1C1C1E)
- 禁止霓虹/外发光阴影
- 禁止紫色/蓝色 AI 美学，只用暖色 Copper
- 禁止渐变文字标题
- 禁止内容加载用圆形旋转器，用骨架屏或进度条
- 禁止 3 列等宽卡片网格，用交错或不对称布局
- 禁止文本输入浮动标签，用静态标签
- 禁止深色主题纯白背景，用 elevated surfaces

---

## 书签有效性检测

### OkHttp 配置
- 复用单例，超时 connect 8s / read 10s / write 10s
- Dispatcher: `maxRequests=64`, `maxRequestsPerHost=8`
- 连接池: 16 连接，5 分钟存活

### 检测策略
- 优先 HEAD 请求，响应码 200..399 视为有效
- `Semaphore` 控制并发（8~12），GitHub 专用 ≤ 6
- 分批执行（每批 100 个，批间延迟 500ms）
- 结果缓存（`ConcurrentHashMap`）

### 禁止事项
- 禁止 `InetAddress.isReachable()`
- 禁止同步 `HttpURLConnection`
- 禁止全部 `async`（OOM 风险）

---

## 已知技术债务

- **Deprecated API 警告**（`MWebView.kt`）：`databaseEnabled`、`allowFileAccess`、`allowFileAccessFromFileURLs`、`savePassword`、`setGeolocationDatabasePath`、`setRenderPriority`、`setForceDark` 等 WebView 历史 API 有编译警告，功能正常但未来 Android 版本可能移除。
- **Deprecated 颜色别名**（`Color.kt`）：`CopperAccent`、`PurpleGrey80` 等旧颜色名通过 `@Deprecated` 别名保留，新代码应使用新名称。
- **MWebClient.onReceivedError**：覆盖了 deprecated 的 4 参数版本，建议迁移到 `onReceivedError(WebView, WebResourceRequest, WebResourceError)`。

---

## 代码规范

- Kotlin 官方代码风格 (`kotlin.code.style=official`)
- 所有颜色使用 `MaterialTheme.colorScheme`，禁止硬编码
- 协程使用 `rememberCoroutineScope()`，禁止 `MainScope()`
- Git 提交使用约定式提交（Conventional Commits）：`feat:`、`fix:`、`chore:`、`refactor:`、`test:`、`docs:`
- 分支命名：`feature/<名称>`、`fix/<名称>`、`chore/<名称>`
- 提交对 `:core` 或 `:app` 模块的修改前，务必运行 `./gradlew test`
