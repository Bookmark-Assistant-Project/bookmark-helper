package com.yunqian.bookmark.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yunqian.bookmark.data.model.Bookmark
import com.yunqian.bookmark.ui.viewmodel.BookmarkManagementViewModel
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserBookmarkScreen(
    onBack: () -> Unit,
    onOpenBookmark: (String) -> Unit,
    viewModel: BookmarkManagementViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf<Bookmark?>(null) }
    var showEditDialog by remember { mutableStateOf<Bookmark?>(null) }
    var expandedFolders by remember { mutableStateOf(setOf(-1L)) }

    // 获取所有书签
    val allBookmarks = remember(uiState.bookmarksByFolder) {
        uiState.bookmarksByFolder.flatMap { it.value }
    }

    // 过滤书签
    val filteredBookmarks = remember(allBookmarks, searchQuery) {
        if (searchQuery.isBlank()) allBookmarks
        else allBookmarks.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
            it.url.contains(searchQuery, ignoreCase = true)
        }
    }

    // 根目录书签
    val rootBookmarks = remember(filteredBookmarks, uiState.folders) {
        val folderIds = uiState.folders.map { it.id }.toSet()
        filteredBookmarks.filter { it.folderId !in folderIds }
    }
    // 按文件夹分组
    val bookmarksByFolder = remember(filteredBookmarks, uiState.folders) {
        val map = filteredBookmarks.groupBy { it.folderId }.toMutableMap()
        uiState.folders.forEach { f -> if (!map.containsKey(f.id)) map[f.id] = emptyList() }
        map
    }

    // 构建文件夹树
    val folderTree = remember(uiState.folders) {
        buildFolderTree(uiState.folders)
    }

    // 搜索时自动展开包含匹配书签的文件夹
    LaunchedEffect(searchQuery, uiState.folders) {
        if (searchQuery.isNotBlank() && filteredBookmarks.isNotEmpty()) {
            val folderIds = uiState.folders.map { it.id }.toSet()
            val foldersToExpand = mutableSetOf(-1L)
            for (bm in filteredBookmarks) {
                if (bm.folderId in folderIds) {
                    foldersToExpand.add(bm.folderId)
                }
            }
            expandedFolders = foldersToExpand
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("书签") },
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
        ) {
            // 搜索栏
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("搜索书签...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium
            )

            // 书签数量
            Text(
                text = "共 ${filteredBookmarks.size} 个书签",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            // 文件夹树形书签列表
            if (filteredBookmarks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Bookmarks,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (searchQuery.isBlank()) "暂无书签" else "未找到匹配的书签",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    // Multi-level folders (文件夹置顶)
                    folderTree.forEach { node ->
                        val fb = bookmarksByFolder[node.folder.id] ?: emptyList()
                        val totalInFolder = countAllDescendantBookmarks(node.folder.id, bookmarksByFolder, uiState.folders)
                        item(key = "folder_${node.folder.id}") {
                            FolderTreeItem(
                                name = node.folder.name,
                                count = totalInFolder,
                                depth = node.depth,
                                isExpanded = node.folder.id in expandedFolders,
                                onClick = {
                                    expandedFolders = if (node.folder.id in expandedFolders) expandedFolders - node.folder.id else expandedFolders + node.folder.id
                                },
                                onLongClick = null
                            )
                        }
                        if (node.folder.id in expandedFolders) {
                            // 子文件夹
                            node.children.forEach { child ->
                                val childFb = bookmarksByFolder[child.folder.id] ?: emptyList()
                                val childTotal = countAllDescendantBookmarks(child.folder.id, bookmarksByFolder, uiState.folders)
                                item(key = "folder_${child.folder.id}") {
                                    FolderTreeItem(
                                        name = child.folder.name,
                                        count = childTotal,
                                        depth = child.depth,
                                        isExpanded = child.folder.id in expandedFolders,
                                        onClick = {
                                            expandedFolders = if (child.folder.id in expandedFolders) expandedFolders - child.folder.id else expandedFolders + child.folder.id
                                        },
                                        onLongClick = null
                                    )
                                }
                                if (child.folder.id in expandedFolders) {
                                    // 孙文件夹
                                    child.children.forEach { grandchild ->
                                        val gcFb = bookmarksByFolder[grandchild.folder.id] ?: emptyList()
                                        item(key = "folder_${grandchild.folder.id}") {
                                            FolderTreeItem(
                                                name = grandchild.folder.name,
                                                count = gcFb.size,
                                                depth = grandchild.depth,
                                                isExpanded = grandchild.folder.id in expandedFolders,
                                                onClick = {
                                                    expandedFolders = if (grandchild.folder.id in expandedFolders) expandedFolders - grandchild.folder.id else expandedFolders + grandchild.folder.id
                                                },
                                                onLongClick = null
                                            )
                                        }
                                        if (grandchild.folder.id in expandedFolders) {
                                            items(gcFb, key = { "bm_gc_${it.id}" }) { bookmark ->
                                                BookmarkTreeRow(
                                                    bookmark = bookmark,
                                                    isMultiSelect = false,
                                                    isSelected = false,
                                                    isInvalid = false,
                                                    onClick = { onOpenBookmark(bookmark.url) },
                                                    onLongClick = { showEditDialog = bookmark }
                                                )
                                            }
                                        }
                                    }
                                    // 子文件夹内的书签
                                    if (childFb.isNotEmpty()) {
                                        items(childFb, key = { "bm_c_${it.id}" }) { bookmark ->
                                            BookmarkTreeRow(
                                                bookmark = bookmark,
                                                isMultiSelect = false,
                                                isSelected = false,
                                                isInvalid = false,
                                                onClick = { onOpenBookmark(bookmark.url) },
                                                onLongClick = { showEditDialog = bookmark }
                                            )
                                        }
                                    }
                                }
                            }
                            // 当前文件夹内的书签
                            if (fb.isNotEmpty()) {
                                items(fb, key = { "bm_f_${it.id}" }) { bookmark ->
                                    BookmarkTreeRow(
                                        bookmark = bookmark,
                                        isMultiSelect = false,
                                        isSelected = false,
                                        isInvalid = false,
                                        onClick = { onOpenBookmark(bookmark.url) },
                                        onLongClick = { showEditDialog = bookmark }
                                    )
                                }
                            }
                        }
                    }

                    // Root-level bookmarks (根目录书签，直接显示)
                    if (rootBookmarks.isNotEmpty()) {
                        items(rootBookmarks, key = { "bm_root_${it.id}" }) { bookmark ->
                            BookmarkTreeRow(
                                bookmark = bookmark,
                                isMultiSelect = false,
                                isSelected = false,
                                isInvalid = false,
                                onClick = { onOpenBookmark(bookmark.url) },
                                onLongClick = { showEditDialog = bookmark }
                            )
                        }
                    }

                    // "全部" folder (at end for overview)
                    item(key = "folder_all") {
                        FolderTreeItem(
                            name = "全部",
                            count = filteredBookmarks.size,
                            depth = 0,
                            isExpanded = -1L in expandedFolders,
                            onClick = {
                                expandedFolders = if (-1L in expandedFolders) expandedFolders - (-1L) else expandedFolders + (-1L)
                            },
                            onLongClick = null
                        )
                    }
                    if (-1L in expandedFolders) {
                        items(filteredBookmarks, key = { "bm_all_${it.id}" }) { bookmark ->
                            BookmarkTreeRow(
                                bookmark = bookmark,
                                isMultiSelect = false,
                                isSelected = false,
                                isInvalid = false,
                                onClick = { onOpenBookmark(bookmark.url) },
                                onLongClick = { showEditDialog = bookmark }
                            )
                        }
                    }
                }
            }
        }
    }

    // 删除确认对话框
    showDeleteDialog?.let { bookmark ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("删除书签") },
            text = { Text("确定要删除「${bookmark.title}」吗？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteBookmark(bookmark)
                        showDeleteDialog = null
                    }
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) {
                    Text("取消")
                }
            }
        )
    }

    // 长按编辑/删除对话框
    showEditDialog?.let { bookmark ->
        AlertDialog(
            onDismissRequest = { showEditDialog = null },
            title = { Text(bookmark.title.ifEmpty { "书签" }) },
            text = {
                Column {
                    Text(
                        text = bookmark.url,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onOpenBookmark(bookmark.url)
                    showEditDialog = null
                }) {
                    Text("打开", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showDeleteDialog = bookmark
                        showEditDialog = null
                    }) {
                        Text("删除", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = { showEditDialog = null }) {
                        Text("取消")
                    }
                }
            }
        )
    }
}
