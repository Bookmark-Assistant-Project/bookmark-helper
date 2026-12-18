package com.yunqian.bookmark.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.yunqian.bookmark.ui.component.BottomNavigationBar
import com.yunqian.bookmark.ui.di.appModule
import com.yunqian.bookmark.ui.browser.BrowserScreenNew
import com.yunqian.bookmark.ui.screen.*
import com.yunqian.bookmark.ui.theme.AppTheme
import com.yunqian.bookmark.ui.theme.BookmarkHelperTheme
import com.yunqian.bookmark.ui.theme.LocalAccentColor
import com.yunqian.bookmark.ui.theme.LocalAppTheme
import com.yunqian.bookmark.ui.theme.accentColorByName
import com.yunqian.bookmark.ui.settings.AppSettings
import com.yunqian.bookmark.ui.util.AppLogger
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import org.koin.core.context.startKoin
import com.yunqian.bookmark.data.repository.HistoryRepository
import com.yunqian.bookmark.data.repository.SearchHistoryRepository
import com.yunqian.bookmark.data.repository.SearchEngineRepository
import com.yunqian.bookmark.ui.download.AppDownloadManager
import com.yunqian.bookmark.ui.download.DownloadScreen

// 路由定义
object Routes {
    const val FIRST_LAUNCH = "first_launch"
    const val MAIN = "main"
    const val BROWSER = "browser/{url}"
    const val IMPORT_EXPORT = "import_export"
    const val OPERATION_LOG = "operation_log"
    const val BACKUP_RESTORE = "backup_restore"
    const val RUNTIME_LOG = "runtime_log"
    const val DOWNLOADS = "downloads"
    const val SETTINGS = "settings"
    const val USER_SCRIPTS = "user_scripts"
    const val BROWSER_BOOKMARKS = "browser_bookmarks"
    const val USER_AGREEMENT = "user_agreement"

    fun browser(url: String) = "browser/${java.net.URLEncoder.encode(url, "UTF-8")}"
}

val LocalOpenBrowser = staticCompositionLocalOf<(String) -> Unit> { {} }

@Composable
fun BookmarkHelperApp() {
    val context = LocalContext.current
    val themeMode by AppSettings.readThemeMode(context).collectAsState(initial = 0)
    val accentColorName by AppSettings.readAccentColor(context).collectAsState(initial = "")
    val appTheme = remember(themeMode) {
        mutableStateOf(when (themeMode) {
            1 -> AppTheme.Light
            2 -> AppTheme.Dark
            else -> AppTheme.SystemDefault
        })
    }
    val accentColor = remember(accentColorName) {
        mutableStateOf(accentColorByName(accentColorName))
    }
    val downloadManager = remember { AppDownloadManager(context) }

    // 初始化 Koin
    var koinStarted by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!koinStarted) {
            AppLogger.init(context)
            try {
                startKoin {
                    androidLogger(org.koin.core.logger.Level.ERROR)
                    androidContext(context)
                    modules(listOf(appModule))
                }
            } catch (_: Exception) {}
            koinStarted = true
        }
    }

    if (!koinStarted) {
        val isDark = when (themeMode) {
            1 -> false
            2 -> true
            else -> isSystemInDarkTheme()
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isDark) Color(0xFF1C1C1E) else Color(0xFFFAFAFA)),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val showFirstLaunch = remember { isFirstLaunch(context) }
    val navController = rememberNavController()
    val restoreSession by AppSettings.readRestoreLastSession(context).collectAsState(initial = false)
    val historyRepository: HistoryRepository = koinInject()
    val openBrowser: (String) -> Unit = { url ->
        val targetUrl = if (url.isEmpty() && restoreSession) {
            kotlinx.coroutines.runBlocking { historyRepository.getLastVisitedUrl() } ?: ""
        } else url
        navController.navigate(Routes.browser(targetUrl))
    }

    CompositionLocalProvider(
        LocalAppTheme provides appTheme.value,
        LocalAccentColor provides accentColor.value,
        LocalOpenBrowser provides openBrowser
    ) {
        BookmarkHelperTheme(appTheme = appTheme.value, accentColor = accentColor.value) {
            NavHost(
                navController = navController,
                startDestination = if (showFirstLaunch) Routes.FIRST_LAUNCH else Routes.MAIN
            ) {
                composable(Routes.FIRST_LAUNCH) {
                    FirstLaunchScreen(onAgreed = {
                        setAgreed(context)
                        navController.navigate(Routes.MAIN) {
                            popUpTo(Routes.FIRST_LAUNCH) { inclusive = true }
                        }
                    })
                }

                composable(Routes.MAIN) {
                    MainScreen(
                        onNavigateToBrowser = { url -> navController.navigate(Routes.browser(url)) },
                        onNavigateToImportExport = { navController.navigate(Routes.IMPORT_EXPORT) },
                        onNavigateToOperationLog = { navController.navigate(Routes.OPERATION_LOG) },
                        onNavigateToBackupRestore = { navController.navigate(Routes.BACKUP_RESTORE) },
                        onNavigateToRuntimeLog = { navController.navigate(Routes.RUNTIME_LOG) },
                        onNavigateToUserAgreement = { navController.navigate(Routes.USER_AGREEMENT) }
                    )
                }

                composable(
                    route = Routes.BROWSER,
                    arguments = listOf(navArgument("url") { type = NavType.StringType })
                ) { backStackEntry ->
                    val encodedUrl = backStackEntry.arguments?.getString("url") ?: ""
                    val url = java.net.URLDecoder.decode(encodedUrl, "UTF-8")
                    val viewModel: com.yunqian.bookmark.ui.viewmodel.BookmarkManagementViewModel = koinViewModel()
                    val historyRepository: HistoryRepository = koinInject()
                    val searchHistoryRepository: SearchHistoryRepository = koinInject()
                    val searchEngineRepository: SearchEngineRepository = koinInject()

                    BrowserScreenNew(
                        startUrl = url,
                        onBack = {
                            // 返回首页：弹出所有浏览器页面回到主页
                            navController.popBackStack(Routes.MAIN, false)
                        },
                        onNavigateToBookmarks = {
                            navController.popBackStack()
                            navController.navigate(Routes.MAIN)
                        },
                        onNavigateToDownloads = {
                            navController.navigate(Routes.DOWNLOADS)
                        },
                        onNavigateToSettings = {
                            navController.navigate(Routes.SETTINGS)
                        },
                        onNavigateToScripts = {
                            navController.navigate(Routes.USER_SCRIPTS)
                        },
                        onNavigateToBrowserBookmarks = {
                            navController.navigate(Routes.BROWSER_BOOKMARKS)
                        },
                        onAddBookmark = { title, bmUrl, folderId ->
                            viewModel.addBookmark(title, bmUrl, folderId)
                        },
                        onAddToFavorites = { title, bmUrl ->
                            viewModel.addToFavorites(title, bmUrl)
                        },
                        onGetFolders = {
                            viewModel.uiState.value.folders.map { it.id to it.name }
                        },
                        historyRepository = historyRepository,
                        searchHistoryRepository = searchHistoryRepository,
                        searchEngineRepository = searchEngineRepository,
                        downloadManager = downloadManager,
                        userScriptViewModel = koinViewModel()
                    )
                }

                composable(Routes.IMPORT_EXPORT) {
                    ImportExportScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.OPERATION_LOG) {
                    OperationLogScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.BACKUP_RESTORE) {
                    BackupRestoreScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.RUNTIME_LOG) {
                    RuntimeLogScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.DOWNLOADS) {
                    DownloadScreen(
                        onBack = { navController.popBackStack() },
                        downloadManager = downloadManager
                    )
                }

                composable(Routes.USER_SCRIPTS) {
                    val userScriptViewModel: com.yunqian.bookmark.ui.viewmodel.UserScriptViewModel = koinViewModel()
                    UserScriptScreen(
                        viewModel = userScriptViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        onBack = { navController.popBackStack() },
                        onNavigateToImportExport = { navController.navigate(Routes.IMPORT_EXPORT) },
                        onNavigateToOperationLog = { navController.navigate(Routes.OPERATION_LOG) },
                        onNavigateToBackupRestore = { navController.navigate(Routes.BACKUP_RESTORE) },
                        onNavigateToRuntimeLog = { navController.navigate(Routes.RUNTIME_LOG) },
                        onNavigateToUserAgreement = { navController.navigate(Routes.USER_AGREEMENT) }
                    )
                }

                composable(Routes.USER_AGREEMENT) {
                    UserAgreementScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.BROWSER_BOOKMARKS) {
                    BrowserBookmarkScreen(
                        onBack = { navController.popBackStack() },
                        onOpenBookmark = { url ->
                            navController.popBackStack()
                            navController.navigate(Routes.browser(url))
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScreen(
    onNavigateToBrowser: (String) -> Unit,
    onNavigateToImportExport: () -> Unit,
    onNavigateToOperationLog: () -> Unit,
    onNavigateToBackupRestore: () -> Unit,
    onNavigateToRuntimeLog: () -> Unit,
    onNavigateToUserAgreement: () -> Unit = {}
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    val coroutineScope = rememberCoroutineScope()
    val selectedTab = pagerState.currentPage

    CompositionLocalProvider(LocalOpenBrowser provides onNavigateToBrowser) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                BottomNavigationBar(selectedIndex = selectedTab) { index ->
                    coroutineScope.launch { pagerState.animateScrollToPage(index) }
                }
            }
        ) { paddingValues ->
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.padding(paddingValues)
            ) { page ->
                when (page) {
                    0 -> NavigationScreen()
                    1 -> BookmarkManagementScreen()
                    2 -> BookmarkHomeScreen()
                    3 -> SettingsScreen(
                        onBack = {},
                        onNavigateToImportExport = onNavigateToImportExport,
                        onNavigateToOperationLog = onNavigateToOperationLog,
                        onNavigateToBackupRestore = onNavigateToBackupRestore,
                        onNavigateToRuntimeLog = onNavigateToRuntimeLog,
                        onNavigateToUserAgreement = onNavigateToUserAgreement
                    )
                }
            }
        }
    }
}
