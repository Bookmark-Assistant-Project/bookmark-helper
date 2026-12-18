package com.yunqian.bookmark.ui.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

object AppSettings {

    // ── Keys ──────────────────────────────────────────────
    private object Keys {
        // 通用设置
        val UA = stringPreferencesKey("user_agent")
        val DESKTOP_UA = stringPreferencesKey("desktop_ua")
        val SEARCH_COMPLETE_BOOKMARK = booleanPreferencesKey("search_complete_bookmark")

        // 显示设置
        val THEME_MODE = intPreferencesKey("theme_mode") // 0=跟随系统, 1=浅色, 2=深色
        val ACCENT_COLOR = stringPreferencesKey("accent_color") // 主题色名称，空=默认Deep Blue
        val FULLSCREEN_MODE = booleanPreferencesKey("fullscreen_mode")
        val FONT_SCALE = intPreferencesKey("font_scale") // 百分比 50-200
        val NO_IMAGE_MODE = booleanPreferencesKey("no_image_mode")
        val GESTURE_ANIMATION = intPreferencesKey("gesture_animation") // 0=平滑, 1=翻页, 2=无
        val SWIPE_NAVIGATION = intPreferencesKey("swipe_navigation") // 0=智能, 1=反半屏, 2=边缘, 3=禁用
        val RESTORE_LAST_SESSION = booleanPreferencesKey("restore_last_session")

        // 隐私设置
        val INCOGNITO_MODE = booleanPreferencesKey("incognito_mode")
        val FORCE_SSL = booleanPreferencesKey("force_ssl")
        val WEB_ERROR_WARNING = booleanPreferencesKey("web_error_warning")

        // 书签检测性能
        val DETECTION_PERFORMANCE = intPreferencesKey("detection_performance") // 0=低性能, 1=中性能(默认), 2=高性能
    }

    // ── 通用设置 ──────────────────────────────────────────
    fun readUserAgent(context: Context): Flow<String> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.UA] ?: "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36" }

    suspend fun setUserAgent(context: Context, value: String) {
        context.dataStore.edit { it[Keys.UA] = value }
    }

    fun readDesktopUserAgent(context: Context): Flow<String> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.DESKTOP_UA] ?: "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36" }

    suspend fun setDesktopUserAgent(context: Context, value: String) {
        context.dataStore.edit { it[Keys.DESKTOP_UA] = value }
    }

    fun readSearchCompleteBookmark(context: Context): Flow<Boolean> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.SEARCH_COMPLETE_BOOKMARK] ?: true }

    suspend fun setSearchCompleteBookmark(context: Context, value: Boolean) {
        context.dataStore.edit { it[Keys.SEARCH_COMPLETE_BOOKMARK] = value }
    }

    // ── 显示设置 ──────────────────────────────────────────
    fun readThemeMode(context: Context): Flow<Int> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.THEME_MODE] ?: 0 }

    suspend fun setThemeMode(context: Context, value: Int) {
        context.dataStore.edit { it[Keys.THEME_MODE] = value }
    }

    fun readAccentColor(context: Context): Flow<String> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.ACCENT_COLOR] ?: "" }

    suspend fun setAccentColor(context: Context, value: String) {
        context.dataStore.edit { it[Keys.ACCENT_COLOR] = value }
    }

    fun readFullscreenMode(context: Context): Flow<Boolean> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.FULLSCREEN_MODE] ?: false }

    suspend fun setFullscreenMode(context: Context, value: Boolean) {
        context.dataStore.edit { it[Keys.FULLSCREEN_MODE] = value }
    }

    fun readFontScale(context: Context): Flow<Int> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.FONT_SCALE] ?: 100 }

    suspend fun setFontScale(context: Context, value: Int) {
        context.dataStore.edit { it[Keys.FONT_SCALE] = value }
    }

    fun readNoImageMode(context: Context): Flow<Boolean> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.NO_IMAGE_MODE] ?: false }

    suspend fun setNoImageMode(context: Context, value: Boolean) {
        context.dataStore.edit { it[Keys.NO_IMAGE_MODE] = value }
    }

    fun readGestureAnimation(context: Context): Flow<Int> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.GESTURE_ANIMATION] ?: 0 }

    suspend fun setGestureAnimation(context: Context, value: Int) {
        context.dataStore.edit { it[Keys.GESTURE_ANIMATION] = value }
    }

    fun readSwipeNavigation(context: Context): Flow<Int> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.SWIPE_NAVIGATION] ?: 0 }

    suspend fun setSwipeNavigation(context: Context, value: Int) {
        context.dataStore.edit { it[Keys.SWIPE_NAVIGATION] = value }
    }

    fun readRestoreLastSession(context: Context): Flow<Boolean> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.RESTORE_LAST_SESSION] ?: false }

    suspend fun setRestoreLastSession(context: Context, value: Boolean) {
        context.dataStore.edit { it[Keys.RESTORE_LAST_SESSION] = value }
    }

    // ── 隐私设置 ──────────────────────────────────────────
    fun readIncognitoMode(context: Context): Flow<Boolean> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.INCOGNITO_MODE] ?: false }

    suspend fun setIncognitoMode(context: Context, value: Boolean) {
        context.dataStore.edit { it[Keys.INCOGNITO_MODE] = value }
    }

    fun readForceSsl(context: Context): Flow<Boolean> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.FORCE_SSL] ?: false }

    suspend fun setForceSsl(context: Context, value: Boolean) {
        context.dataStore.edit { it[Keys.FORCE_SSL] = value }
    }

    fun readWebErrorWarning(context: Context): Flow<Boolean> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.WEB_ERROR_WARNING] ?: true }

    suspend fun setWebErrorWarning(context: Context, value: Boolean) {
        context.dataStore.edit { it[Keys.WEB_ERROR_WARNING] = value }
    }

    // ── 书签检测性能 ──────────────────────────────────────
    fun readDetectionPerformance(context: Context): Flow<Int> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.DETECTION_PERFORMANCE] ?: 1 }

    suspend fun setDetectionPerformance(context: Context, value: Int) {
        context.dataStore.edit { it[Keys.DETECTION_PERFORMANCE] = value }
    }

    // ── 固定路径 ──────────────────────────────────────────
    fun getDefaultDownloadPath(): String =
        android.os.Environment.getExternalStoragePublicDirectory(
            android.os.Environment.DIRECTORY_DOWNLOADS
        ).absolutePath
}
