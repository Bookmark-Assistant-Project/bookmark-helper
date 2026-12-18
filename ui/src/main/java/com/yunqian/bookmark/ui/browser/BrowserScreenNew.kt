package com.yunqian.bookmark.ui.browser

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.ripple
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yunqian.bookmark.ui.browser.功能.浏览框.浏览框状态
import com.yunqian.bookmark.ui.browser.功能.浏览框.浏览框加载状态
import com.yunqian.bookmark.ui.browser.功能.浏览框.模型.浏览框页面配置
import com.yunqian.bookmark.ui.browser.功能.浏览框.模型.网络文件信息
import com.yunqian.bookmark.ui.browser.功能.浏览框.浏览框视图
import com.yunqian.bookmark.ui.browser.功能.浏览框.NavigationPage
import com.yunqian.bookmark.ui.screen.HistoryPopupScreen
import com.yunqian.bookmark.ui.theme.*
import com.yunqian.bookmark.data.model.SearchHistory
import com.yunqian.bookmark.data.repository.SearchHistoryRepository
import com.yunqian.bookmark.data.repository.SearchEngineRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserScreenNew(
    startUrl: String = "",
    onBack: () -> Unit,
    onNavigateToBookmarks: () -> Unit = {},
    onNavigateToDownloads: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToScripts: () -> Unit = {},
    onNavigateToBrowserBookmarks: () -> Unit = {},
    onAddBookmark: (title: String, url: String, folderId: Long) -> Unit = { _, _, _ -> },
    onAddToFavorites: (title: String, url: String) -> Unit = { _, _ -> },
    onGetFolders: () -> List<Pair<Long, String>> = { emptyList() },
    historyRepository: com.yunqian.bookmark.data.repository.HistoryRepository? = null,
    searchHistoryRepository: SearchHistoryRepository? = null,
    searchEngineRepository: SearchEngineRepository? = null,
    downloadManager: com.yunqian.bookmark.ui.download.AppDownloadManager? = null,
    userScriptViewModel: com.yunqian.bookmark.ui.viewmodel.UserScriptViewModel? = null
) {
    val context = LocalContext.current
    val networkLogs = remember { mutableListOf<网络文件信息>() }

    // 从 AppSettings 读取全屏模式设置
    val isFullscreen by com.yunqian.bookmark.ui.settings.AppSettings.readFullscreenMode(context).collectAsState(initial = false)

    // 从 AppSettings 读取浏览器设置
    val settingsUa by com.yunqian.bookmark.ui.settings.AppSettings.readUserAgent(context).collectAsState(initial = "")
    val settingsDesktopUa by com.yunqian.bookmark.ui.settings.AppSettings.readDesktopUserAgent(context).collectAsState(initial = "")
    val settingsNoImage by com.yunqian.bookmark.ui.settings.AppSettings.readNoImageMode(context).collectAsState(initial = false)
    val settingsIncognito by com.yunqian.bookmark.ui.settings.AppSettings.readIncognitoMode(context).collectAsState(initial = false)

    // 手势动画: 0=平滑, 1=翻页, 2=无动画
    val gestureAnimMode by com.yunqian.bookmark.ui.settings.AppSettings.readGestureAnimation(context).collectAsState(initial = 0)
    // 恢复上次会话
    val restoreLastSession by com.yunqian.bookmark.ui.settings.AppSettings.readRestoreLastSession(context).collectAsState(initial = false)
    // 搜索补全-书签
    val searchCompleteBookmark by com.yunqian.bookmark.ui.settings.AppSettings.readSearchCompleteBookmark(context).collectAsState(initial = true)
    // 搜索历史和搜索引擎
    var searchHistoryList by remember { mutableStateOf<List<SearchHistory>>(emptyList()) }
    var bookmarkSearchResults by remember { mutableStateOf<List<com.yunqian.bookmark.data.model.Bookmark>>(emptyList()) }
    val defaultEngine by (searchEngineRepository?.getDefaultEngine()?.collectAsState(initial = null) ?: remember { mutableStateOf(null) })
    val searchUrl: (String) -> String = { keyword ->
        val baseUrl = defaultEngine?.url ?: "https://www.baidu.com/s?wd="
        if (keyword.isLikelyUrl()) keyword else "$baseUrl${java.net.URLEncoder.encode(keyword, "UTF-8")}"
    }

    // 导航页数据
    var navigationBookmarks by remember { mutableStateOf<List<com.yunqian.bookmark.data.model.Bookmark>>(emptyList()) }
    var navigationFolders by remember { mutableStateOf<List<com.yunqian.bookmark.data.model.Folder>>(emptyList()) }
    var navigationEngines by remember { mutableStateOf<List<com.yunqian.bookmark.data.model.SearchEngine>>(emptyList()) }

    // 加载搜索历史
    LaunchedEffect(searchHistoryRepository) {
        searchHistoryRepository?.getAll()?.collect { list ->
            searchHistoryList = list
        }
    }

    // 加载导航页数据
    LaunchedEffect(Unit) {
        val bookmarkRepo = com.yunqian.bookmark.data.di.DataModule.provideBookmarkRepository(context)
        val engineRepo = searchEngineRepository
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            navigationBookmarks = bookmarkRepo.getAllBookmarks().first()
            navigationFolders = bookmarkRepo.getAllFolders().first()
            navigationEngines = engineRepo?.getAllEngines()?.first() ?: emptyList()
        }
    }

    // 全屏模式切换时隐藏/显示系统栏
    LaunchedEffect(isFullscreen) {
        val activity = context as? android.app.Activity
        if (activity != null) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                val controller = activity.window?.insetsController
                if (controller != null) {
                    if (isFullscreen) {
                        controller.hide(android.view.WindowInsets.Type.statusBars() or android.view.WindowInsets.Type.navigationBars())
                        controller.systemBarsBehavior = android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    } else {
                        controller.show(android.view.WindowInsets.Type.statusBars() or android.view.WindowInsets.Type.navigationBars())
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                val flags = if (isFullscreen) {
                    android.view.View.SYSTEM_UI_FLAG_FULLSCREEN or
                    android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                } else {
                    0
                }
                activity.window.decorView.systemUiVisibility = flags
            }
        }
    }
    var desktopMode by remember { mutableStateOf(false) }
    var developerMode by remember { mutableStateOf(false) }

    // ── 下载确认 ──
    data class PendingDownload(val url: String, val fileName: String, val userAgent: String?, val contentDisposition: String?, val mimetype: String?)
    var pendingDownload by remember { mutableStateOf<PendingDownload?>(null) }

    // ── 内部多标签页管理 ──
    data class BrowserTab(val id: Int, val url: String, val title: String, val state: 浏览框状态)
    var tabs by remember { mutableStateOf(listOf<BrowserTab>()) }
    var activeTabId by remember { mutableIntStateOf(0) }
    var nextTabId by remember { mutableIntStateOf(1) }
    val activeTabState by remember { derivedStateOf { tabs.find { it.id == activeTabId }?.state } }
    val historyCoroutineScope = rememberCoroutineScope()

    // 创建标签页状态的辅助函数
    fun createTabState(tabId: Int, url: String = ""): 浏览框状态 {
        val effectiveUa = when {
            desktopMode && settingsDesktopUa.isNotEmpty() -> settingsDesktopUa
            settingsUa.isNotEmpty() -> settingsUa
            else -> ""
        }
        val state = 浏览框状态(
            页面配置 = 浏览框页面配置(
                起始地址 = url,
                UA标识 = effectiveUa,
                启用电脑模式 = desktopMode,
                启用无图模式 = settingsNoImage,
                启用无痕模式 = settingsIncognito,
            ),
            响应状态更新 = {},
            响应可否加载文件 = { _, _ -> true },
            响应获取加载日记 = { networkLogs },
            响应销毁页面 = { onBack() },
            响应加载新的页面 = { _ -> false },
            响应下载 = { url, userAgent, contentDisposition, mimetype, _ ->
                val fileName = contentDisposition
                    ?.substringAfter("filename=", "")
                    ?.substringAfter("filename*=", "")
                    ?.trim('\"', '\'')
                    ?.substringBefore(";")
                    ?.let { java.net.URLDecoder.decode(it, "UTF-8") }
                    ?: url.substringAfterLast("/").substringBefore("?").ifEmpty { "download" }
                pendingDownload = PendingDownload(url, fileName, userAgent, contentDisposition, mimetype)
            }
        )
        state.historyRepository = historyRepository
        state.historyScope = historyCoroutineScope
        state.响应关闭开发者工具 = { developerMode = false }
        state.响应安装扩展或脚本 = { sourceCode ->
            userScriptViewModel?.prepareInstall(sourceCode)
        }
        return state
    }

    // 初始化第一个标签页
    LaunchedEffect(Unit) {
        if (tabs.isEmpty()) {
            tabs = listOf(BrowserTab(0, startUrl, "", createTabState(0, startUrl)))
        }
    }

    // 恢复上次会话
    LaunchedEffect(restoreLastSession) {
        if (tabs.isEmpty() && restoreLastSession) {
            val prefs = context.getSharedPreferences("browser_session", android.content.Context.MODE_PRIVATE)
            val savedUrls = prefs.getStringSet("tab_urls", null)
            val savedActiveIndex = prefs.getInt("active_tab_index", 0)
            if (!savedUrls.isNullOrEmpty()) {
                val restoredTabs = savedUrls.mapIndexedNotNull { index, url ->
                    if (url.isNotEmpty()) {
                        BrowserTab(index, url, "", createTabState(index, url))
                    } else null
                }
                if (restoredTabs.isNotEmpty()) {
                    tabs = restoredTabs
                    activeTabId = restoredTabs.getOrElse(savedActiveIndex) { restoredTabs.first() }.id
                    return@LaunchedEffect
                }
            }
            // 没有保存的会话，创建默认标签页
            tabs = listOf(BrowserTab(0, startUrl, "", createTabState(0, startUrl)))
        } else if (tabs.isEmpty()) {
            tabs = listOf(BrowserTab(0, startUrl, "", createTabState(0, startUrl)))
        }
    }

    // 退出时保存会话
    DisposableEffect(Unit) {
        onDispose {
            if (restoreLastSession && tabs.isNotEmpty()) {
                val prefs = context.getSharedPreferences("browser_session", android.content.Context.MODE_PRIVATE)
                prefs.edit().apply {
                    putStringSet("tab_urls", tabs.map { it.url }.toSet())
                    putInt("active_tab_index", tabs.indexOfFirst { it.id == activeTabId }.coerceAtLeast(0))
                    apply()
                }
            }
        }
    }

    val currentUrl by (activeTabState?.地址 ?: remember { MutableStateFlow("") }).collectAsState()
    val currentTitle by (activeTabState?.标题 ?: remember { MutableStateFlow("") }).collectAsState()
    val progress by (activeTabState?.加载进度 ?: remember { MutableStateFlow(0) }).collectAsState()
    val canGoBack by (activeTabState?.可否后退 ?: remember { MutableStateFlow(false) }).collectAsState()
    val canGoForward by (activeTabState?.可否前进 ?: remember { MutableStateFlow(false) }).collectAsState()
    val loadState = activeTabState?.状态

    var showUrlDialog by remember { mutableStateOf(false) }
    var urlFieldValue by remember { mutableStateOf(TextFieldValue(startUrl)) }
    var showMenu by remember { mutableStateOf(false) }
    var showPageManager by remember { mutableStateOf(false) }
    var showFindBar by remember { mutableStateOf(false) }
    val findBarFocusRequester = remember { FocusRequester() }
    var showAddBookmarkDialog by remember { mutableStateOf(false) }
    var showHistoryPopup by remember { mutableStateOf(false) }
    var showAddressBarSheet by remember { mutableStateOf(false) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var addressBarSearchQuery by remember { mutableStateOf("") }
    val addressBarFocusRequester = remember { FocusRequester() }
    var newTabSearchQuery by remember { mutableStateOf("") }
    val newTabFocusRequester = remember { FocusRequester() }

    fun switchToTab(tabId: Int) {
        if (tabId == activeTabId) return
        activeTabId = tabId
    }

    // 菜单关闭后短暂拦截触摸，防止穿透到 WebView
    var menuDismissBlockUntil by remember { mutableStateOf(0L) }

    // ── 菜单排序状态 ──
    val menuOrder by MenuConfig.readOrder(context).collectAsState(initial = MenuConfig.DEFAULT_ORDER)
    var menuOrderState by remember { mutableStateOf<List<String>>(emptyList()) }
    var menuEditMode by remember { mutableStateOf(false) }
    var menuDragIndex by remember { mutableStateOf(-1) }
    var menuDragOffsetX by remember { mutableStateOf(0f) }
    var menuDragOffsetY by remember { mutableStateOf(0f) }
    val menuScope = rememberCoroutineScope()

    // Progress bar shimmer animation
    val infiniteTransition = rememberInfiniteTransition(label = "progress")
    val shimmerAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer"
    )

    LaunchedEffect(currentUrl) {
        if (currentUrl.isNotEmpty()) {
            urlFieldValue = TextFieldValue(currentUrl)
            tabs = tabs.map { tab ->
                if (tab.id == activeTabId) tab.copy(url = currentUrl) else tab
            }
        }
    }

    LaunchedEffect(currentTitle) {
        if (currentTitle.isNotEmpty()) {
            // 更新当前 tab 的标题
            tabs = tabs.map { tab ->
                if (tab.id == activeTabId) tab.copy(title = currentTitle) else tab
            }
        }
    }

    BackHandler {
        if (showFindBar) {
            activeTabState?.关闭页面内容搜索()
            findQuery = ""
            showFindBar = false
        } else if (showMenu) {
            showMenu = false
        } else if (activeTabState?.webview?.canGoBack() == true) {
            // WebView 有历史记录，先在 WebView 内后退
            activeTabState?.webview?.goBack()
            activeTabState?.更新导航状态()
        } else if (tabs.size > 1) {
            // WebView 无法后退，关闭当前 tab
            val remainingTabs = tabs.filter { it.id != activeTabId }
            tabs = remainingTabs
            activeTabId = remainingTabs.last().id
        } else {
            // 最后一个 tab，退出浏览器
            onBack()
        }
    }

    // 菜单关闭后短暂拦截触摸，防止穿透到 WebView 触发页面事件
    LaunchedEffect(showMenu) {
        if (!showMenu) {
            menuDismissBlockUntil = System.currentTimeMillis() + 300
            kotlinx.coroutines.delay(350)
            menuDismissBlockUntil = 0L
        }
    }

    // ═══════════════════════════════════════════════════════════
    // URL Input Dialog
    // ═══════════════════════════════════════════════════════════
    if (showUrlDialog) {
        AlertDialog(
            onDismissRequest = { showUrlDialog = false },
            title = {
                Text(
                    "输入网址",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                OutlinedTextField(
                    value = urlFieldValue,
                    onValueChange = { urlFieldValue = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text(
                            "https://",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium,
                    shape = MaterialTheme.shapes.small,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        cursorColor = MaterialTheme.colorScheme.primary
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = {
                        val input = urlFieldValue.text.trim()
                        if (input.isNotEmpty()) {
                            val finalUrl = if (!input.startsWith("http://") && !input.startsWith("https://"))
                                "https://$input" else input
                            activeTabState?.加载(finalUrl)
                        }
                        showUrlDialog = false
                    })
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val input = urlFieldValue.text.trim()
                    if (input.isNotEmpty()) {
                        val finalUrl = if (!input.startsWith("http://") && !input.startsWith("https://"))
                            "https://$input" else input
                        activeTabState?.加载(finalUrl)
                    }
                    showUrlDialog = false
                }) {
                    Text("前往", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUrlDialog = false }) {
                    Text("取消", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    // ═══════════════════════════════════════════════════════════
    // Menu — 5-column grid in ModalBottomSheet
    // ═══════════════════════════════════════════════════════════
    if (showMenu) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        // 初始化菜单排序状态
        LaunchedEffect(Unit) {
            menuOrderState = MenuConfig.getCurrentOrder(context)
        }

        data class GridMenuItem(
            val id: String,
            val icon: ImageVector,
            val title: String,
            val enabled: Boolean = true,
            val selected: Boolean = false,
            val onClick: () -> Unit
        )

        // 菜单项构建函数
        fun buildMenuItem(id: String): GridMenuItem {
            val urlReady = currentUrl.isNotEmpty()
            return when (id) {
                "refresh" -> GridMenuItem("refresh", Icons.Filled.Refresh, "刷新", urlReady) { activeTabState?.刷新(); showMenu = false }
                "find" -> GridMenuItem("find", Icons.Filled.FindInPage, "查找", urlReady) { showFindBar = true; showMenu = false }
                "share" -> GridMenuItem("share", Icons.Filled.Share, "分享", urlReady) {
                    if (urlReady) {
                        val si = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_TEXT, if (currentTitle.isNotEmpty()) "$currentTitle\n$currentUrl" else currentUrl)
                        }
                        context.startActivity(android.content.Intent.createChooser(si, "分享"))
                    }; showMenu = false
                }
                "copy_link" -> GridMenuItem("copy_link", Icons.Filled.ContentCopy, "复制链接", urlReady) {
                    if (urlReady) {
                        val cb = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        cb.setPrimaryClip(android.content.ClipData.newPlainText("URL", currentUrl))
                        Toast.makeText(context, "链接已复制", Toast.LENGTH_SHORT).show()
                    }; showMenu = false
                }
                "fullscreen" -> GridMenuItem("fullscreen", Icons.Filled.Fullscreen, "全屏", selected = isFullscreen) {
                    kotlinx.coroutines.MainScope().launch {
                        com.yunqian.bookmark.ui.settings.AppSettings.setFullscreenMode(context, !isFullscreen)
                    }
                    showMenu = false
                }
                "desktop" -> GridMenuItem("desktop", Icons.Filled.Computer, "电脑版", urlReady, selected = desktopMode) {
                    desktopMode = !desktopMode
                    activeTabState?.let { s ->
                        s.页面配置 = s.页面配置.copy(启用电脑模式 = desktopMode)
                        s.webview?.加载配置()
                        s.刷新()
                    }
                    Toast.makeText(context, if (desktopMode) "已切换电脑版" else "已切换手机版", Toast.LENGTH_SHORT).show()
                    showMenu = false
                }
                "element" -> GridMenuItem("element", Icons.Filled.BugReport, "调试", urlReady) {
                    developerMode = !developerMode
                    if (developerMode) { activeTabState?.开启开发者工具(); Toast.makeText(context, "调试模式已开启", Toast.LENGTH_SHORT).show() }
                    else { activeTabState?.关闭开发者工具(); Toast.makeText(context, "调试模式已关闭", Toast.LENGTH_SHORT).show() }
                    showMenu = false
                }
                "favorite" -> GridMenuItem("favorite", Icons.Filled.Star, "收藏", urlReady) {
                    if (urlReady) { onAddToFavorites(currentTitle.ifEmpty { currentUrl }, currentUrl); Toast.makeText(context, "已收藏", Toast.LENGTH_SHORT).show() }
                    showMenu = false
                }
                "bookmark" -> GridMenuItem("bookmark", Icons.Filled.BookmarkAdd, "添加书签", urlReady) { showAddBookmarkDialog = true; showMenu = false }
                "bookmarks" -> GridMenuItem("bookmarks", Icons.Filled.Bookmark, "书签") { onNavigateToBrowserBookmarks(); showMenu = false }
                "history" -> GridMenuItem("history", Icons.Filled.History, "历史") { showHistoryPopup = true; showMenu = false }
                "downloads" -> GridMenuItem("downloads", Icons.Filled.Download, "下载") { onNavigateToDownloads(); showMenu = false }
                "scripts" -> GridMenuItem("scripts", Icons.Filled.Extension, "脚本") { onNavigateToScripts(); showMenu = false }
                "settings" -> GridMenuItem("settings", Icons.Filled.Settings, "设置") { onNavigateToSettings(); showMenu = false }
                "exit" -> GridMenuItem("exit", Icons.AutoMirrored.Filled.ExitToApp, "退出") {
                    showMenu = false
                    // 返回首页：使用 popUpTo 确保回到主页
                    onBack()
                }
                else -> GridMenuItem(id, Icons.Filled.HelpOutline, id) { showMenu = false }
            }
        }

        val orderedMenuItems = remember(menuOrderState, currentUrl, isFullscreen, desktopMode, developerMode) {
            menuOrderState.map { buildMenuItem(it) }
        }

        ModalBottomSheet(
            onDismissRequest = {
                showMenu = false
                if (menuEditMode) {
                    menuEditMode = false
                    menuDragIndex = -1
                    menuScope.launch { MenuConfig.saveOrder(context, menuOrderState) }
                }
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .navigationBarsPadding()
            ) {
                // ── 编辑模式工具栏 ──
                if (menuEditMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("拖拽图标调整顺序", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row {
                            TextButton(onClick = {
                                menuOrderState = MenuConfig.DEFAULT_ORDER.toList()
                                menuScope.launch { MenuConfig.resetOrder(context) }
                            }) { Text("重置", style = MaterialTheme.typography.labelMedium) }
                            TextButton(onClick = {
                                menuEditMode = false
                                menuDragIndex = -1
                                menuScope.launch { MenuConfig.saveOrder(context, menuOrderState) }
                            }) { Text("完成", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }
                        }
                    }
                }

                // ── 5列网格菜单（长按拖拽排序，占位排序） ──
                val columns = 5
                val menuItems = orderedMenuItems
                var menuDragHoverIndex by remember { mutableIntStateOf(-1) }
                // 记录每个 item 的位置和大小
                var gridItemsInfo by remember { mutableStateOf<Map<Int, androidx.compose.ui.geometry.Rect>>(emptyMap()) }
                // 手指全局坐标
                var dragGlobalX by remember { mutableFloatStateOf(0f) }
                var dragGlobalY by remember { mutableFloatStateOf(0f) }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(
                        items = menuItems,
                        key = { _, item -> item.id }
                    ) { index, item ->
                        val isDragging = menuDragIndex == index

                        // 手指在哪个 item 上方 → 高亮那个
                        LaunchedEffect(dragGlobalX, dragGlobalY, menuEditMode) {
                            if (menuDragIndex < 0 || !menuEditMode || gridItemsInfo.isEmpty()) {
                                menuDragHoverIndex = -1
                            } else {
                                val hit = gridItemsInfo.entries.find { (_, rect) ->
                                    dragGlobalX >= rect.left && dragGlobalX <= rect.right &&
                                    dragGlobalY >= rect.top && dragGlobalY <= rect.bottom
                                }
                                menuDragHoverIndex = hit?.key ?: menuDragIndex
                            }
                        }

                        Box(
                            modifier = Modifier
                                .animateItem()
                                .onGloballyPositioned { coords ->
                                    val pos = coords.positionInRoot()
                                    val size = coords.size
                                    gridItemsInfo = gridItemsInfo + (index to androidx.compose.ui.geometry.Rect(
                                        pos.x, pos.y, pos.x + size.width, pos.y + size.height
                                    ))
                                }
                                .then(
                                    if (isDragging) {
                                        Modifier.absoluteOffset {
                                            IntOffset(
                                                menuDragOffsetX.toInt(),
                                                menuDragOffsetY.toInt()
                                            )
                                        }
                                    } else if (menuDragHoverIndex >= 0 && menuDragIndex >= 0 && index == menuDragHoverIndex && index != menuDragIndex) {
                                        // 悬浮目标项：高亮提示
                                        Modifier.background(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                            RoundedCornerShape(12.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .zIndex(if (isDragging) 10f else 0f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Transparent)
                                .pointerInput(index, menuEditMode) {
                                    if (menuEditMode) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = { offset ->
                                                menuDragIndex = index
                                                // 记录起始全局坐标
                                                val itemInfo = gridItemsInfo[index]
                                                if (itemInfo != null) {
                                                    dragGlobalX = itemInfo.left + offset.x
                                                    dragGlobalY = itemInfo.top + offset.y
                                                }
                                            },
                                            onDragCancel = {
                                                menuDragIndex = -1; menuDragOffsetX = 0f; menuDragOffsetY = 0f
                                                menuDragHoverIndex = -1
                                            },
                                            onDragEnd = {
                                                val dragI2 = menuDragIndex
                                                val hoverI2 = menuDragHoverIndex
                                                if (dragI2 >= 0 && hoverI2 >= 0 && dragI2 != hoverI2) {
                                                    val mutable = menuOrderState.toMutableList()
                                                    val removed = mutable.removeAt(dragI2)
                                                    mutable.add(hoverI2, removed)
                                                    menuOrderState = mutable
                                                }
                                                menuDragIndex = -1; menuDragOffsetX = 0f; menuDragOffsetY = 0f
                                                menuDragHoverIndex = -1
                                                menuScope.launch { MenuConfig.saveOrder(context, menuOrderState) }
                                            },
                                            onDrag = { change: PointerInputChange, dragAmount: Offset ->
                                                change.consume()
                                                menuDragOffsetX += dragAmount.x
                                                menuDragOffsetY += dragAmount.y
                                                dragGlobalX += dragAmount.x
                                                dragGlobalY += dragAmount.y
                                            }
                                        )
                                    }
                                }
                                .clip(RoundedCornerShape(12.dp))
                                .then(
                                    if (!menuEditMode && item.enabled) Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = item.onClick
                                    ) else Modifier
                                )
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            when {
                                                isDragging -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                                item.selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                                else -> Color.Transparent
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.title,
                                        modifier = Modifier.size(22.dp),
                                        tint = when {
                                            !item.enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                            item.selected || isDragging -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    textAlign = TextAlign.Center,
                                    color = when {
                                        !item.enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                        item.selected -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // ── 编辑按钮 ──
                if (!menuEditMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        TextButton(onClick = { menuEditMode = true }) {
                            Icon(Icons.Filled.DragIndicator, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("编辑菜单", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    // ═══════════════════════════════════════════════════════════
    // Page Manager Dialog — 使用内部 tabs 列表
    // ═══════════════════════════════════════════════════════════
    if (showPageManager) {
        AlertDialog(
            onDismissRequest = { showPageManager = false },
            title = {
                Text(
                    "页面管理（${tabs.size}）",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEach { tab ->
                        val isCurrent = tab.id == activeTabId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .then(
                                    if (!isCurrent) Modifier.clickable {
                                        switchToTab(tab.id)
                                        showPageManager = false
                                    } else Modifier
                                ),
                            shape = MaterialTheme.shapes.small,
                            color = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Language,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tab.title.ifEmpty {
                                            try { java.net.URL(tab.url).host.ifEmpty { "新标签页" } }
                                            catch (_: Exception) { "新标签页" }
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = tab.url.ifEmpty { "空白页" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!isCurrent) {
                                    // 关闭按钮
                                    IconButton(
                                        onClick = {
                                            val remainingTabs = tabs.filter { it.id != tab.id }
                                            // 清理WebView资源
                                            tab.state.webview?.destroy()
                                            if (remainingTabs.isEmpty()) {
                                                // 最后一个 tab，回到首页
                                                showPageManager = false
                                                onBack()
                                            } else {
                                                tabs = remainingTabs
                                                if (tab.id == activeTabId) {
                                                    activeTabId = remainingTabs.last().id
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "关闭",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    Text(
                                        "当前",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                    if (tabs.isEmpty()) {
                        Text(
                            "暂无打开的页面",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val newId = nextTabId++
                    tabs = tabs + BrowserTab(newId, "", "", createTabState(newId))
                    activeTabId = newId
                    showPageManager = false
                    newTabSearchQuery = ""
                }) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("新建标签页", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPageManager = false }) {
                    Text("关闭", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    // ═══════════════════════════════════════════════════════════
    // Add Bookmark Dialog — with folder selection
    // ═══════════════════════════════════════════════════════════
    if (showAddBookmarkDialog) {
        var bmTitle by remember { mutableStateOf(TextFieldValue(currentTitle.ifEmpty { currentUrl })) }
        var bmUrl by remember { mutableStateOf(TextFieldValue(currentUrl)) }
        var selectedFolderId by remember { mutableStateOf(0L) }
        var folderExpanded by remember { mutableStateOf(false) }
        val folders = remember { mutableStateOf(onGetFolders()) }

        AlertDialog(
            onDismissRequest = { showAddBookmarkDialog = false },
            title = {
                Text("添加书签", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = bmTitle, onValueChange = { bmTitle = it },
                        label = { Text("标题") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        shape = MaterialTheme.shapes.small
                    )
                    OutlinedTextField(
                        value = bmUrl, onValueChange = { bmUrl = it },
                        label = { Text("网址") }, singleLine = true,
                        placeholder = { Text("https://") },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        shape = MaterialTheme.shapes.small
                    )
                    // 文件夹选择
                    ExposedDropdownMenuBox(
                        expanded = folderExpanded,
                        onExpandedChange = { folderExpanded = !folderExpanded }
                    ) {
                        OutlinedTextField(
                            value = folders.value.find { it.first == selectedFolderId }?.second ?: "根目录",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("保存到") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = folderExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            shape = MaterialTheme.shapes.small
                        )
                        ExposedDropdownMenu(
                            expanded = folderExpanded,
                            onDismissRequest = { folderExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("根目录") },
                                onClick = { selectedFolderId = 0L; folderExpanded = false }
                            )
                            folders.value.forEach { (id, name) ->
                                DropdownMenuItem(
                                    text = { Text(name) },
                                    onClick = { selectedFolderId = id; folderExpanded = false }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (bmUrl.text.isNotBlank()) {
                        onAddBookmark(bmTitle.text, bmUrl.text, selectedFolderId)
                        Toast.makeText(context, "已添加书签: ${bmTitle.text}", Toast.LENGTH_SHORT).show()
                    }
                    showAddBookmarkDialog = false
                }) { Text("确认", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { showAddBookmarkDialog = false }) {
                    Text("取消", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    // ═══════════════════════════════════════════════════════════
    // Download Confirmation Dialog
    // ═══════════════════════════════════════════════════════════
    pendingDownload?.let { dl ->
        AlertDialog(
            onDismissRequest = { pendingDownload = null },
            title = { Text("下载文件") },
            text = {
                Column {
                    Text("文件名: ${dl.fileName}")
                    Spacer(Modifier.height(4.dp))
                    Text("类型: ${dl.mimetype ?: "未知"}", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = dl.url,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    historyCoroutineScope.launch(Dispatchers.IO) {
                        downloadManager?.startDownload(dl.url, dl.fileName, dl.userAgent, null, dl.contentDisposition, dl.mimetype)
                    }
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        Toast.makeText(context, "开始下载: ${dl.fileName}", Toast.LENGTH_SHORT).show()
                    }
                    pendingDownload = null
                }) { Text("下载") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDownload = null }) { Text("取消") }
            }
        )
    }

    // ═══════════════════════════════════════════════════════════
    // History Popup
    // ═══════════════════════════════════════════════════════════
    if (showHistoryPopup && historyRepository != null) {
        HistoryPopupScreen(
            historyRepository = historyRepository,
            onNavigateToUrl = { url -> activeTabState?.加载(url) },
            onDismiss = { showHistoryPopup = false }
        )
    }

    // ═══════════════════════════════════════════════════════════
    // Address Bar Bottom Sheet — 搜索 + 搜索历史 + 复制URL
    // ═══════════════════════════════════════════════════════════
    if (showAddressBarSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val keyboardController = LocalSoftwareKeyboardController.current

        // 自动聚焦搜索框
        LaunchedEffect(Unit) {
            addressBarFocusRequester.requestFocus()
        }

        ModalBottomSheet(
            onDismissRequest = {
                showAddressBarSheet = false
                addressBarSearchQuery = ""
                bookmarkSearchResults = emptyList()
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .padding(bottom = 32.dp)
            ) {
                // 搜索输入框
                OutlinedTextField(
                    value = addressBarSearchQuery,
                    onValueChange = { 
                        addressBarSearchQuery = it
                        // 书签搜索补全
                        if (searchCompleteBookmark && it.length >= 2) {
                            kotlinx.coroutines.MainScope().launch {
                                val repo = com.yunqian.bookmark.data.di.DataModule.provideBookmarkRepository(context)
                                bookmarkSearchResults = repo.searchBookmarks(it.trim())
                            }
                        } else {
                            bookmarkSearchResults = emptyList()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(addressBarFocusRequester),
                    placeholder = { Text("搜索或输入网址") },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (addressBarSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { 
                                addressBarSearchQuery = ""
                                bookmarkSearchResults = emptyList()
                            }) {
                                Icon(Icons.Filled.Clear, contentDescription = "清除")
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (addressBarSearchQuery.isNotBlank()) {
                                keyboardController?.hide()
                                val query = addressBarSearchQuery.trim()
                                // 保存搜索历史
                                searchHistoryRepository?.let { repo ->
                                    kotlinx.coroutines.MainScope().launch {
                                        repo.insert(query)
                                    }
                                }
                                // 执行搜索
                                activeTabState?.加载(searchUrl(query))
                                showAddressBarSheet = false
                                addressBarSearchQuery = ""
                                bookmarkSearchResults = emptyList()
                            }
                        }
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                )

                // 搜索引擎提示
                val engineDisplayName = defaultEngine?.name ?: "百度"
                Text(
                    text = "搜索引擎：$engineDisplayName",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp)
                )

                Spacer(Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))

                // 复制当前URL
                if (currentUrl.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val cb = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                cb.setPrimaryClip(android.content.ClipData.newPlainText("URL", currentUrl))
                                Toast.makeText(context, "链接已复制", Toast.LENGTH_SHORT).show()
                                showAddressBarSheet = false
                                addressBarSearchQuery = ""
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.width(12.dp))
                        Text("复制链接", style = MaterialTheme.typography.bodyLarge)
                    }
                }

                // 历史记录入口
                if (historyRepository != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showAddressBarSheet = false
                                addressBarSearchQuery = ""
                                showHistoryPopup = true
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.History, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.width(12.dp))
                        Text("历史记录", style = MaterialTheme.typography.bodyLarge)
                    }
                }

                // 书签搜索补全
                if (bookmarkSearchResults.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "书签匹配",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "共${bookmarkSearchResults.size}条",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(4.dp))

                    bookmarkSearchResults.forEach { bookmark ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    keyboardController?.hide()
                                    activeTabState?.加载(bookmark.url)
                                    showAddressBarSheet = false
                                    addressBarSearchQuery = ""
                                    bookmarkSearchResults = emptyList()
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Bookmark,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bookmark.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = bookmark.url,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // 搜索历史
                if (searchHistoryList.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "搜索历史",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "共${searchHistoryList.size}条",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(4.dp))

                    searchHistoryList.take(10).forEach { history ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    keyboardController?.hide()
                                    val query = history.keyword
                                    searchHistoryRepository?.let { repo ->
                                        kotlinx.coroutines.MainScope().launch {
                                            repo.insert(query)
                                        }
                                    }
                                    activeTabState?.加载(searchUrl(query))
                                    showAddressBarSheet = false
                                    addressBarSearchQuery = ""
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Search,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = history.keyword,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    searchHistoryRepository?.let { repo ->
                                        kotlinx.coroutines.MainScope().launch {
                                            repo.delete(history)
                                        }
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "删除",
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 清空历史确认对话框
    if (showClearHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearHistoryConfirm = false },
            title = { Text("清空历史记录") },
            text = { Text("确定要清空所有浏览历史记录吗？此操作不可撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    showClearHistoryConfirm = false
                    historyCoroutineScope.launch {
                        try {
                            historyRepository?.deleteAll()
                            Toast.makeText(context, "历史记录已清空", Toast.LENGTH_SHORT).show()
                        } catch (e: Exception) {
                            Toast.makeText(context, "清空失败: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }) {
                    Text("清空", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryConfirm = false }) { Text("取消") }
            }
        )
    }

    // ═══════════════════════════════════════════════════════════
    // Main Layout
    // ═══════════════════════════════════════════════════════════
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        Column(modifier = Modifier.fillMaxSize().then(if (!isFullscreen) Modifier.statusBarsPadding() else Modifier)) {
            // WebView content area
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxSize()) {
                tabs.forEach { tab ->
                    val isActive = tab.id == activeTabId
                    // 手势动画: 0=平滑(300ms淡入淡出), 1=翻页(300ms滑动), 2=无动画
                    val animatedAlpha by animateFloatAsState(
                        targetValue = if (isActive) 1f else 0f,
                        animationSpec = when (gestureAnimMode) {
                            1 -> tween(durationMillis = 300, easing = FastOutSlowInEasing) // 翻页也用300ms
                            2 -> tween(durationMillis = 0) // 无动画
                            else -> tween(durationMillis = 300, easing = FastOutSlowInEasing) // 平滑
                        },
                        label = "tabAlpha"
                    )
                    val animatedOffsetX by animateFloatAsState(
                        targetValue = when {
                            !isActive && gestureAnimMode == 1 -> {
                                // 翻页模式：非活跃tab向右偏移
                                val activeIndex = tabs.indexOfFirst { it.id == activeTabId }
                                val thisIndex = tabs.indexOfFirst { it.id == tab.id }
                                if (thisIndex > activeIndex) 300f else -300f
                            }
                            else -> 0f
                        },
                        animationSpec = when (gestureAnimMode) {
                            1 -> tween(durationMillis = 300, easing = FastOutSlowInEasing)
                            2 -> tween(durationMillis = 0)
                            else -> tween(durationMillis = 300, easing = FastOutSlowInEasing)
                        },
                        label = "tabOffset"
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = animatedAlpha
                                translationX = animatedOffsetX
                            }
                            .zIndex(if (isActive) 1f else 0f),
                    ) {
                        // 始终渲染 WebView，确保初始化
                        浏览框视图(
                            state = tab.state,
                            modifier = Modifier.fillMaxSize()
                        )
                        // 新标签页：URL 为空时叠加导航页面
                        if (tab.url.isEmpty() && tab.id == activeTabId) {
                            NavigationPage(
                                bookmarks = navigationBookmarks,
                                folders = navigationFolders,
                                searchEngines = navigationEngines,
                                searchHistory = searchHistoryList,
                                onOpenUrl = { url ->
                                    val idx = tabs.indexOfFirst { it.id == tab.id }
                                    if (idx >= 0) {
                                        tabs = tabs.toMutableList().also { it[idx] = it[idx].copy(url = url) }
                                    }
                                    tab.state.加载(url)
                                },
                                onEngineChanged = { engine ->
                                    // 切换搜索引擎时更新默认引擎
                                    searchEngineRepository?.let { repo ->
                                        kotlinx.coroutines.MainScope().launch {
                                            repo.clearDefault()
                                            repo.setDefault(engine.id)
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                // 菜单关闭后短暂拦截触摸，防止穿透到 WebView 触发页面事件
                if (menuDismissBlockUntil > System.currentTimeMillis()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            }
                    )
                }

                if (loadState == 浏览框加载状态.加载开始 || loadState == 浏览框加载状态.初始化) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                } // inner Box
            } // WebView content area

            // Progress bar (2dp) — Copper Accent with shimmer
            if (!isFullscreen) {
                Box(modifier = Modifier.height(2.dp).fillMaxWidth()) {
                    if (progress in 1..99) {
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = WhisperBorder
                        )
                    }
                }
            }

            // Find bar — between progress bar and bottom nav, above keyboard
            if (showFindBar) {
                LaunchedEffect(Unit) {
                    try { findBarFocusRequester.requestFocus() } catch (_: Exception) {}
                }
                val totalResults = activeTabState?.搜索结果总数 ?: 0
                val currentPos = activeTabState?.搜索结果当前位置 ?: 0
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = findQuery,
                            onValueChange = {
                                findQuery = it
                                if (it.isNotEmpty()) {
                                    activeTabState?.执行页面内容搜索(it)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(findBarFocusRequester)
                                .height(48.dp),
                            placeholder = {
                                Text(
                                    if (totalResults > 0) "$currentPos / $totalResults" else "查找内容",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall,
                            shape = MaterialTheme.shapes.small,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                cursorColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        IconButton(onClick = {
                            if (findQuery.isNotEmpty()) {
                                activeTabState?.查找下一个()
                            }
                        }) {
                            Icon(
                                Icons.Filled.KeyboardArrowDown,
                                "下一个",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = {
                            if (findQuery.isNotEmpty()) {
                                activeTabState?.查找上一个()
                            }
                        }) {
                            Icon(
                                Icons.Filled.KeyboardArrowUp,
                                "上一个",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = {
                            activeTabState?.关闭页面内容搜索()
                            findQuery = ""
                            showFindBar = false
                        }) {
                            Icon(
                                Icons.Filled.Close,
                                "关闭",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Bottom navigation bar (64dp) — hidden in fullscreen and find bar
            if (!isFullscreen && !showFindBar) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 0.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .height(56.dp)
                            .padding(horizontal = 4.dp)
                    ) {
                        BrowserToolbarButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            enabled = true,
                            onClick = {
                                if (activeTabState?.webview?.canGoBack() == true) {
                                    activeTabState?.webview?.goBack()
                                }
                                activeTabState?.更新导航状态()
                            }
                        )

                        BrowserToolbarButton(
                            icon = Icons.AutoMirrored.Filled.ArrowForward,
                            enabled = true,
                            onClick = {
                                if (activeTabState?.webview?.canGoForward() == true) {
                                    activeTabState?.webview?.goForward()
                                }
                                activeTabState?.更新导航状态()
                            }
                        )

                        // Address bar — pill shape
                        Surface(
                            modifier = Modifier
                                .weight(2f)
                                .fillMaxHeight()
                                .padding(horizontal = 6.dp, vertical = 8.dp)
                                .clip(RoundedCornerShape(20.dp)),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable { showAddressBarSheet = true }
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (currentUrl.startsWith("https://")) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                    contentDescription = "安全状态",
                                    modifier = Modifier.size(13.dp),
                                    tint = if (currentUrl.startsWith("https://")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (currentTitle.isNotEmpty()) currentTitle else currentUrl.removePrefix("https://").removePrefix("http://"),
                                    maxLines = 1,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 13.sp
                                    ),
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // 页面管理按钮（显示打开的页面数量）
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable { showPageManager = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tab,
                                contentDescription = "页面管理",
                                modifier = Modifier.size(22.dp),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                            // 页面数量角标
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(16.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "${tabs.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        BrowserToolbarButton(
                            icon = Icons.Filled.Menu,
                            enabled = true,
                            onClick = { showMenu = true }
                        )
                    }
                }
            }
        }

        // Fullscreen FAB
        if (isFullscreen) {
            FloatingActionButton(
                onClick = { showMenu = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(24.dp)
                    .size(48.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = PureSurface,
                shape = RoundedCornerShape(16.dp),
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp)
            ) {
                Icon(
                    Icons.Filled.Menu,
                    contentDescription = "菜单",
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════
// Browser Toolbar Button — 40dp touch target, circular
// ═══════════════════════════════════════════════════════════════

@Composable
private fun RowScope.BrowserToolbarButton(
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val contentColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)

    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(CircleShape)
            .then(
                if (enabled) Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    onClick = onClick
                ) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = contentColor
        )
    }
}

/**
 * 判断字符串是否像一个 URL
 */
private fun String.isLikelyUrl(): Boolean {
    val s = trim()
    if (s.isEmpty()) return false
    if (s.startsWith("http://", ignoreCase = true) || s.startsWith("https://", ignoreCase = true)) return true
    if (s.startsWith("localhost")) return true
    val urlPattern = Regex(
        """^[a-zA-Z0-9]([a-zA-Z0-9\-]*[a-zA-Z0-9])?(\.[a-zA-Z]{2,})+(:\d+)?(/\S*)?$"""
    )
    if (urlPattern.matches(s)) return true
    val ipv4Pattern = Regex("""^\d{1,3}\.\d{1,3}\.\d{1,3}\.\d{1,3}(:\d+)?(/\S*)?$""")
    if (ipv4Pattern.matches(s)) return true
    return false
}

// ═══════════════════════════════════════════════════════════
// New Tab Page — 居中搜索框 + 搜索历史
// ═══════════════════════════════════════════════════════════
@Composable
private fun NewTabPage(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    searchUrl: (String) -> String,
    defaultEngine: com.yunqian.bookmark.data.model.SearchEngine?,
    searchHistoryList: List<SearchHistory>,
    onDeleteHistory: (SearchHistory) -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    // 自动聚焦搜索框
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // 搜索框
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            placeholder = { Text("搜索或输入网址") },
            leadingIcon = {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "清除")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    if (searchQuery.isNotBlank()) {
                        keyboardController?.hide()
                        onSearch(searchUrl(searchQuery.trim()))
                    }
                }
            ),
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
        )

        // 搜索引擎提示
        Spacer(Modifier.height(8.dp))
        Text(
            text = "搜索引擎：${defaultEngine?.name ?: "百度"}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )

        // 搜索历史
        if (searchHistoryList.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "搜索历史",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "共${searchHistoryList.size}条",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(searchHistoryList.take(10), key = { it.id }) { history ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                keyboardController?.hide()
                                onSearch(searchUrl(history.keyword))
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = history.keyword,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onDeleteHistory(history) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "删除",
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}