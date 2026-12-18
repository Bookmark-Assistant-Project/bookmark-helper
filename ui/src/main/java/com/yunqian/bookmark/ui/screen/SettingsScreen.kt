package com.yunqian.bookmark.ui.screen

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yunqian.bookmark.ui.R
import com.yunqian.bookmark.ui.settings.AppSettings
import com.yunqian.bookmark.ui.theme.AccentThemes
import com.yunqian.bookmark.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

// ── 设置页面状态 ──────────────────────────────────────────
private enum class SettingsPage {
    MAIN, GENERAL, DISPLAY, THEME_SELECTION, PRIVACY, DATA_MANAGEMENT, ABOUT, HELP
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit = {},
    onNavigateToImportExport: () -> Unit = {},
    onNavigateToOperationLog: () -> Unit = {},
    onNavigateToBackupRestore: () -> Unit = {},
    onNavigateToRuntimeLog: () -> Unit = {},
    onNavigateToUserAgreement: () -> Unit = {},
    viewModel: SettingsViewModel = koinViewModel()
) {
    var currentPage by remember { mutableStateOf(SettingsPage.MAIN) }

    BackHandler(enabled = currentPage != SettingsPage.MAIN) {
        currentPage = SettingsPage.MAIN
    }

    val pageTitle = when (currentPage) {
        SettingsPage.MAIN -> "设置"
        SettingsPage.GENERAL -> "通用设置"
        SettingsPage.DISPLAY -> "显示与偏好"
        SettingsPage.THEME_SELECTION -> "配色主题"
        SettingsPage.PRIVACY -> "安全与隐私"
        SettingsPage.DATA_MANAGEMENT -> "数据管理"
        SettingsPage.ABOUT -> "关于软件"
        SettingsPage.HELP -> "使用帮助"
    }

    AnimatedContent(
        targetState = currentPage,
        transitionSpec = {
            if (targetState == SettingsPage.MAIN) {
                slideInHorizontally { -it } togetherWith slideOutHorizontally { it }
            } else {
                slideInHorizontally { it } togetherWith slideOutHorizontally { -it }
            }
        },
        label = "settings_page_transition"
    ) { page ->
        when (page) {
            SettingsPage.MAIN -> MainSettingsPage(
                onBack = onBack,
                onNavigateToImportExport = onNavigateToImportExport,
                onNavigateToOperationLog = onNavigateToOperationLog,
                onNavigateToBackupRestore = onNavigateToBackupRestore,
                onNavigateToRuntimeLog = onNavigateToRuntimeLog,
                onNavigateToGeneral = { currentPage = SettingsPage.GENERAL },
                onNavigateToDisplay = { currentPage = SettingsPage.DISPLAY },
                onNavigateToPrivacy = { currentPage = SettingsPage.PRIVACY },
                onNavigateToDataManagement = { currentPage = SettingsPage.DATA_MANAGEMENT },
                onNavigateToAbout = { currentPage = SettingsPage.ABOUT },
                onNavigateToHelp = { currentPage = SettingsPage.HELP }
            )
            SettingsPage.GENERAL -> GeneralSettingsPage(
                onBack = { currentPage = SettingsPage.MAIN }
            )
            SettingsPage.DISPLAY -> DisplaySettingsPage(
                onBack = { currentPage = SettingsPage.MAIN },
                onNavigateToThemeSelection = { currentPage = SettingsPage.THEME_SELECTION }
            )
            SettingsPage.THEME_SELECTION -> ThemeSelectionPage(
                onBack = { currentPage = SettingsPage.DISPLAY }
            )
            SettingsPage.PRIVACY -> PrivacySettingsPage(
                onBack = { currentPage = SettingsPage.MAIN }
            )
            SettingsPage.DATA_MANAGEMENT -> DataManagementPage(
                onBack = { currentPage = SettingsPage.MAIN }
            )
            SettingsPage.ABOUT -> AboutSettingsPage(
                onBack = { currentPage = SettingsPage.MAIN },
                onNavigateToUserAgreement = onNavigateToUserAgreement
            )
            SettingsPage.HELP -> HelpSettingsPage(
                onBack = { currentPage = SettingsPage.MAIN }
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════
// 主设置页
// ═══════════════════════════════════════════════════════════
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainSettingsPage(
    onBack: () -> Unit,
    onNavigateToImportExport: () -> Unit,
    onNavigateToOperationLog: () -> Unit,
    onNavigateToBackupRestore: () -> Unit,
    onNavigateToRuntimeLog: () -> Unit,
    onNavigateToGeneral: () -> Unit,
    onNavigateToDisplay: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToDataManagement: () -> Unit,
    onNavigateToAbout: () -> Unit = {},
    onNavigateToHelp: () -> Unit = {}
) {
    val context = LocalContext.current
    val viewModel: SettingsViewModel = koinViewModel()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 设置分组
            SettingsGroup {
                SettingsNavItem(Icons.Filled.Tune, "通用设置", "UA标识、书签检测、搜索", onClick = onNavigateToGeneral)
                SettingsNavItem(Icons.Filled.Palette, "显示与偏好", "主题、字体、手势、滑屏", onClick = onNavigateToDisplay)
                SettingsNavItem(Icons.Filled.Security, "安全与隐私", "无痕模式、SSL检测", onClick = onNavigateToPrivacy)
            }

            Spacer(Modifier.height(8.dp))

            // 管理
            SettingsGroup(title = "管理") {
                SettingsNavItem(Icons.Filled.ImportExport, "导入导出", "导入或导出书签数据", onClick = onNavigateToImportExport)
                SettingsNavItem(Icons.Filled.Backup, "备份恢复", "备份和恢复书签数据", onClick = onNavigateToBackupRestore)
                SettingsNavItem(Icons.Filled.History, "操作日志", "查看操作记录和撤回", onClick = onNavigateToOperationLog)
            }

            Spacer(Modifier.height(8.dp))

            // 数据管理
            SettingsGroup(title = "数据管理") {
                SettingsNavItem(
                    icon = Icons.Filled.Storage,
                    title = "数据管理",
                    subtitle = "清除缓存、书签、历史等数据",
                    onClick = onNavigateToDataManagement
                )
            }

            Spacer(Modifier.height(8.dp))

            // 其它
            SettingsGroup(title = "其它") {
                SettingsNavItem(Icons.Filled.BugReport, "运行日志", "查看应用运行状态和错误信息", onClick = onNavigateToRuntimeLog)
                SettingsNavItem(Icons.Filled.HelpOutline, "使用帮助", "功能说明和操作指南", onClick = onNavigateToHelp)
                SettingsNavItem(Icons.Filled.Info, "关于软件", "版本信息", onClick = onNavigateToAbout)
            }

            Spacer(Modifier.height(16.dp))

            Text(
                "书签助手 v2.0.0",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════
// 通用设置
// ═══════════════════════════════════════════════════════════
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GeneralSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val ua by AppSettings.readUserAgent(context).collectAsState(initial = "")
    val desktopUa by AppSettings.readDesktopUserAgent(context).collectAsState(initial = "")
    val searchBookmark by AppSettings.readSearchCompleteBookmark(context).collectAsState(initial = true)
    val detectionPerformance by AppSettings.readDetectionPerformance(context).collectAsState(initial = 1)
    var showPerformanceMenu by remember { mutableStateOf(false) }

    var showUaDialog by remember { mutableStateOf(false) }
    var showDesktopUaDialog by remember { mutableStateOf(false) }
    var tempUa by remember(ua) { mutableStateOf(ua) }
    var tempDesktopUa by remember(desktopUa) { mutableStateOf(desktopUa) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("通用设置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // UA 设置
            SettingsGroup {
                SettingsClickableRow(
                    icon = Icons.Filled.PhoneAndroid,
                    title = "默认标识(UA)",
                    subtitle = if (ua.length > 50) ua.take(50) + "..." else ua.ifEmpty { "未设置" },
                    onClick = { tempUa = ua; showUaDialog = true }
                )
                SettingsClickableRow(
                    icon = Icons.Filled.Computer,
                    title = "电脑版标识",
                    subtitle = if (desktopUa.length > 50) desktopUa.take(50) + "..." else desktopUa.ifEmpty { "未设置" },
                    onClick = { tempDesktopUa = desktopUa; showDesktopUaDialog = true }
                )
            }

            // 下载
            SettingsGroup(title = "下载") {
                SettingsClickableRow(
                    icon = Icons.Filled.Folder,
                    title = "存储位置",
                    subtitle = AppSettings.getDefaultDownloadPath(),
                    onClick = {
                        val cb = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        cb.setPrimaryClip(android.content.ClipData.newPlainText("下载路径", AppSettings.getDefaultDownloadPath()))
                        Toast.makeText(context, "路径已复制", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            // 书签检测
            SettingsGroup(title = "书签检测") {
                val perfLabels = listOf("低性能（稳定，适合旧设备）", "中性能（推荐）", "高性能（快速，适合旗舰机）")
                val perfSubtitle = perfLabels.getOrElse(detectionPerformance) { perfLabels[1] }
                Box {
                    SettingsClickableRow(
                        icon = Icons.Filled.Speed,
                        title = "检测性能",
                        subtitle = perfSubtitle,
                        onClick = { showPerformanceMenu = true }
                    )
                    DropdownMenu(
                        expanded = showPerformanceMenu,
                        onDismissRequest = { showPerformanceMenu = false }
                    ) {
                        perfLabels.forEachIndexed { index, label ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        label,
                                        color = if (index == detectionPerformance) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    scope.launch { AppSettings.setDetectionPerformance(context, index) }
                                    showPerformanceMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // 搜索
            SettingsGroup(title = "搜索") {
                SettingsSwitchRow(
                    icon = Icons.Filled.Bookmark,
                    title = "输入补全-书签历史",
                    checked = searchBookmark,
                    onCheckedChange = { scope.launch { AppSettings.setSearchCompleteBookmark(context, it) } }
                )
            }

        }
    }

    // UA 编辑对话框
    if (showUaDialog) {
        AlertDialog(
            onDismissRequest = { showUaDialog = false },
            title = { Text("默认标识(UA)") },
            text = {
                OutlinedTextField(
                    value = tempUa,
                    onValueChange = { tempUa = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { AppSettings.setUserAgent(context, tempUa) }
                    showUaDialog = false
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showUaDialog = false }) { Text("取消") }
            }
        )
    }

    // 桌面版 UA 编辑对话框
    if (showDesktopUaDialog) {
        AlertDialog(
            onDismissRequest = { showDesktopUaDialog = false },
            title = { Text("电脑版标识") },
            text = {
                OutlinedTextField(
                    value = tempDesktopUa,
                    onValueChange = { tempDesktopUa = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { AppSettings.setDesktopUserAgent(context, tempDesktopUa) }
                    showDesktopUaDialog = false
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showDesktopUaDialog = false }) { Text("取消") }
            }
        )
    }
}

// ═══════════════════════════════════════════════════════════
// 显示与偏好
// ═══════════════════════════════════════════════════════════
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DisplaySettingsPage(onBack: () -> Unit, onNavigateToThemeSelection: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val themeMode by AppSettings.readThemeMode(context).collectAsState(initial = 0)
    val fullscreenMode by AppSettings.readFullscreenMode(context).collectAsState(initial = false)
    val fontScale by AppSettings.readFontScale(context).collectAsState(initial = 100)
    val noImageMode by AppSettings.readNoImageMode(context).collectAsState(initial = false)
    val gestureAnimation by AppSettings.readGestureAnimation(context).collectAsState(initial = 0)
    val swipeNavigation by AppSettings.readSwipeNavigation(context).collectAsState(initial = 0)
    val restoreLastSession by AppSettings.readRestoreLastSession(context).collectAsState(initial = false)

    var showThemeMenu by remember { mutableStateOf(false) }
    var showGestureMenu by remember { mutableStateOf(false) }
    var showSwipeMenu by remember { mutableStateOf(false) }
    var showFontMenu by remember { mutableStateOf(false) }

    val themeLabels = listOf("跟随系统", "浅色", "深色")
    val gestureLabels = listOf("平滑", "翻页", "无动画")
    val swipeLabels = listOf("智能识别", "反半屏", "边缘", "禁用")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("显示与偏好") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 主题
            SettingsGroup {
                Box {
                    SettingsClickableRow(
                        icon = Icons.Filled.DarkMode,
                        title = "外观模式",
                        subtitle = themeLabels.getOrElse(themeMode) { "跟随系统" },
                        onClick = { showThemeMenu = true }
                    )
                    DropdownMenu(expanded = showThemeMenu, onDismissRequest = { showThemeMenu = false }) {
                        themeLabels.forEachIndexed { index, label ->
                            DropdownMenuItem(
                                text = {
                                    Text(label, color = if (index == themeMode) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface)
                                },
                                onClick = {
                                    scope.launch { AppSettings.setThemeMode(context, index) }
                                    showThemeMenu = false
                                }
                            )
                        }
                    }
                }

                SettingsClickableRow(
                    icon = Icons.Filled.Palette,
                    title = "配色主题",
                    subtitle = "选择强调色",
                    onClick = onNavigateToThemeSelection
                )

                SettingsSwitchRow(
                    icon = Icons.Filled.Fullscreen,
                    title = "全屏模式",
                    checked = fullscreenMode,
                    onCheckedChange = { scope.launch { AppSettings.setFullscreenMode(context, it) } }
                )
            }

            // 网页
            SettingsGroup(title = "网页") {
                Box {
                    SettingsClickableRow(
                        icon = Icons.Filled.TextFields,
                        title = "字体缩放",
                        subtitle = "${fontScale}%",
                        onClick = { showFontMenu = true }
                    )
                    DropdownMenu(expanded = showFontMenu, onDismissRequest = { showFontMenu = false }) {
                        listOf(50, 75, 100, 125, 150, 175, 200).forEach { scale ->
                            DropdownMenuItem(
                                text = {
                                    Text("${scale}%", color = if (scale == fontScale) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface)
                                },
                                onClick = {
                                    scope.launch { AppSettings.setFontScale(context, scale) }
                                    showFontMenu = false
                                }
                            )
                        }
                    }
                }

                SettingsSwitchRow(
                    icon = Icons.Filled.ImageNotSupported,
                    title = "无图模式",
                    checked = noImageMode,
                    onCheckedChange = { scope.launch { AppSettings.setNoImageMode(context, it) } }
                )
            }

            // 偏好
            SettingsGroup(title = "偏好") {
                Box {
                    SettingsClickableRow(
                        icon = Icons.Filled.Animation,
                        title = "标签页切换动画",
                        subtitle = gestureLabels.getOrElse(gestureAnimation) { "平滑" },
                        onClick = { showGestureMenu = true }
                    )
                    DropdownMenu(expanded = showGestureMenu, onDismissRequest = { showGestureMenu = false }) {
                        gestureLabels.forEachIndexed { index, label ->
                            DropdownMenuItem(
                                text = {
                                    Text(label, color = if (index == gestureAnimation) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface)
                                },
                                onClick = {
                                    scope.launch { AppSettings.setGestureAnimation(context, index) }
                                    showGestureMenu = false
                                }
                            )
                        }
                    }
                }

                Box {
                    SettingsClickableRow(
                        icon = Icons.Filled.Swipe,
                        title = "滑屏前进后退",
                        subtitle = swipeLabels.getOrElse(swipeNavigation) { "智能识别" },
                        onClick = { showSwipeMenu = true }
                    )
                    DropdownMenu(expanded = showSwipeMenu, onDismissRequest = { showSwipeMenu = false }) {
                        swipeLabels.forEachIndexed { index, label ->
                            DropdownMenuItem(
                                text = {
                                    Text(label, color = if (index == swipeNavigation) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface)
                                },
                                onClick = {
                                    scope.launch { AppSettings.setSwipeNavigation(context, index) }
                                    showSwipeMenu = false
                                }
                            )
                        }
                    }
                }

                SettingsSwitchRow(
                    icon = Icons.Filled.Restore,
                    title = "启动时恢复上次页面",
                    checked = restoreLastSession,
                    onCheckedChange = { scope.launch { AppSettings.setRestoreLastSession(context, it) } }
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════
// 安全与隐私
// ═══════════════════════════════════════════════════════════
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrivacySettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val incognitoMode by AppSettings.readIncognitoMode(context).collectAsState(initial = false)
    val forceSsl by AppSettings.readForceSsl(context).collectAsState(initial = false)
    val webErrorWarning by AppSettings.readWebErrorWarning(context).collectAsState(initial = true)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("安全与隐私") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingsGroup {
                SettingsSwitchRow(
                    icon = Icons.Filled.VisibilityOff,
                    title = "无痕模式",
                    subtitle = "不保存浏览记录和缓存",
                    checked = incognitoMode,
                    onCheckedChange = { scope.launch { AppSettings.setIncognitoMode(context, it) } }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                SettingsSwitchRow(
                    icon = Icons.Filled.Lock,
                    title = "强制SSL安全检测",
                    subtitle = "自动升级HTTP连接为HTTPS",
                    checked = forceSsl,
                    onCheckedChange = { scope.launch { AppSettings.setForceSsl(context, it) } }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                SettingsSwitchRow(
                    icon = Icons.Filled.Warning,
                    title = "网页异常警示",
                    subtitle = "加载异常时弹出提示",
                    checked = webErrorWarning,
                    onCheckedChange = { scope.launch { AppSettings.setWebErrorWarning(context, it) } }
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════
// 数据管理
// ═══════════════════════════════════════════════════════════
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DataManagementPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val viewModel: SettingsViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showClearBookmarkDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showClearSearchHistoryDialog by remember { mutableStateOf(false) }
    var showClearAllDataDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }
    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    // 清除书签确认对话框
    if (showClearBookmarkDialog) {
        AlertDialog(
            onDismissRequest = { showClearBookmarkDialog = false },
            title = { Text("清除书签数据") },
            text = { Text("确定要删除所有书签和文件夹吗？此操作不可恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearBookmarkData()
                    showClearBookmarkDialog = false
                }) { Text("确定删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearBookmarkDialog = false }) { Text("取消") }
            }
        )
    }

    // 清除浏览历史确认对话框
    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text("清除浏览历史") },
            text = { Text("确定要删除所有浏览记录吗？此操作不可恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearHistory()
                    showClearHistoryDialog = false
                }) { Text("确定删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) { Text("取消") }
            }
        )
    }

    // 清除搜索历史确认对话框
    if (showClearSearchHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearSearchHistoryDialog = false },
            title = { Text("清除搜索历史") },
            text = { Text("确定要删除所有搜索关键词记录吗？此操作不可恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearSearchHistory()
                    showClearSearchHistoryDialog = false
                }) { Text("确定删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearSearchHistoryDialog = false }) { Text("取消") }
            }
        )
    }

    // 清除所有数据确认对话框
    if (showClearAllDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDataDialog = false },
            title = { Text("清除所有数据") },
            text = { Text("确定要删除所有用户数据吗？包括书签、历史、搜索记录、脚本和操作日志。此操作不可恢复！") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearAllUserData()
                    showClearAllDataDialog = false
                }) { Text("确定删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDataDialog = false }) { Text("取消") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("数据管理") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingsGroup(title = "缓存与排序") {
                SettingsClickableRow(
                    icon = Icons.Filled.Cached,
                    title = "清除缓存",
                    subtitle = "清除应用缓存和WebView缓存",
                    onClick = { viewModel.clearCache(context) }
                )
                SettingsClickableRow(
                    icon = Icons.Filled.Sort,
                    title = "重置菜单排序",
                    subtitle = "恢复浏览器菜单的默认排列",
                    onClick = { viewModel.resetMenuSorting(context) }
                )
            }

            SettingsGroup(title = "用户数据") {
                SettingsClickableRow(
                    icon = Icons.Filled.DeleteForever,
                    title = "清除书签数据",
                    subtitle = "删除所有书签和文件夹",
                    onClick = { showClearBookmarkDialog = true }
                )
                SettingsClickableRow(
                    icon = Icons.Filled.History,
                    title = "清除浏览历史",
                    subtitle = "删除所有浏览记录",
                    onClick = { showClearHistoryDialog = true }
                )
                SettingsClickableRow(
                    icon = Icons.Filled.Search,
                    title = "清除搜索历史",
                    subtitle = "删除所有搜索关键词记录",
                    onClick = { showClearSearchHistoryDialog = true }
                )
                SettingsClickableRow(
                    icon = Icons.Filled.RestartAlt,
                    title = "重置引导状态",
                    subtitle = "重置首次启动引导页，下次启动重新显示",
                    onClick = {
                        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                            .edit().putBoolean("user_agreed", false).apply()
                        scope.launch {
                            snackbarHostState.showSnackbar("已重置引导状态，重启应用后生效")
                        }
                    }
                )
            }

            SettingsGroup(title = "危险操作") {
                SettingsClickableRow(
                    icon = Icons.Filled.DeleteSweep,
                    title = "清除所有数据",
                    subtitle = "删除书签、历史、搜索、脚本、日志等全部用户数据",
                    onClick = { showClearAllDataDialog = true }
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                "提示：清除操作不可恢复，请谨慎操作",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════
// 通用组件
// ═══════════════════════════════════════════════════════════
@Composable
private fun SettingsGroup(
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (title != null) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
            }
            content()
        }
    }
}

@Composable
private fun SettingsNavItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsClickableRow(
    icon: ImageVector,
    title: String,
    subtitle: String = "",
    iconTint: Color = Color.Unspecified,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (iconTint != Color.Unspecified) iconTint else MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

// ═══════════════════════════════════════════════════════════
// 使用帮助
// ═══════════════════════════════════════════════════════════
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HelpSettingsPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val helpGroups = remember { HelpDataParser.parse(context) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("使用帮助") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (group in helpGroups) {
                SettingsGroup(title = group.title) {
                    for (item in group.items) {
                        HelpItem(title = item.title, content = item.content)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HelpItem(title: String, content: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(4.dp))
        Text(
            content,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ═══════════════════════════════════════════════════════════
// 关于软件
// ═══════════════════════════════════════════════════════════
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AboutSettingsPage(onBack: () -> Unit, onNavigateToUserAgreement: () -> Unit = {}) {
    val context = LocalContext.current
    val versionName = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "未知"
        } catch (_: Exception) { "未知" }
    }
    val versionCode = remember {
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode.toString()
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0).versionCode.toString()
            }
        } catch (_: Exception) { "未知" }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("关于软件") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(32.dp))

            Image(
                painter = painterResource(R.drawable.ic_logo),
                contentDescription = "APP Logo",
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Fit
            )

            Spacer(Modifier.height(16.dp))

            Text(
                "书签浏览器",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(4.dp))

            Text(
                "v$versionName ($versionCode)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "基于 MBrowser 架构，使用 Kotlin + Jetpack Compose 构建的书签管理浏览器",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
            )

            Spacer(Modifier.height(32.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    AboutInfoRow("包名", context.packageName)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    AboutInfoRow("最低支持", "Android 6.0 (API 23)")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    AboutInfoRow("目标版本", "Android 14 (API 34)")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    AboutInfoRow("构建工具", "Gradle 8.13 + Kotlin")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    AboutInfoRow("UI 框架", "Jetpack Compose + Material3")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    AboutInfoRow("数据库", "Room")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    AboutInfoRow("依赖注入", "Koin")
                }
            }

            Spacer(Modifier.height(24.dp))

            Text(
                "技术栈",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val libs = listOf(
                        "Jetpack Compose" to "声明式 UI 框架",
                        "Room" to "本地数据库",
                        "Koin" to "依赖注入",
                        "Ktor" to "网络请求",
                        "Retrofit / OkHttp" to "HTTP 客户端",
                        "Coil" to "图片加载",
                        "Jsoup" to "HTML 解析",
                        "Media3 / ExoPlayer" to "视频播放",
                        "ZXing" to "二维码扫描",
                        "CameraX" to "相机功能",
                        "Kotlinx Serialization" to "JSON 序列化"
                    )
                    libs.forEachIndexed { index, (name, desc) ->
                        AboutInfoRow(name, desc)
                        if (index < libs.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 6.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            Text(
                "更新日志",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val changelog = listOf(
                        "v2.0.0" to listOf(
                            "全新 Jetpack Compose UI 重构",
                            "多标签页浏览支持",
                            "书签导入导出功能增强",
                            "用户脚本系统"
                        ),
                        "v1.1.0" to listOf(
                            "书签有效性检测",
                            "桌面模式支持",
                            "无痕浏览模式",
                            "页内搜索功能"
                        ),
                        "v1.0.0" to listOf(
                            "初始版本发布",
                            "基础书签管理",
                            "多浏览器书签导入",
                            "书签分类和文件夹"
                        )
                    )
                    changelog.forEachIndexed { versionIndex, (version, changes) ->
                        Text(
                            version,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        changes.forEach { change ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, top = 2.dp)
                            ) {
                                Text(
                                    "• ",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    change,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (versionIndex < changelog.lastIndex) {
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // 用户协议链接
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onNavigateToUserAgreement()
                    },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "用户协议与隐私政策",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "查看完整的用户协议和隐私政策",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Text(
                "© ${java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)} BookmarkHelper",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))
        }
    }
}

// ═══════════════════════════════════════════════════════════
// 配色主题选择
// ═══════════════════════════════════════════════════════════
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeSelectionPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentAccentName by AppSettings.readAccentColor(context).collectAsState(initial = "")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("配色主题") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "选择应用强调色",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )

            SettingsGroup {
                AccentThemes.forEach { theme ->
                    val isSelected = theme.name == currentAccentName ||
                        (currentAccentName == "" && theme.name == "default")

                    SettingsClickableRow(
                        icon = Icons.Filled.Circle,
                        iconTint = theme.color,
                        title = theme.label,
                        subtitle = if (isSelected) "当前使用" else "",
                        onClick = {
                            scope.launch {
                                AppSettings.setAccentColor(context, theme.name)
                            }
                        }
                    )

                    if (theme != AccentThemes.last()) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════
// AboutInfoRow
// ═══════════════════════════════════════════════════════════
@Composable
private fun AboutInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
