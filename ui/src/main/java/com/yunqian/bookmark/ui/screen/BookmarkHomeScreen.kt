package com.yunqian.bookmark.ui.screen

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.yunqian.bookmark.data.model.Bookmark
import com.yunqian.bookmark.ui.LocalOpenBrowser
import com.yunqian.bookmark.ui.R
import com.yunqian.bookmark.ui.viewmodel.BookmarkHomeViewModel
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarkHomeScreen(
    viewModel: BookmarkHomeViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val openBrowser = LocalOpenBrowser.current
    var showRemoveControls by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("收藏书签 (${uiState.homeBookmarks.size})") },
                actions = {
                    IconButton(onClick = { viewModel.toggleLayout() }) {
                        Icon(
                            imageVector = if (uiState.isGridLayout) Icons.AutoMirrored.Filled.ViewList else Icons.Filled.GridView,
                            contentDescription = if (uiState.isGridLayout) "切换列表" else "切换网格"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (uiState.homeBookmarks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.StarOutline, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Text("暂无收藏书签", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("在书签管理页长按书签进行收藏", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else if (uiState.isGridLayout) {
            // Grid Layout (5 columns)
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(uiState.homeBookmarks, key = { it.id }) { bookmark ->
                    GridBookmarkCard(
                        bookmark = bookmark,
                        onClick = { openBrowser(bookmark.url) },
                        onRemove = { viewModel.toggleHomeBookmark(bookmark) },
                        showRemove = showRemoveControls,
                        onLongClick = { showRemoveControls = !showRemoveControls }
                    )
                }
            }
        } else {
            // List Layout
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 4.dp)) {
                items(uiState.homeBookmarks, key = { it.id }) { bookmark ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .combinedClickable(
                                onClick = { openBrowser(bookmark.url) },
                                onLongClick = { showRemoveControls = !showRemoveControls }
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Favicon: 仅使用本地缓存，无缓存显示占位图
                        val localFavicon = remember(bookmark.url, bookmark.faviconPath) {
                            if (bookmark.faviconPath.isNotEmpty()) {
                                val file = java.io.File(bookmark.faviconPath)
                                if (file.exists()) return@remember file
                            }
                            val localPath = com.yunqian.bookmark.data.util.FaviconManager.getLocalPath(context, bookmark.url)
                            if (localPath != null) java.io.File(localPath) else null
                        }

                        if (localFavicon != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(localFavicon)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                error = painterResource(R.drawable.ic_favicon_placeholder)
                            )
                        } else {
                            Icon(Icons.Filled.Star, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bookmark.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(bookmark.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (showRemoveControls) {
                            IconButton(onClick = { viewModel.toggleHomeBookmark(bookmark) }) {
                                Icon(Icons.Filled.Close, "取消收藏", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }
    } // Scaffold
}

@Composable
private fun GridBookmarkCard(bookmark: Bookmark, onClick: () -> Unit, onRemove: () -> Unit, showRemove: Boolean, onLongClick: () -> Unit) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            // Favicon: 仅使用本地缓存，无缓存显示地球占位图
            val localFavicon = remember(bookmark.url, bookmark.faviconPath) {
                if (bookmark.faviconPath.isNotEmpty()) {
                    val file = java.io.File(bookmark.faviconPath)
                    if (file.exists()) return@remember file
                }
                val localPath = com.yunqian.bookmark.data.util.FaviconManager.getLocalPath(context, bookmark.url)
                if (localPath != null) java.io.File(localPath) else null
            }

            if (localFavicon != null) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(localFavicon)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    error = painterResource(R.drawable.ic_favicon_placeholder)
                )
            } else {
                Text(bookmark.title.take(1), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(bookmark.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, fontSize = 11.sp)
        if (showRemove) {
            TextButton(onClick = onRemove, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(16.dp)) {
                Text("✕", fontSize = 9.sp, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
