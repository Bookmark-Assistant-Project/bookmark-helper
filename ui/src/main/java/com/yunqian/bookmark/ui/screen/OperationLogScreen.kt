package com.yunqian.bookmark.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yunqian.bookmark.data.model.OperationLog
import com.yunqian.bookmark.ui.viewmodel.OperationLogViewModel
import org.koin.androidx.compose.koinViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OperationLogScreen(
    onBack: () -> Unit,
    viewModel: OperationLogViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.undoResult) {
        uiState.undoResult?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            viewModel.clearResult()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("操作日志") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (uiState.isSelectMode) {
                        TextButton(onClick = { viewModel.selectAll() }) {
                            Text("全选", color = MaterialTheme.colorScheme.primary)
                        }
                        TextButton(onClick = { viewModel.undoSelected() }) {
                            Text("撤回(${uiState.selectedIds.size})", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    IconButton(onClick = { viewModel.toggleSelectMode() }) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "选择模式",
                            tint = if (uiState.isSelectMode) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (uiState.logs.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("暂无操作记录", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("书签操作会自动记录在这里", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(uiState.logs, key = { it.id }) { log ->
                        OperationLogItem(
                            log = log,
                            isSelectMode = uiState.isSelectMode,
                            isSelected = uiState.selectedIds.contains(log.id),
                            onToggleSelection = { viewModel.toggleSelection(log.id) },
                            onUndo = { viewModel.undoSingle(log.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OperationLogItem(
    log: OperationLog,
    isSelectMode: Boolean,
    isSelected: Boolean,
    onToggleSelection: () -> Unit,
    onUndo: () -> Unit
) {
    val icon = when {
        log.type.contains("INSERT") -> Icons.Default.Add
        log.type.contains("DELETE") -> Icons.Default.Delete
        log.type.contains("MOVE") -> Icons.Default.Refresh
        log.type.contains("UPDATE") && log.type.contains("FOLDER") -> Icons.Default.Folder
        log.type.contains("UPDATE") -> Icons.Default.Edit
        else -> Icons.Default.Star
    }

    val iconTint = when {
        log.type.contains("INSERT") -> MaterialTheme.colorScheme.tertiary
        log.type.contains("DELETE") -> MaterialTheme.colorScheme.error
        log.type.contains("MOVE") -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.secondary
    }

    val dateFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isSelectMode) Modifier.clickable { onToggleSelection() }
                else Modifier
            ),
        colors = CardDefaults.cardColors(
            containerColor = when {
                log.undone -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                else -> MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelectMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelection() },
                    enabled = !log.undone
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            Icon(
                icon,
                contentDescription = null,
                tint = if (log.undone) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f) else iconTint,
                modifier = Modifier.size(20.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    log.description,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (log.undone) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row {
                    Text(
                        if (log.source == "AI") "🤖 AI" else "👤 手动",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        dateFormat.format(Date(log.timestamp)),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (log.undone) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "已撤回",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (!log.undone && !isSelectMode) {
                TextButton(
                    onClick = onUndo,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text("撤回", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

