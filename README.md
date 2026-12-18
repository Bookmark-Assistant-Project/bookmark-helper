# 书签助手（BookmarkHelper）

一款 Android 书签管理应用，内置浏览器，使用 Kotlin + Jetpack Compose 构建。当前版本 2.0.0（versionCode 2），包名 `com.yunqian.bookmark`，最低 Android 6.0（SDK 23），目标 SDK 34，编译 SDK 36。

## 定位

不只是书签夹，而是「管书签 + 用书签上网」二合一：用内置浏览器浏览网页，同时把书签管理做成一等公民——多来源导入、树形文件夹、批量操作、有效性检测、备份恢复。

## 模块结构

- `app/`：应用入口 MainActivity，依赖 core / data / ui
- `core/`：纯 JVM 模块（JDK 21，预留 Retrofit/OkHttp），目前仅有构建配置，暂无源码
- `data/`：Room 数据库、DAO、Repository、导入导出、Favicon 管理
- `ui/`：Compose 页面、ViewModel、主题、Koin 依赖注入、下载管理、内置浏览器

依赖方向：`app → core, data, ui`，`ui → core, data`，`data → core`；分层为 UI(Compose) → ViewModel → Repository/Room。

## 主要功能

### 书签管理
- 多来源导入：Chrome、小米、UC、QQ、Via 等浏览器书签；HTML 格式导出
- 多级嵌套文件夹、树形展示、批量移动/删除/全选
- 有效性检测：HEAD 请求 + 并发控制（Semaphore 8~12，GitHub ≤ 6），分批 100 个，结果缓存
- 操作日志支持撤回；首页书签展示与自定义

### 内置浏览器
- 多标签页（独立 WebView）、地址栏搜索（书签 + 历史补全）
- 桌面模式 / 无痕模式 / 全屏 / 字体缩放 / 无图模式 / 强制 HTTPS / 滑动导航 / 手势动画 / 恢复上次会话
- 页内搜索、视频播放（Media3/ExoPlayer）、源码查看、二维码扫描（ZXing）
- 用户脚本（Tampermonkey 兼容，含解析器）

### 数据与设置
- 浅色 / 深色 / 跟随系统主题，8 种配色（暖色 Copper 为主色）
- 备份恢复、运行日志、搜索历史、搜索引擎管理、首次启动引导与用户协议
- 缓存/数据清除

## 技术栈

Kotlin 2.1、Jetpack Compose（BOM 2025.05）、Room 2.7、Koin 3.5、Retrofit/OkHttp 4.12、Coil 3、Jsoup、Media3、ZXing、DataStore、Kotlinx Serialization/Coroutines、AGP 8.9。

## 设计风格

暖色 Copper 为主色，禁止纯黑、emoji、Inter 字体、紫蓝渐变 AI 风；地址栏等宽字体，底部导航 64dp 药丸形激活态，菜单 5 列网格，弹簧动效。详细的配色、字号、尺寸、动效参数见 `AGENTS.md`。

## 当前状态与已知问题

- 设置项「搜索补全-网络」「视频倍速」「下载存储位置」UI 已就绪，功能待完善
- `core` 模块目前为空壳（仅构建配置）
- 已知技术债务：WebView 若干 deprecated API 警告，`MWebClient.onReceivedError` 旧签名待迁移
- 构建：`:core` 需 JDK 21，Android 模块用 Java 17；`local.properties` 配 SDK 路径（已 gitignore）

## 源码

https://github.com/Bookmark-Assistant-Project/bookmark-helper
