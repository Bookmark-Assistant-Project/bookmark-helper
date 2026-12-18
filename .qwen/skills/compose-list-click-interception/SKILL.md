---
name: compose-list-click-interception
description: Compose LazyColumn 列表项中 combinedClickable 事件拦截子组件点击的解决方案
source: auto-sight
---

## 场景

在 `LazyColumn` 中实现列表项，外层 Row 需要 `combinedClickable`（支持长按、双击等），内层有 IconButton（如"更多"按钮）或 DropdownMenu 需要独立点击。

## 核心问题

`combinedClickable` 会**拦截子组件的触摸事件**，导致子组件的 `onClick` 无法触发。

## 典型表现

```kotlin
// ❌ 错误写法：combinedClickable 在外层 Row
Row(
    modifier = Modifier.combinedClickable(
        onClick = { /* 行点击 */ },
        onLongClick = { /* 长按 */ }
    )
) {
    Checkbox(...)
    Text(...)
    // 这个按钮点击无效！
    Box {
        IconButton(onClick = { showMenu = true }) {
            Icon(Icons.Default.MoreVert)
        }
        DropdownMenu(expanded = showMenu, ...) { ... }
    }
}
```

## 解决方案

将 `combinedClickable` 移到**内层 Row**（`weight(1f)` 的那个），外层 Row 不设置点击事件：

```kotlin
// ✅ 正确写法
Row(
    modifier = Modifier.padding(start = 12.dp, end = 4.dp)
) {
    // 1. Checkbox（可选）
    Checkbox(checked = selected, onCheckedChange = { onSelect() })
    Spacer(width = 4.dp)
    
    // 2. 内层 Row 带 combinedClickable 和 weight(1f)
    Row(
        modifier = Modifier
            .weight(1f)
            .combinedClickable(
                onClick = { /* 行点击 */ },
                onLongClick = { /* 长按 */ }
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(...)
        Column { Text(...) }
    }
    
    // 3. 独立的 IconButton（不受 combinedClickable 拦截）
    Box {
        IconButton(onClick = { showMenu = true }) {
            Icon(Icons.Default.MoreVert)
        }
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            DropdownMenuItem(text = { Text("编辑") }, onClick = { ... })
            DropdownMenuItem(text = { Text("移动到") }, onClick = { ... })
        }
    }
}
```

## 布局结构

```
Row (外层，无点击事件)
├── Checkbox
├── Spacer(4.dp)
├── Row (内层，weight(1f) + combinedClickable)
│   ├── Icon
│   └── Column
│       ├── Text (标题)
│       └── Text (描述)
└── Box
    ├── IconButton
    └── DropdownMenu
```

## 为什么这样设计

1. **`weight(1f)` 的 Row 接收点击** — 覆盖了大部分行区域
2. **IconButton 在 `weight(1f)` 之外** — 不会被 combinedClickable 拦截
3. **DropdownMenu 由 IconButton 触发** — 独立的点击事件链

## DropdownMenu 使用技巧

```kotlin
// Box 包裹 IconButton + DropdownMenu
Box {
    IconButton(onClick = { showMenu = true }) {
        Icon(Icons.Default.MoreVert, contentDescription = "更多")
    }
    DropdownMenu(
        expanded = showMenu,
        onDismissRequest = { showMenu = false }
    ) {
        DropdownMenuItem(
            text = { Text("编辑名称和网址") },
            leadingIcon = { Icon(Icons.Default.Edit, null) },
            onClick = {
                showMenu = false
                onEdit()
            }
        )
        DropdownMenuItem(
            text = { Text("移动到") },
            leadingIcon = { Icon(Icons.AutoMirrored.Filled.DriveFileMove, null) },
            onClick = {
                showMenu = false
                onMoveTo()
            }
        )
    }
}
```

## 常见陷阱

1. **不要在 DropdownMenu 的 `onClick` 中设置 `showMenu = false` 之前调用其他操作** — 否则菜单可能不会关闭
2. **IconButton 必须在 Box 内** — DropdownMenu 需要依附于 IconButton 的位置
3. **`onDismissRequest` 必须设置** — 否则点击外部无法关闭菜单
