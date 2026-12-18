package com.yunqian.bookmark.ui.browser

import android.content.Context
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.menuDataStore by preferencesDataStore(name = "browser_menu_order")

/**
 * 浏览器菜单项配置
 * 支持持久化排序和长按拖拽重排
 */
object MenuConfig {

    /** 所有菜单项的唯一ID（默认顺序） */
    val DEFAULT_ORDER = listOf(
        "bookmarks", "favorite", "bookmark", "history", "downloads",
        "desktop", "refresh", "copy_link", "share", "find",
        "settings", "scripts", "element", "fullscreen", "exit"
    )

    /** 菜单项标题映射 */
    val TITLE_MAP = mapOf(
        "refresh" to "刷新",
        "find" to "查找",
        "share" to "分享",
        "copy_link" to "复制链接",
        "fullscreen" to "全屏",
        "desktop" to "电脑版",
        "element" to "元素",
        "favorite" to "收藏",
        "bookmark" to "添加书签",
        "bookmarks" to "书签",
        "history" to "历史",
        "downloads" to "下载",
        "scripts" to "脚本",
        "settings" to "设置",
        "exit" to "退出"
    )

    private val KEY_ORDER = stringPreferencesKey("menu_order")

    /** 读取当前菜单排序 */
    fun readOrder(context: Context): Flow<List<String>> = context.menuDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            val stored = prefs[KEY_ORDER]
            if (stored.isNullOrBlank()) {
                DEFAULT_ORDER
            } else {
                val savedIds = stored.split(",").filter { it.isNotEmpty() }
                // 合并：保留已保存的顺序，追加新增的项
                val result = savedIds.toMutableList()
                for (id in DEFAULT_ORDER) {
                    if (id !in result) result.add(id)
                }
                // 移除已不存在的项
                result.filter { it in DEFAULT_ORDER }
            }
        }

    /** 保存菜单排序 */
    suspend fun saveOrder(context: Context, order: List<String>) {
        context.menuDataStore.edit { prefs ->
            prefs[KEY_ORDER] = order.joinToString(",")
        }
    }

    /** 恢复默认顺序 */
    suspend fun resetOrder(context: Context) {
        context.menuDataStore.edit { prefs ->
            prefs.remove(KEY_ORDER)
        }
    }

    /** 同步读取当前顺序（一次性） */
    suspend fun getCurrentOrder(context: Context): List<String> {
        return readOrder(context).first()
    }
}
