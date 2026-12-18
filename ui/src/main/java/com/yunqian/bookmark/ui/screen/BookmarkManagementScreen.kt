package com.yunqian.bookmark.ui.screen

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import com.yunqian.bookmark.data.model.Bookmark
import com.yunqian.bookmark.data.model.Folder
import com.yunqian.bookmark.ui.LocalOpenBrowser
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.yunqian.bookmark.ui.viewmodel.BookmarkManagementViewModel
import com.yunqian.bookmark.ui.R
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarkManagementScreen(
    viewModel: BookmarkManagementViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val openBrowser = LocalOpenBrowser.current

    var searchQuery by remember { mutableStateOf(TextFieldValue("")) }
    var showAddFolderDialog by remember { mutableStateOf(false) }
    var showAddBookmarkDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showMoveDialog by remember { mutableStateOf(false) }
    var editingBookmark by remember { mutableStateOf<Bookmark?>(null) }
    var movingBookmark by remember { mutableStateOf<Bookmark?>(null) }
    var showSingleMoveDialog by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<Folder?>(null) }
    var sourceFilter by remember { mutableStateOf("") }
    var showSourceDropdown by remember { mutableStateOf(false) }
    var showStatusCodeDropdown by remember { mutableStateOf(false) }
    val expandedFolders = uiState.expandedFolders
    var detectFolderId by remember { mutableStateOf<Long?>(null) }
    val lazyListState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val allBookmarks = remember(uiState.bookmarksByFolder) { uiState.bookmarksByFolder.flatMap { it.value } }
    val sourceFiltered = remember(allBookmarks, sourceFilter) {
        if (sourceFilter.isEmpty()) allBookmarks else allBookmarks.filter { it.source == sourceFilter }
    }
    val filteredBookmarks = remember(sourceFiltered, uiState.invalidBookmarkIds, uiState.showInvalidOnly, uiState.statusCodeFilter, searchQuery.text) {
        var r = sourceFiltered
        if (uiState.showInvalidOnly) r = r.filter { it.id in uiState.invalidBookmarkIds }
        // 按状态码筛选
        if (uiState.statusCodeFilter != null) {
            r = r.filter { bm ->
                when (uiState.statusCodeFilter) {
                    200 -> bm.statusCode in 200..399
                    404 -> bm.statusCode == 404
                    0 -> bm.statusCode == 0
                    -1 -> bm.statusCode == -1
                    else -> bm.statusCode == uiState.statusCodeFilter
                }
            }
        }
        if (searchQuery.text.isNotBlank()) r = r.filter { it.title.contains(searchQuery.text, true) || it.url.contains(searchQuery.text, true) }
        r
    }
    // 根目录书签：folderId=0 或 folderId 不在已知文件夹中
    val rootBookmarks = remember(filteredBookmarks, uiState.folders) {
        val folderIds = uiState.folders.map { it.id }.toSet()
        filteredBookmarks.filter { it.folderId !in folderIds }
    }
    val bookmarksByFolder = remember(filteredBookmarks, uiState.folders) {
        val map = filteredBookmarks.groupBy { it.folderId }.toMutableMap()
        uiState.folders.forEach { f -> if (!map.containsKey(f.id)) map[f.id] = emptyList() }
        map
    }

    // 搜索时自动展开包含匹配书签的文件夹
    LaunchedEffect(searchQuery.text, uiState.folders) {
        if (searchQuery.text.isNotBlank() && filteredBookmarks.isNotEmpty()) {
            val folderIds = uiState.folders.map { it.id }.toSet()
            val foldersToExpand = mutableSetOf(-1L) // 始终展开"全部"
            // 查找包含匹配书签的文件夹
            for (bm in filteredBookmarks) {
                if (bm.folderId in folderIds) {
                    foldersToExpand.add(bm.folderId)
                }
            }
            // 通过 ViewModel 更新展开状态
            foldersToExpand.forEach { folderId ->
                if (folderId !in uiState.expandedFolders) {
                    viewModel.toggleFolderExpansion(folderId)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("书签管理") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                actions = {
                    // 一键折叠所有文件夹
                    val collapseTooltip = rememberTooltipState()
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text("折叠所有文件夹") } },
                        state = collapseTooltip
                    ) {
                        IconButton(onClick = { viewModel.collapseAllFolders() }) {
                            Icon(
                                Icons.Outlined.UnfoldLess,
                                "折叠所有文件夹",
                                modifier = Modifier.size(22.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    // 回到顶部
                    val scrollTooltip = rememberTooltipState()
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text("回到顶部") } },
                        state = scrollTooltip
                    ) {
                        IconButton(onClick = {
                            scope.launch { lazyListState.animateScrollToItem(0) }
                        }) {
                            Icon(
                                Icons.Filled.ArrowUpward,
                                "回到顶部",
                                modifier = Modifier.size(22.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        // Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            placeholder = { Text("搜索书签...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = { if (searchQuery.text.isNotEmpty()) IconButton(onClick = { searchQuery = TextFieldValue("") }) { Icon(Icons.Filled.Close, contentDescription = "清除") } },
            singleLine = true
        )

        Text("共 ${filteredBookmarks.size} 个书签", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp))

        // Toolbar: source filter + check invalid + actions
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            // Source filter dropdown
            Box {
                FilterChip(
                    selected = sourceFilter.isNotEmpty(),
                    onClick = { showSourceDropdown = true },
                    label = { Text(if (sourceFilter.isEmpty()) "全部来源" else sourceFilter, style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = { Icon(Icons.Filled.FilterList, null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.height(28.dp)
                )
                DropdownMenu(expanded = showSourceDropdown, onDismissRequest = { showSourceDropdown = false }) {
                    DropdownMenuItem(text = { Text("全部来源") }, onClick = { sourceFilter = ""; showSourceDropdown = false })
                    uiState.sources.forEach { src ->
                        DropdownMenuItem(text = { Text(src) }, onClick = { sourceFilter = src; showSourceDropdown = false })
                    }
                }
            }

            // Status code filter dropdown
            Box {
                val statusLabel = when (uiState.statusCodeFilter) {
                    200 -> "有效(2xx)"
                    404 -> "404"
                    0 -> "无响应"
                    -1 -> "其他错误"
                    else -> "全部状态"
                }
                FilterChip(
                    selected = uiState.statusCodeFilter != null,
                    onClick = { showStatusCodeDropdown = true },
                    label = { Text(statusLabel, style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = { Icon(Icons.Filled.SignalCellularAlt, null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.height(28.dp)
                )
                DropdownMenu(expanded = showStatusCodeDropdown, onDismissRequest = { showStatusCodeDropdown = false }) {
                    DropdownMenuItem(text = { Text("全部状态") }, onClick = { viewModel.setStatusCodeFilter(null); showStatusCodeDropdown = false })
                    DropdownMenuItem(text = { Text("有效 (2xx)") }, onClick = { viewModel.setStatusCodeFilter(200); showStatusCodeDropdown = false })
                    DropdownMenuItem(text = { Text("404 不存在") }, onClick = { viewModel.setStatusCodeFilter(404); showStatusCodeDropdown = false })
                    DropdownMenuItem(text = { Text("无响应 (超时/连接失败)") }, onClick = { viewModel.setStatusCodeFilter(0); showStatusCodeDropdown = false })
                    DropdownMenuItem(text = { Text("其他错误") }, onClick = { viewModel.setStatusCodeFilter(-1); showStatusCodeDropdown = false })
                }
            }

            // 在线检测 (短按=检测全部/选中，长按=检测选项)
            Box(
                modifier = Modifier.size(32.dp).combinedClickable(
                    onClick = { viewModel.checkInvalidBookmarks(context) },
                    onLongClick = { viewModel.showDetectionOptions() }
                ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Link, if (uiState.selectedBookmarks.isNotEmpty()) "检测选中" else "检测全部", tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
            }

            Spacer(Modifier.weight(1f))
            IconButton(onClick = { viewModel.toggleMultiSelectMode() }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.Checklist, "多选", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = { showAddFolderDialog = true }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.CreateNewFolder, "新建文件夹", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = { showAddBookmarkDialog = true }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.Add, "添加书签", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            }
        }

        // Tree bookmark list
        if (filteredBookmarks.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.Bookmarks, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Text("暂无书签", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            // Build folder tree with depth info
            val folderTree = remember(uiState.folders) {
                buildFolderTree(uiState.folders)
            }

            LazyColumn(state = lazyListState, modifier = Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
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
                            onClick = { viewModel.toggleFolderExpansion(node.folder.id) },
                            onLongClick = {
                                if (uiState.isMultiSelectMode) {
                                    val ids = fb.map { it.id }.toSet()
                                    viewModel.selectAllBookmarks(ids)
                                } else {
                                    editingFolder = node.folder; showEditDialog = true
                                }
                            },
                            onDetect = { viewModel.checkInvalidBookmarks(context, folderId = node.folder.id) }
                        )
                    }
                    if (node.folder.id in expandedFolders) {
                        // Show child folders first
                        node.children.forEach { child ->
                            val childFb = bookmarksByFolder[child.folder.id] ?: emptyList()
                            val childTotal = countAllDescendantBookmarks(child.folder.id, bookmarksByFolder, uiState.folders)
                            item(key = "folder_${child.folder.id}") {
                                FolderTreeItem(
                                    name = child.folder.name,
                                    count = childTotal,
                                    depth = child.depth,
                                    isExpanded = child.folder.id in expandedFolders,
                                    onClick = { viewModel.toggleFolderExpansion(child.folder.id) },
                                    onLongClick = {
                                        if (uiState.isMultiSelectMode) {
                                            val ids = childFb.map { it.id }.toSet()
                                            viewModel.selectAllBookmarks(ids)
                                        } else {
                                            editingFolder = child.folder; showEditDialog = true
                                        }
                                    },
                                    onDetect = { viewModel.checkInvalidBookmarks(context, folderId = child.folder.id) }
                                )
                            }
                            if (child.folder.id in expandedFolders) {
                                // Show grandchild folders
                                child.children.forEach { grandchild ->
                                    val gcFb = bookmarksByFolder[grandchild.folder.id] ?: emptyList()
                                    item(key = "folder_${grandchild.folder.id}") {
                                        FolderTreeItem(
                                            name = grandchild.folder.name,
                                            count = gcFb.size,
                                            depth = grandchild.depth,
                                            isExpanded = grandchild.folder.id in expandedFolders,
                                            onClick = { viewModel.toggleFolderExpansion(grandchild.folder.id) },
                                            onLongClick = {
                                                if (uiState.isMultiSelectMode) {
                                                    val ids = gcFb.map { it.id }.toSet()
                                                    viewModel.selectAllBookmarks(ids)
                                                } else {
                                                    editingFolder = grandchild.folder; showEditDialog = true
                                                }
                                            },
                                            onDetect = { viewModel.checkInvalidBookmarks(context, folderId = grandchild.folder.id) }
                                        )
                                    }
                                    if (grandchild.folder.id in expandedFolders) {
                                        items(gcFb, key = { "bm_${grandchild.folder.id}_${it.id}" }) { bookmark ->
                                            BookmarkTreeRow(bookmark, uiState.isMultiSelectMode, bookmark.id in uiState.selectedBookmarks, bookmark.id in uiState.invalidBookmarkIds,
                                                onClick = { if (uiState.isMultiSelectMode) viewModel.toggleBookmarkSelection(bookmark.id) else openBrowser(bookmark.url) },
                                                onLongClick = {
                                                    if (uiState.isMultiSelectMode) {
                                                        viewModel.toggleBookmarkSelection(bookmark.id)
                                                    } else {
                                                        editingBookmark = bookmark; showEditDialog = true
                                                    }
                                                },
                                                onMoveTo = { movingBookmark = bookmark; showSingleMoveDialog = true },
                                                onFaviconCached = { id, path -> viewModel.updateBookmarkFavicon(id, path) })
                                        }
                                    }
                                }
                                // Bookmarks directly in this child folder
                                items(childFb, key = { "bm_${child.folder.id}_${it.id}" }) { bookmark ->
                                    BookmarkTreeRow(bookmark, uiState.isMultiSelectMode, bookmark.id in uiState.selectedBookmarks, bookmark.id in uiState.invalidBookmarkIds,
                                        onClick = { if (uiState.isMultiSelectMode) viewModel.toggleBookmarkSelection(bookmark.id) else openBrowser(bookmark.url) },
                                        onLongClick = {
                                            if (uiState.isMultiSelectMode) {
                                                viewModel.toggleBookmarkSelection(bookmark.id)
                                            } else {
                                                editingBookmark = bookmark; showEditDialog = true
                                            }
                                        },
                                        onMoveTo = { movingBookmark = bookmark; showSingleMoveDialog = true },
                                        onFaviconCached = { id, path -> viewModel.updateBookmarkFavicon(id, path) })
                                }
                            }
                        }
                        // Bookmarks directly in this folder
                        items(fb, key = { "bm_${node.folder.id}_${it.id}" }) { bookmark ->
                            BookmarkTreeRow(bookmark, uiState.isMultiSelectMode, bookmark.id in uiState.selectedBookmarks, bookmark.id in uiState.invalidBookmarkIds,
                                onClick = { if (uiState.isMultiSelectMode) viewModel.toggleBookmarkSelection(bookmark.id) else openBrowser(bookmark.url) },
                                onLongClick = {
                                    if (uiState.isMultiSelectMode) {
                                        viewModel.toggleBookmarkSelection(bookmark.id)
                                    } else {
                                        editingBookmark = bookmark; showEditDialog = true
                                    }
                                },
                                onMoveTo = { movingBookmark = bookmark; showSingleMoveDialog = true },
                                onFaviconCached = { id, path -> viewModel.updateBookmarkFavicon(id, path) })
                        }
                    }
                }

                // Root-level bookmarks (根目录书签，直接显示)
                if (rootBookmarks.isNotEmpty()) {
                    items(rootBookmarks, key = { "bm_root_${it.id}" }) { bookmark ->
                        BookmarkTreeRow(bookmark, uiState.isMultiSelectMode, bookmark.id in uiState.selectedBookmarks, bookmark.id in uiState.invalidBookmarkIds,
                            onClick = { if (uiState.isMultiSelectMode) viewModel.toggleBookmarkSelection(bookmark.id) else openBrowser(bookmark.url) },
                            onLongClick = {
                                if (uiState.isMultiSelectMode) {
                                    viewModel.toggleBookmarkSelection(bookmark.id)
                                } else {
                                    editingBookmark = bookmark; showEditDialog = true
                                }
                            },
                            onMoveTo = { movingBookmark = bookmark; showSingleMoveDialog = true },
                            onFaviconCached = { id, path -> viewModel.updateBookmarkFavicon(id, path) })
                    }
                }
            }
        }

        // Bottom Action Bar (multi-select mode)
        if (uiState.isMultiSelectMode) {
            BottomActionBar(
                onCancel = { viewModel.toggleMultiSelectMode() },
                onSelectAll = { viewModel.selectAllBookmarks(filteredBookmarks.map { it.id }.toSet()) },
                onMove = { showMoveDialog = true },
                onDelete = { viewModel.deleteSelectedBookmarks() },
                selectedCount = uiState.selectedBookmarks.size
            )
        }
    }
    } // Scaffold

    // Add Folder Dialog
    if (showAddFolderDialog) {
        var name by remember { mutableStateOf(TextFieldValue("")) }
        AlertDialog(onDismissRequest = { showAddFolderDialog = false }, title = { Text("新建文件夹") }, text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("文件夹名称") }, singleLine = true) },
            confirmButton = { TextButton(onClick = { if (name.text.isNotBlank()) { viewModel.addFolder(name.text); showAddFolderDialog = false } }) { Text("确认") } },
            dismissButton = { TextButton(onClick = { showAddFolderDialog = false }) { Text("取消") } })
    }

    // Add Bookmark Dialog
    if (showAddBookmarkDialog) {
        var title by remember { mutableStateOf(TextFieldValue("")) }
        var url by remember { mutableStateOf(TextFieldValue("")) }
        var selFolder by remember { mutableStateOf(0L) }
        var expanded by remember { mutableStateOf(false) }
        AlertDialog(onDismissRequest = { showAddBookmarkDialog = false }, title = { Text("添加书签") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("标题") }, singleLine = true)
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("网址") }, singleLine = true, placeholder = { Text("https://") })
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                        OutlinedTextField(value = uiState.folders.find { it.id == selFolder }?.name ?: "未分类", onValueChange = {}, readOnly = true, label = { Text("文件夹") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }, modifier = Modifier.fillMaxWidth())
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            DropdownMenuItem(text = { Text("未分类") }, onClick = { selFolder = 0L; expanded = false })
                            uiState.folders.forEach { f -> DropdownMenuItem(text = { Text(f.name) }, onClick = { selFolder = f.id; expanded = false }) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { if (title.text.isNotBlank() && url.text.isNotBlank()) { viewModel.addBookmark(title.text, url.text, selFolder); showAddBookmarkDialog = false } }) { Text("确认") } },
            dismissButton = { TextButton(onClick = { showAddBookmarkDialog = false }) { Text("取消") } })
    }

    // Edit Dialog (bookmark or folder)
    if (showEditDialog) {
        if (editingFolder != null) {
            val folder = editingFolder!!
            var newName by remember { mutableStateOf(TextFieldValue(folder.name)) }
            AlertDialog(onDismissRequest = { showEditDialog = false }, title = { Text("编辑文件夹") },
                text = {
                    Column {
                        OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("文件夹名称") }, singleLine = true)
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { viewModel.deleteFolder(folder); showEditDialog = false }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                            Icon(Icons.Filled.Delete, null); Spacer(Modifier.width(4.dp)); Text("删除此文件夹")
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { if (newName.text.isNotBlank()) { viewModel.renameFolder(folder, newName.text); showEditDialog = false } }) { Text("保存") } },
                dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("取消") } })
        } else if (editingBookmark != null) {
            val bm = editingBookmark!!
            var et by remember { mutableStateOf(TextFieldValue(bm.title)) }
            var eu by remember { mutableStateOf(TextFieldValue(bm.url)) }
            var selectedFolderId by remember { mutableStateOf(bm.folderId) }
            var folderExpanded by remember { mutableStateOf(false) }
            AlertDialog(onDismissRequest = { showEditDialog = false }, title = { Text("编辑书签") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = et, onValueChange = { et = it }, label = { Text("标题") }, singleLine = true)
                        OutlinedTextField(value = eu, onValueChange = { eu = it }, label = { Text("网址") }, singleLine = true)
                        ExposedDropdownMenuBox(expanded = folderExpanded, onExpandedChange = { folderExpanded = it }) {
                            OutlinedTextField(
                                value = uiState.folders.find { it.id == selectedFolderId }?.name ?: "未分类",
                                onValueChange = {}, readOnly = true, label = { Text("文件夹") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = folderExpanded) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            ExposedDropdownMenu(expanded = folderExpanded, onDismissRequest = { folderExpanded = false }) {
                                DropdownMenuItem(text = { Text("未分类") }, onClick = { selectedFolderId = 0L; folderExpanded = false })
                                uiState.folders.forEach { f ->
                                    DropdownMenuItem(text = { Text(f.name) }, onClick = { selectedFolderId = f.id; folderExpanded = false })
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { viewModel.toggleHomeBookmark(bm); showEditDialog = false }) {
                                Icon(if (bm.isHomeBookmark) Icons.Filled.Star else Icons.Filled.StarOutline, null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (bm.isHomeBookmark) "取消收藏" else "收藏到首页")
                            }
                            TextButton(onClick = { viewModel.deleteBookmark(bm); showEditDialog = false }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                                Icon(Icons.Filled.Delete, null); Spacer(Modifier.width(4.dp)); Text("删除")
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { if (et.text.isNotBlank() && eu.text.isNotBlank()) { viewModel.editBookmark(bm, et.text, eu.text, selectedFolderId); showEditDialog = false } }) { Text("保存") } },
                dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("取消") } })
        }
    }

    // Move Dialog — 多层级文件夹树
    if (showMoveDialog) {
        var moveExpandedFolders by remember { mutableStateOf(setOf<Long>()) }
        val moveFolderTree = remember(uiState.folders) { buildFolderTree(uiState.folders) }

        AlertDialog(
            onDismissRequest = { showMoveDialog = false },
            title = { Text("移动到") },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                    // 未分类（根目录）
                    item(key = "move_root") {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                viewModel.moveSelectedBookmarks(0L)
                                showMoveDialog = false
                            }.padding(start = 0.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.FolderOff, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("未分类", style = MaterialTheme.typography.bodyMedium)
                        }
                        HorizontalDivider()
                    }
                    // 递归渲染文件夹树
                    fun LazyListScope.renderMoveTree(nodes: List<FolderTreeNode>) {
                        nodes.forEach { node ->
                            val depth = node.depth
                            val startPad = (depth * 20).dp
                            item(key = "move_folder_${node.folder.id}") {
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        viewModel.moveSelectedBookmarks(node.folder.id)
                                        showMoveDialog = false
                                    }.padding(start = startPad, end = 12.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (node.folder.id in moveExpandedFolders) Icons.Filled.FolderOpen else Icons.Filled.Folder,
                                        null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(node.folder.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    if (node.children.isNotEmpty()) {
                                        Icon(
                                            if (node.folder.id in moveExpandedFolders) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp).clickable {
                                                moveExpandedFolders = if (node.folder.id in moveExpandedFolders)
                                                    moveExpandedFolders - node.folder.id
                                                else
                                                    moveExpandedFolders + node.folder.id
                                            }
                                        )
                                    }
                                }
                                HorizontalDivider(modifier = Modifier.padding(start = (28 + depth * 20).dp))
                            }
                            if (node.folder.id in moveExpandedFolders) {
                                renderMoveTree(node.children)
                            }
                        }
                    }
                    renderMoveTree(moveFolderTree)
                }
            },
            confirmButton = { TextButton(onClick = { showMoveDialog = false }) { Text("取消") } }
        )
    }

    // Single Bookmark Move Dialog — 单个书签移动到文件夹
    if (showSingleMoveDialog && movingBookmark != null) {
        var singleMoveExpandedFolders by remember { mutableStateOf(setOf<Long>()) }
        val singleMoveFolderTree = remember(uiState.folders) { buildFolderTree(uiState.folders) }

        AlertDialog(
            onDismissRequest = { showSingleMoveDialog = false; movingBookmark = null },
            title = { Text("移动到") },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                    item(key = "single_move_root") {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                viewModel.moveBookmark(movingBookmark!!, 0L)
                                showSingleMoveDialog = false; movingBookmark = null
                            }.padding(start = 0.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.FolderOff, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("未分类", style = MaterialTheme.typography.bodyMedium)
                        }
                        HorizontalDivider()
                    }
                    fun LazyListScope.renderSingleMoveTree(nodes: List<FolderTreeNode>) {
                        nodes.forEach { node ->
                            val depth = node.depth
                            val startPad = (depth * 20).dp
                            item(key = "single_move_folder_${node.folder.id}") {
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        viewModel.moveBookmark(movingBookmark!!, node.folder.id)
                                        showSingleMoveDialog = false; movingBookmark = null
                                    }.padding(start = startPad, end = 12.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (node.folder.id in singleMoveExpandedFolders) Icons.Filled.FolderOpen else Icons.Filled.Folder,
                                        null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(node.folder.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    if (node.children.isNotEmpty()) {
                                        Icon(
                                            if (node.folder.id in singleMoveExpandedFolders) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp).clickable {
                                                singleMoveExpandedFolders = if (node.folder.id in singleMoveExpandedFolders)
                                                    singleMoveExpandedFolders - node.folder.id
                                                else
                                                    singleMoveExpandedFolders + node.folder.id
                                            }
                                        )
                                    }
                                }
                                HorizontalDivider(modifier = Modifier.padding(start = (28 + depth * 20).dp))
                            }
                            if (node.folder.id in singleMoveExpandedFolders) {
                                renderSingleMoveTree(node.children)
                            }
                        }
                    }
                    renderSingleMoveTree(singleMoveFolderTree)
                }
            },
            confirmButton = { TextButton(onClick = { showSingleMoveDialog = false; movingBookmark = null }) { Text("取消") } }
        )
    }

    // Progress dialog for URL checking + favicon download (unified)
    if (uiState.isCheckingUrls) {
        AlertDialog(
            onDismissRequest = { /* 阻止关闭 */ },
            title = { Text("正在检测书签...") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    LinearProgressIndicator(
                        progress = {
                            if (uiState.totalToCheck > 0)
                                uiState.checkedCount.toFloat() / uiState.totalToCheck
                            else 0f
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    val skipInfo = if (uiState.skippedCount > 0) "（跳过 ${uiState.skippedCount} 个）" else ""
                    val timeInfo = if (uiState.estimatedRemainingSeconds > 0) {
                        val min = uiState.estimatedRemainingSeconds / 60
                        val sec = uiState.estimatedRemainingSeconds % 60
                        if (min > 0) "  预计还需 ${min}分${sec}秒" else "  预计还需 ${sec}秒"
                    } else ""
                    Text(
                        "检测 ${uiState.checkedCount} / ${uiState.totalToCheck}$skipInfo",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (timeInfo.isNotEmpty()) {
                        Text(
                            timeInfo.trimStart(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (uiState.faviconDownloaded > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "图标 ${uiState.faviconDownloaded} 已下载",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.stopCheck() }) {
                    Text("停止", color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }

    // Detection options dialog
    if (uiState.showDetectionOptions) {
        var tempConcurrency by remember { mutableStateOf(uiState.detectionConcurrency.toString()) }
        var tempTimeout by remember { mutableStateOf(uiState.detectionTimeout.toString()) }
        var tempSkipChecked by remember { mutableStateOf(uiState.detectionSkipChecked) }
        AlertDialog(
            onDismissRequest = { viewModel.hideDetectionOptions() },
            title = { Text("检测选项") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("并发连接数", style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(
                        value = tempConcurrency,
                        onValueChange = { tempConcurrency = it.filter { c -> c.isDigit() } },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("5-50，默认20") }
                    )
                    Text("超时时间(秒)", style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(
                        value = tempTimeout,
                        onValueChange = { tempTimeout = it.filter { c -> c.isDigit() } },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("3-30，默认6") }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = tempSkipChecked, onCheckedChange = { tempSkipChecked = it })
                        Spacer(Modifier.width(8.dp))
                        Text("跳过已检测的书签（断点续传）", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (tempSkipChecked) {
                        Text(
                            "已检测过的书签（lastCheckTime > 0）将被跳过，点击「全部重新检测」可忽略此选项",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Row {
                    TextButton(onClick = {
                        val c = tempConcurrency.toIntOrNull() ?: 20
                        val t = tempTimeout.toIntOrNull() ?: 6
                        viewModel.setDetectionOptions(c, t, false)
                        viewModel.checkInvalidBookmarks(context)
                    }) { Text("全部重新检测") }
                    TextButton(onClick = {
                        val c = tempConcurrency.toIntOrNull() ?: 20
                        val t = tempTimeout.toIntOrNull() ?: 6
                        viewModel.setDetectionOptions(c, t, tempSkipChecked)
                        viewModel.checkInvalidBookmarks(context)
                    }) { Text("开始检测") }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.hideDetectionOptions() }) { Text("取消") }
            }
        )
    }

    // Messages
    uiState.error?.let { LaunchedEffect(it) { Toast.makeText(context, it, Toast.LENGTH_LONG).show(); viewModel.clearMessages() } }
    uiState.successMessage?.let { LaunchedEffect(it) { Toast.makeText(context, it, Toast.LENGTH_SHORT).show(); viewModel.clearMessages() } }

    // Title update dialog
    if (uiState.showTitleUpdateDialog && uiState.titleUpdates.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissTitleUpdates() },
            title = { Text("发现新标题") },
            text = {
                Column {
                    Text("以下 ${uiState.titleUpdates.size} 个书签的标题可更新：")
                    Spacer(Modifier.height(8.dp))
                    uiState.titleUpdates.entries.take(10).forEach { (id, newTitle) ->
                        val bm = uiState.bookmarksByFolder.flatMap { it.value }.find { it.id == id }
                        if (bm != null) {
                            Row(modifier = Modifier.padding(vertical = 2.dp)) {
                                Text("• ", style = MaterialTheme.typography.bodySmall)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${bm.title} → $newTitle", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    if (uiState.titleUpdates.size > 10) {
                        Text("...及其他 ${uiState.titleUpdates.size - 10} 个", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.applyTitleUpdates() }) {
                    Text("全部更新")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissTitleUpdates() }) {
                    Text("忽略")
                }
            }
        )
    }
}

@Composable
private fun BottomActionBar(
    onCancel: () -> Unit,
    onSelectAll: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    selectedCount: Int
) {
    Surface(shadowElevation = 8.dp) {
        Row(modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onCancel) { Text("取消") }
            TextButton(onClick = onSelectAll) { Text("全选") }
            TextButton(onClick = onMove, enabled = selectedCount > 0) { Text("移动($selectedCount)") }
            TextButton(onClick = onDelete, enabled = selectedCount > 0, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("删除($selectedCount)") }
        }
    }
}

@Composable
internal fun FolderTreeItem(
    name: String,
    count: Int,
    depth: Int = 0,
    isExpanded: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    onDetect: (() -> Unit)? = null
) {
    val startPadding = (12 + depth * 20).dp
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = startPadding, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (isExpanded) Icons.Filled.FolderOpen else Icons.Filled.Folder,
                null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text("$count", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(4.dp))
            if (isExpanded && onDetect != null && count > 0) {
                IconButton(onClick = onDetect, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Link, "检测此文件夹", tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                }
            }
            Icon(
                if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            if (onLongClick != null) {
                IconButton(onClick = onLongClick, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.MoreVert, "更多", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
    HorizontalDivider(modifier = Modifier.padding(start = (42 + depth * 20).dp))
}

@Composable
internal fun BookmarkTreeRow(bookmark: Bookmark, isMultiSelect: Boolean, isSelected: Boolean, isInvalid: Boolean, onClick: () -> Unit, onLongClick: () -> Unit, onMoveTo: (() -> Unit)? = null, onFaviconCached: ((Long, String) -> Unit)? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showMoreMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth()
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 内容区域：点击/长按操作
        Row(
            modifier = Modifier.weight(1f)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isMultiSelect) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onClick() },
                    modifier = Modifier.size(20.dp).padding(horizontal = 6.dp)
                )
                Spacer(Modifier.width(4.dp))
            }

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
                    modifier = Modifier.size(20.dp),
                    error = painterResource(R.drawable.ic_favicon_placeholder)
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_favicon_placeholder),
                    null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(bookmark.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(bookmark.url, style = MaterialTheme.typography.bodySmall, color = if (isInvalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (bookmark.statusCode != 0) {
                Spacer(Modifier.width(8.dp))
                val (bgColor, label) = when (bookmark.statusCode) {
                    in 200..299 -> MaterialTheme.colorScheme.tertiary to "${bookmark.statusCode}"
                    in 300..399 -> MaterialTheme.colorScheme.primary to "${bookmark.statusCode}"
                    in 400..499 -> MaterialTheme.colorScheme.secondary to "${bookmark.statusCode}"
                    in 500..599 -> MaterialTheme.colorScheme.error to "${bookmark.statusCode}"
                    -1 -> MaterialTheme.colorScheme.outline to "无响应"
                    else -> MaterialTheme.colorScheme.onSurfaceVariant to "${bookmark.statusCode}"
                }
                Surface(
                    color = bgColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        label,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = bgColor
                    )
                }
            }
            if (bookmark.isHomeBookmark) {
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Filled.Star, "已收藏", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            }
        }
        // "更多"按钮：在 combinedClickable 范围外，不受拦截
        if (!isMultiSelect) {
            Box {
                IconButton(onClick = { showMoreMenu = true }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.MoreVert, "更多", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("编辑名称和网址") },
                        leadingIcon = { Icon(Icons.Filled.Edit, null, modifier = Modifier.size(18.dp)) },
                        onClick = { showMoreMenu = false; onLongClick() }
                    )
                    if (onMoveTo != null) {
                        DropdownMenuItem(
                            text = { Text("移动到") },
                            leadingIcon = { Icon(Icons.Filled.DriveFileMove, null, modifier = Modifier.size(18.dp)) },
                            onClick = { showMoreMenu = false; onMoveTo() }
                        )
                    }
                }
            }
        }
    }
}

// ---- Multi-level folder tree helpers ----

internal data class FolderTreeNode(
    val folder: Folder,
    val depth: Int,
    val children: List<FolderTreeNode>
)

internal fun buildFolderTree(folders: List<Folder>): List<FolderTreeNode> {
    val childrenMap = folders.groupBy { it.parentId }
    fun buildNode(folder: Folder, depth: Int): FolderTreeNode {
        val children = (childrenMap[folder.id] ?: emptyList()).map { buildNode(it, depth + 1) }
        return FolderTreeNode(folder, depth, children)
    }
    return (childrenMap[0L] ?: emptyList()).map { buildNode(it, 0) }
}

internal fun countAllDescendantBookmarks(
    folderId: Long,
    bookmarksByFolder: Map<Long, List<Bookmark>>,
    allFolders: List<Folder>
): Int {
    val childrenMap = allFolders.groupBy { it.parentId }
    var count = (bookmarksByFolder[folderId] ?: emptyList()).size
    for (child in (childrenMap[folderId] ?: emptyList())) {
        count += countAllDescendantBookmarks(child.id, bookmarksByFolder, allFolders)
    }
    return count
}
