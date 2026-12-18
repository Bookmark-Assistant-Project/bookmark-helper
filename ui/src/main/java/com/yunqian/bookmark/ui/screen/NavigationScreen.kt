package com.yunqian.bookmark.ui.screen

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.yunqian.bookmark.ui.LocalOpenBrowser
import com.yunqian.bookmark.ui.browser.功能.浏览框.NavigationPage
import com.yunqian.bookmark.ui.viewmodel.NavigationViewModel
import org.koin.androidx.compose.koinViewModel

/**
 * 网址导航页 — 底部导航栏第4个Tab
 * 使用 ViewModel 持有数据，切换 tab 时不会重新加载
 */
@Composable
fun NavigationScreen(viewModel: NavigationViewModel = koinViewModel()) {
    val openBrowser = LocalOpenBrowser.current
    val uiState by viewModel.uiState.collectAsState()

    NavigationPage(
        bookmarks = uiState.bookmarks,
        folders = uiState.folders,
        searchEngines = uiState.engines,
        searchHistory = uiState.searchHistory,
        onOpenUrl = { url -> openBrowser(url) },
        onEngineChanged = { _ -> },
        modifier = Modifier.fillMaxSize().statusBarsPadding()
    )
}
