---
name: webview-engine-panel
description: WebView 内嵌 HTML 中实现 position:fixed 引擎切换面板（防止页面滚动穿透）
source: auto-skill
---

## 场景

在 WebView 加载的 HTML 页面中，需要实现一个搜索引擎切换面板（overlay），点击搜索框旁的引擎图标弹出，选择引擎后关闭。面板必须覆盖在页面上方，且用户无法滚动底层页面。

## 核心问题

1. **CSS `position:fixed` 在 WebView 中不稳定** — 需要配合 JS 锁定 body 滚动
2. **touchmove 穿透** — 用户在面板上滑动时，底层页面仍会滚动
3. **JS 变量遮蔽** — 函数参数名与全局变量同名导致全局变量未被赋值

## 实现方案

### 1. 使用 `document.createElement` 动态创建 overlay（推荐）

```javascript
// ✅ 推荐：动态创建
function showEnginePanel() {
    const overlay = document.createElement('div');
    overlay.id = 'engineOverlay';
    overlay.style.cssText = 'position:fixed;top:0;left:0;right:0;bottom:0;z-index:9999;background:rgba(0,0,0,0.5)';
    
    const panel = document.createElement('div');
    panel.style.cssText = 'position:absolute;bottom:0;left:0;right:0;max-height:70vh;overflow-y:auto;background:white;border-radius:16px 16px 0 0';
    
    // 添加引擎列表...
    overlay.appendChild(panel);
    document.body.appendChild(overlay);
    
    // 锁定 body 滚动
    document.body.style.overflow = 'hidden';
    
    // 防止 touchmove 穿透
    overlay.addEventListener('touchmove', function(e) { e.preventDefault(); }, { passive: false });
    overlay.addEventListener('touchstart', function(e) { e.preventDefault(); }, { passive: false });
}

function hideEnginePanel() {
    const overlay = document.getElementById('engineOverlay');
    if (overlay) overlay.remove();
    document.body.style.overflow = '';
}
```

### 2. 避免 JS 变量遮蔽

```javascript
// ❌ 错误：参数名 engines 遮蔽了全局变量 engines
function loadData(bookmarks, folders, engines) {
    // 这里 engines 是参数，不是全局变量
    engines.forEach(...)  // 如果全局变量 engines 是搜索列表，这里会为空
}

// ✅ 正确：使用不同名称
function loadData(bookmarks, folders, engineList) {
    engineList.forEach(...)  // 使用参数 engineList
    // 全局变量 engines 仍然可访问
}
```

## 关键 CSS 属性

```css
/* overlay 容器 */
position: fixed;
top: 0; left: 0; right: 0; bottom: 0;
z-index: 9999;
background: rgba(0,0,0,0.5);

/* 面板内容 */
position: absolute;
bottom: 0;
max-height: 70vh;
overflow-y: auto;
border-radius: 16px 16px 0 0;
```

## 关键 JS 事件

```javascript
// 防止滚动穿透（必须设置 passive: false）
overlay.addEventListener('touchmove', e => e.preventDefault(), { passive: false });
overlay.addEventListener('touchstart', e => e.preventDefault(), { passive: false });

// 锁定/解锁 body 滚动
document.body.style.overflow = 'hidden';  // 锁定
document.body.style.overflow = '';        // 解锁
```

## Android 端对接

在 `WebView.evaluateJavascript()` 中调用：

```kotlin
webView.evaluateJavascript("showEnginePanel()") {}
webView.evaluateJavascript("hideEnginePanel()") {}
```

传递引擎列表：

```kotlin
val enginesJson = Gson().toJson(engines.map { mapOf("id" to it.id, "name" to it.name, "url" to it.url) })
webView.evaluateJavascript("loadEngineList($enginesJson)") {}
```

## 常见陷阱

1. **不要用 CSS class 切换** — WebView 对 `classList.toggle()` 支持不稳定，优先用 `createElement`
2. **overlay 必须加到 `document.body`** — 加到其他容器可能被裁剪
3. **`touchmove` 必须设置 `passive: false`** — 否则 `preventDefault()` 无效
4. **关闭时必须移除 overlay** — 否则多次打开会叠加多个 overlay
