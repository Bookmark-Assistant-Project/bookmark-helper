package com.yunqian.bookmark.ui.browser.功能.浏览框

import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import org.json.JSONArray
import org.json.JSONObject

/**
 * JSBridge — 原生代码与 WebView 中的 JavaScript 通信
 */
class NativeBridge(
    private val onOpenUrl: (String) -> Unit = {},
    private val onLoadData: () -> BridgeData? = { null },
    private val onEngineChanged: (String) -> Unit = {}
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    data class BridgeData(
        val bookmarks: List<BridgeBookmark>,
        val folders: List<BridgeFolder>,
        val engines: List<BridgeSearchEngine>,
        val searchHistory: List<String>
    )

    data class BridgeBookmark(
        val id: Long,
        val title: String,
        val url: String,
        val folderId: Long,
        val faviconPath: String = ""
    )

    data class BridgeFolder(
        val id: Long,
        val name: String
    )

    data class BridgeSearchEngine(
        val id: Long = 0,
        val name: String,
        val url: String,
        val icon: String = "",
        val isDefault: Boolean = false
    )

    @JavascriptInterface
    fun openUrl(url: String) {
        mainHandler.post { onOpenUrl(url) }
    }

    @JavascriptInterface
    fun loadData(): String {
        val data = onLoadData() ?: return "{}"
        val result = JSONObject()
        val bookmarksArray = JSONArray()
        data.bookmarks.forEach { b ->
            bookmarksArray.put(JSONObject().apply {
                put("id", b.id)
                put("title", b.title)
                put("url", b.url)
                put("folderId", b.folderId)
                put("faviconPath", b.faviconPath)
            })
        }
        result.put("bookmarks", bookmarksArray)

        val foldersArray = JSONArray()
        data.folders.forEach { f ->
            foldersArray.put(JSONObject().apply {
                put("id", f.id)
                put("name", f.name)
            })
        }
        result.put("folders", foldersArray)

        val enginesArray = JSONArray()
        data.engines.forEach { e ->
            enginesArray.put(JSONObject().apply {
                put("id", e.id)
                put("name", e.name)
                put("url", e.url)
                put("icon", e.icon)
                put("isDefault", e.isDefault)
            })
        }
        result.put("engines", enginesArray)

        return result.toString()
    }

    @JavascriptInterface
    fun onEngineChanged(engineJson: String) {
        mainHandler.post { onEngineChanged(engineJson) }
    }
}