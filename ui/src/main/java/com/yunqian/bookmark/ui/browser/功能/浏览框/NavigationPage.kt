package com.yunqian.bookmark.ui.browser.功能.浏览框

import android.annotation.SuppressLint
import android.util.Log
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.yunqian.bookmark.data.model.Bookmark
import com.yunqian.bookmark.data.model.Folder
import com.yunqian.bookmark.data.model.SearchEngine
import com.yunqian.bookmark.data.model.SearchHistory
import com.yunqian.bookmark.ui.theme.AppTheme
import com.yunqian.bookmark.ui.theme.LocalAppTheme
import kotlinx.coroutines.delay
import org.json.JSONObject

private const val TAG = "NavigationPage"

/**
 * 网址导航页组件
 * 加载 navigation.html 并通过 JSBridge 与原生代码通信
 * 配色跟随 MaterialTheme，深色/浅色主题实时同步
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun NavigationPage(
    bookmarks: List<Bookmark>,
    folders: List<Folder>,
    searchEngines: List<SearchEngine>,
    searchHistory: List<SearchHistory>,
    onOpenUrl: (String) -> Unit,
    onEngineChanged: (SearchEngine) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appTheme = LocalAppTheme.current
    val systemDark = isSystemInDarkTheme()
    val isDark = when (appTheme) {
        AppTheme.Light -> false
        AppTheme.Dark -> true
        AppTheme.SystemDefault -> systemDark
    }

    val onOpenUrlState = rememberUpdatedState(onOpenUrl)
    val onEngineChangedState = rememberUpdatedState(onEngineChanged)
    val bookmarksState = rememberUpdatedState(bookmarks)
    val foldersState = rememberUpdatedState(folders)
    val enginesState = rememberUpdatedState(searchEngines)
    val historyState = rememberUpdatedState(searchHistory)

    val colors = MaterialTheme.colorScheme
    val accentHex = colors.primary.toHex()
    val accentLightHex = colors.primaryContainer.toHex()
    val bgHex = colors.background.toHex()
    val surfaceHex = colors.surface.toHex()
    val surfaceAltHex = colors.surfaceVariant.toHex()
    val textHex = colors.onSurface.toHex()
    val textSecHex = colors.onSurfaceVariant.toHex()
    val borderHex = colors.outlineVariant.toHex()

    var pageLoaded by remember { mutableStateOf(false) }

    val bridge = remember {
        NativeBridge(
            onOpenUrl = { url -> onOpenUrlState.value(url) },
            onLoadData = {
                NativeBridge.BridgeData(
                    bookmarks = bookmarksState.value.map { b ->
                        NativeBridge.BridgeBookmark(
                            id = b.id, title = b.title, url = b.url,
                            folderId = b.folderId, faviconPath = b.faviconPath
                        )
                    },
                    folders = foldersState.value.map { f ->
                        NativeBridge.BridgeFolder(id = f.id, name = f.name)
                    },
                    engines = enginesState.value.map { e ->
                        NativeBridge.BridgeSearchEngine(
                            id = e.id, name = e.name, url = e.url,
                            icon = e.icon, isDefault = e.isDefault
                        )
                    },
                    searchHistory = historyState.value.map { it.keyword }
                )
            },
            onEngineChanged = { engineJson ->
                try {
                    val obj = JSONObject(engineJson)
                    onEngineChangedState.value(
                        SearchEngine(
                            id = obj.optLong("id", 0),
                            name = obj.getString("name"),
                            url = obj.getString("url"),
                            icon = obj.optString("icon", ""),
                            isDefault = obj.optBoolean("isDefault", true)
                        )
                    )
                } catch (_: Exception) {}
            }
        )
    }

    val webView = remember {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            addJavascriptInterface(bridge, "NativeBridge")
            webViewClient = object : android.webkit.WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    Log.d(TAG, "onPageFinished: $url")
                    pageLoaded = true
                }
            }
            // 防止父容器拦截触摸事件导致滑动卡顿
            setOnTouchListener { v, event ->
                when (event.action) {
                    android.view.MotionEvent.ACTION_DOWN,
                    android.view.MotionEvent.ACTION_MOVE ->
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                    android.view.MotionEvent.ACTION_UP,
                    android.view.MotionEvent.ACTION_CANCEL ->
                        v.parent?.requestDisallowInterceptTouchEvent(false)
                }
                false
            }
        }
    }

    // 加载页面
    LaunchedEffect(Unit) {
        Log.d(TAG, "Loading navigation.html, bookmarks=${bookmarks.size}")
        webView.loadUrl("file:///android_asset/navigation.html")
    }

    // 页面加载完成后，持续推送数据直到成功
    LaunchedEffect(pageLoaded) {
        if (!pageLoaded) return@LaunchedEffect
        // 等待一小段时间确保 JS 引擎就绪
        delay(100)

        for (attempt in 1..8) {
            val bm = bookmarksState.value
            val fo = foldersState.value
            val en = enginesState.value
            val hi = historyState.value

            Log.d(TAG, "Push attempt $attempt: bm=${bm.size} fo=${fo.size} en=${en.size}")
            pushAllToWebView(webView, bm, fo, en, hi, isDark,
                bgHex, surfaceHex, surfaceAltHex, textHex, textSecHex,
                borderHex, accentHex, accentLightHex)

            // 如果有数据，推送一次即可
            if (bm.isNotEmpty() || fo.isNotEmpty() || en.isNotEmpty()) {
                Log.d(TAG, "Data pushed successfully on attempt $attempt")
                return@LaunchedEffect
            }
            delay(300L * attempt)
        }
    }

    // 数据变化时重新推送
    LaunchedEffect(bookmarks, folders, searchEngines, searchHistory) {
        if (pageLoaded) {
            Log.d(TAG, "Data changed, rebm=${bookmarks.size} refo=${folders.size}")
            pushAllToWebView(webView, bookmarks, folders, searchEngines, searchHistory, isDark,
                bgHex, surfaceHex, surfaceAltHex, textHex, textSecHex,
                borderHex, accentHex, accentLightHex)
        }
    }

    // 主题变化时重新推送
    LaunchedEffect(isDark, accentHex) {
        if (pageLoaded) {
            pushAllToWebView(webView, bookmarksState.value, foldersState.value,
                enginesState.value, historyState.value, isDark,
                bgHex, surfaceHex, surfaceAltHex, textHex, textSecHex,
                borderHex, accentHex, accentLightHex)
        }
    }

    DisposableEffect(Unit) {
        onDispose { webView.destroy() }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * 推送主题 + 数据到 WebView
 */
private fun pushAllToWebView(
    webView: WebView,
    bookmarks: List<Bookmark>,
    folders: List<Folder>,
    searchEngines: List<SearchEngine>,
    searchHistory: List<SearchHistory>,
    isDark: Boolean,
    bgHex: String, surfaceHex: String, surfaceAltHex: String,
    textHex: String, textSecHex: String, borderHex: String,
    accentHex: String, accentLightHex: String
) {
    // 推送主题
    webView.evaluateJavascript("applyTheme(${isDark});", null)
    val themeJson = JSONObject().apply {
        put("bg", bgHex)
        put("surface", surfaceHex)
        put("surfaceAlt", surfaceAltHex)
        put("text", textHex)
        put("textSecondary", textSecHex)
        put("border", borderHex)
        put("accent", accentHex)
        put("accentLight", accentLightHex)
        put("shadow", if (isDark) "0 1px 3px rgba(0,0,0,0.3)" else "0 1px 3px rgba(0,0,0,0.06)")
    }
    webView.evaluateJavascript(
        "applyThemeColors('${themeJson.toString().replace("'", "\\'")}');",
        null
    )

    // 推送数据 — JS 直接调用 NativeBridge.loadData()，完全避免编码问题
    webView.evaluateJavascript("reloadData()", null)
}

private fun Color.toHex(): String {
    val r = (red * 255).toInt()
    val g = (green * 255).toInt()
    val b = (blue * 255).toInt()
    return String.format("#%02X%02X%02X", r, g, b)
}
