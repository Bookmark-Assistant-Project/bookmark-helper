package com.yunqian.bookmark.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yunqian.bookmark.data.model.UserScript
import com.yunqian.bookmark.ui.viewmodel.UserScriptViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserScriptScreen(
    viewModel: UserScriptViewModel,
    onBack: () -> Unit
) {
    val scripts by viewModel.scripts.collectAsState()
    val editingScript by viewModel.editingScript.collectAsState()
    val showInstallDialog by viewModel.showInstallDialog.collectAsState()
    val pendingSourceCode by viewModel.pendingSourceCode.collectAsState()
    var showDeleteConfirm by remember { mutableStateOf<UserScript?>(null) }

    // 脚本编辑对话框
    if (editingScript != null) {
        ScriptEditDialog(
            script = editingScript!!,
            onSave = { script, code -> viewModel.saveScript(script, code) },
            onDismiss = { viewModel.cancelEdit() }
        )
    }

    // 安装确认对话框
    if (showInstallDialog) {
        InstallConfirmDialog(
            meta = viewModel.pendingScriptMeta.value,
            onConfirm = { viewModel.confirmInstall() },
            onDismiss = { viewModel.cancelInstall() }
        )
    }

    // 删除确认对话框
    showDeleteConfirm?.let { script ->
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = null },
            title = { Text("确认删除") },
            text = { Text("确定要删除脚本「${script.name}」吗？此操作不可撤回。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteScript(script)
                    showDeleteConfirm = null
                }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = null }) {
                    Text("取消")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("用户脚本") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    // 新建脚本按钮
                    IconButton(onClick = { viewModel.newScript() }) {
                        Icon(Icons.Default.Add, contentDescription = "新建脚本")
                    }
                }
            )
        }
    ) { padding ->
        if (scripts.isEmpty()) {
            // 空状态
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Default.Code,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                    Text(
                        "暂无脚本",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                    Text(
                        "点击右上角 + 安装新脚本",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(scripts, key = { it.id }) { script ->
                    ScriptItem(
                        script = script,
                        onToggle = { viewModel.toggleEnabled(script) },
                        onEdit = { viewModel.editScript(script) },
                        onDelete = { showDeleteConfirm = script }
                    )
                }
                // 底部间距
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
private fun ScriptItem(
    script: UserScript,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onEdit() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 脚本图标
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (script.enabled)
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Code,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = if (script.enabled)
                            MaterialTheme.colorScheme.onPrimaryContainer
                        else
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }

                Spacer(Modifier.width(12.dp))

                // 脚本信息
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        script.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (script.description.isNotEmpty()) {
                        Text(
                            script.description,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    // 匹配模式
                    if (script.matchPatterns.isNotEmpty()) {
                        Text(
                            script.matchPatterns.take(2).joinToString(", "),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 开关
                Switch(
                    checked = script.enabled,
                    onCheckedChange = { onToggle() }
                )
            }

            // 底部信息栏
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 版本和作者
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (script.version.isNotEmpty()) {
                        AssistChip(
                            onClick = {},
                            label = { Text("v${script.version}", fontSize = 10.sp) },
                            modifier = Modifier.height(24.dp)
                        )
                    }
                    if (script.author.isNotEmpty()) {
                        AssistChip(
                            onClick = {},
                            label = { Text(script.author, fontSize = 10.sp) },
                            modifier = Modifier.height(24.dp)
                        )
                    }
                }

                // 操作按钮
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "编辑",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "删除",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScriptEditDialog(
    script: UserScript,
    onSave: (UserScript, String) -> Unit,
    onDismiss: () -> Unit
) {
    var sourceCode by remember { mutableStateOf(script.sourceCode) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑脚本") },
        text = {
            OutlinedTextField(
                value = sourceCode,
                onValueChange = { sourceCode = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 300.dp),
                label = { Text("脚本源码") },
                textStyle = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                ),
                maxLines = Int.MAX_VALUE
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(script, sourceCode) }) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@Composable
private fun InstallConfirmDialog(
    meta: UserScript?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Code,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text("安装脚本")
            }
        },
        text = {
            if (meta != null) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // 脚本名称
                    Text(
                        meta.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // 信息卡片
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (meta.version.isNotEmpty()) {
                                InfoRow("版本", meta.version)
                            }
                            if (meta.author.isNotEmpty()) {
                                InfoRow("作者", meta.author)
                            }
                            if (meta.description.isNotEmpty()) {
                                InfoRow("说明", meta.description)
                            }
                        }
                    }

                    // 匹配模式
                    if (meta.matchPatterns.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "适用网站",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            meta.matchPatterns.forEach { pattern ->
                                Text(
                                    pattern,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                )
                            }
                        }
                    }

                    // 权限
                    if (meta.grant.isNotEmpty() && !(meta.grant.size == 1 && meta.grant[0] == "none")) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "需要权限",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                meta.grant.joinToString(", "),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text("安装", color = MaterialTheme.colorScheme.onPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(48.dp)
        )
        Text(
            value,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
