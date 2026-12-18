---
name: ime-padding-fix
description: Compose WebView 输入法弹出时底部空白区域的解决方案
source: auto-sight
---

## 场景

WebView 内嵌页面中有输入框（如搜索框、地址栏），输入法弹出时输入框上方出现大片空白区域，输入框被推到屏幕中间而非底部。

## 根本原因

Compose 的 `imePadding()` 放在了错误的层级，或者 `windowSoftInputMode` 配置不正确。

## 解决方案

### 1. AndroidManifest.xml 配置

```xml
<activity
    android:name=".MainActivity"
    android:windowSoftInputMode="adjustResize">
</activity>
```

**关键点**：必须是 `adjustResize`，不是 `adjustPan` 或 `adjustNothing`。

### 2. Compose 层级结构

```kotlin
// ✅ 正确：imePadding 放在外层 Box
Box(
    modifier = Modifier
        .fillMaxSize()
        .imePadding()  // 放在这里！
) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // 顶部栏
        TopBar()
        
        // WebView 内容
        WebView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
        
        // 底部工具栏
        BottomBar()
    }
    
    // 搜索栏叠加层（如果有的话）
    SearchBarOverlay()
}
```

```kotlin
// ❌ 错误：imePadding 放在内层 Column
Column(
    modifier = Modifier
        .fillMaxSize()
        .imePadding()  // 不要放在这里！
) {
    // ...
}
```

### 3. WebView 输入框场景

如果输入框在 WebView 加载的 HTML 中：

```kotlin
@Composable
fun WebViewScreen() {
    val webView = rememberWebView()
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()  // 外层 Box
    ) {
        AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxSize()
        )
    }
}
```

AndroidManifest.xml 中对应的 Activity 必须设置 `adjustResize`：

```xml
<activity
    android:name=".browser.BrowserActivity"
    android:windowSoftInputMode="adjustResize" />
```

## 为什么这样设计

1. **`imePadding()` 在外层** — 告诉 Compose 整个内容区域需要为输入法腾出空间
2. **`adjustResize` 配合** — 系统会缩小 Activity 的可用高度，Compose 自动重新布局
3. **内层 Column 不需要 `imePadding`** — 它会自动填充可用空间

## 常见陷阱

1. **`imePadding` 放在 Column 内部** — Column 的子组件不会自动调整
2. **忘记设置 `adjustResize`** — `imePadding` 不会生效
3. **使用 `adjustPan`** — 系统会平移整个 Activity，而不是缩小，导致底部内容被裁剪
4. **WebView 中的输入框** — 需要确保 AndroidManifest.xml 中的 Activity 设置正确

## 调试技巧

如果输入法弹出时仍有空白：

1. 检查 AndroidManifest.xml 中的 `windowSoftInputMode`
2. 检查 `imePadding()` 是否在外层 Box
3. 使用 Layout Inspector 查看实际的布局边界
4. 在 WebView 中测试：`javascript:document.activeElement.scrollIntoView()`

## 相关 API

- `Modifier.imePadding()` — 为输入法腾出空间
- `WindowCompat.setDecorFitsSystemWindows(window, false)` — 启用 edge-to-edge
- `WindowInsets.ime` — 获取输入法高度
