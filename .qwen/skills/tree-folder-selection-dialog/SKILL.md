---
name: tree-folder-selection-dialog
description: Compose 多层级文件夹树形结构选择弹窗（支持递归渲染和展开/折叠）
source: auto-sight
---

## 场景

书签管理中需要"移动到"功能，用户选择目标文件夹。文件夹支持多级嵌套，需要树形结构展示。

## 数据模型

```kotlin
data class Folder(
    val id: Long,
    val name: String,
    val parentId: Long? = null  // null 表示根目录
)

// 构建树形结构
data class FolderTreeNode(
    val folder: Folder,
    val children: List<FolderTreeNode> = emptyList()
)
```

## 核心实现

### 1. 构建文件夹树

```kotlin
fun buildFolderTree(folders: List<Folder>): List<FolderTreeNode> {
    val folderMap = folders.associateBy { it.id }
    val childrenMap = folders.groupBy { it.parentId }
    
    fun buildNode(folder: Folder): FolderTreeNode {
        val children = childrenMap[folder.id]?.map { buildNode(it) } ?: emptyList()
        return FolderTreeNode(folder, children)
    }
    
    // 从根目录开始
    return childrenMap[null]?.map { buildNode(it) } ?: emptyList()
}
```

### 2. LazyColumn 树形渲染扩展

```kotlin
// LazyListScope 扩展函数
fun LazyListScope.treeFolderItems(
    nodes: List<FolderTreeNode>,
    expandedIds: Set<Long>,
    selectedId: Long?,
    onToggle: (Long) -> Unit,
    onSelect: (Long) -> Unit,
    depth: Int = 0
) {
    nodes.forEach { node ->
        val isExpanded = node.folder.id in expandedIds
        val hasChildren = node.children.isNotEmpty()
        
        item(key = "folder_${node.folder.id}") {
            FolderTreeItem(
                folder = node.folder,
                depth = depth,
                isExpanded = isExpanded,
                hasChildren = hasChildren,
                isSelected = node.folder.id == selectedId,
                onToggle = { onToggle(node.folder.id) },
                onSelect = { onSelect(node.folder.id) }
            )
        }
        
        // 递归渲染子节点
        if (isExpanded && hasChildren) {
            treeFolderItems(
                nodes = node.children,
                expandedIds = expandedIds,
                selectedId = selectedId,
                onToggle = onToggle,
                onSelect = onSelect,
                depth = depth + 1
            )
        }
    }
}

// 文件夹项 UI
@Composable
fun FolderTreeItem(
    folder: Folder,
    depth: Int,
    isExpanded: Boolean,
    hasChildren: Boolean,
    isSelected: Boolean,
    onToggle: () -> Unit,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (16 * depth).dp)
            .clickable { onSelect() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 展开/折叠箭头
        if (hasChildren) {
            IconButton(onClick = onToggle, modifier = Modifier.size(24.dp)) {
                Icon(
                    if (isExpanded) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.width(24.dp))
        }
        
        // 文件夹图标
        Icon(
            if (isExpanded) Icons.Default.FolderOpen else Icons.Default.Folder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.width(8.dp))
        
        // 文件夹名称
        Text(
            text = folder.name,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        
        // 选中标记
        if (isSelected) {
            Icon(
                Icons.Default.Check,
                contentDescription = "已选择",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}
```

### 3. 弹窗完整实现

```kotlin
@Composable
fun MoveToFolderDialog(
    folders: List<Folder>,
    selectedFolderId: Long?,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val folderTree = remember(folders) { buildFolderTree(folders) }
    var expandedIds by remember { mutableStateOf(setOf<Long>()) }
    var currentSelectedId by remember { mutableStateOf(selectedFolderId) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("移动到") },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
            ) {
                // 根目录选项
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { currentSelectedId = null }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Home, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("根目录", style = MaterialTheme.typography.bodyLarge)
                        if (currentSelectedId == null) {
                            Spacer(modifier = Modifier.weight(1f))
                            Icon(Icons.Default.Check, contentDescription = "已选择")
                        }
                    }
                }
                
                // 文件夹树
                treeFolderItems(
                    nodes = folderTree,
                    expandedIds = expandedIds,
                    selectedId = currentSelectedId,
                    onToggle = { id ->
                        expandedIds = if (id in expandedIds) expandedIds - id
                                     else expandedIds + id
                    },
                    onSelect = { currentSelectedId = it }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    currentSelectedId?.let { onConfirm(it) }
                },
                enabled = currentSelectedId != null
            ) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
```

## 使用方式

```kotlin
var showMoveDialog by remember { mutableStateOf(false) }
var movingBookmark by remember { mutableStateOf<Bookmark?>(null) }

// 触发弹窗
if (showMoveDialog) {
    MoveToFolderDialog(
        folders = allFolders,
        selectedFolderId = movingBookmark?.folderId,
        onDismiss = { showMoveDialog = false },
        onConfirm = { targetFolderId ->
            viewModel.moveBookmark(movingBookmark!!.id, targetFolderId)
            showMoveDialog = false
        }
    )
}
```

## 关键点

1. **`LazyListScope` 扩展函数** — 实现递归渲染，无需预计算扁平列表
2. **`key` 参数** — 每个 item 必须有唯一 key，使用 `"folder_${id}"` 避免冲突
3. **`expandedIds` 用 Set** — 高效判断展开状态
4. **`depth` 参数控制缩进** — 每层增加 16dp 左边距
5. **根目录单独处理** — 不在树中，单独添加一个 item

## 常见陷阱

1. **不要用 `Column` 代替 `LazyColumn`** — 文件夹多时性能差
2. **递归时必须传递 `depth`** — 否则缩进不正确
3. **`expandedIds` 变化时 `folderTree` 不需要重建** — 只需重新渲染展开的部分
