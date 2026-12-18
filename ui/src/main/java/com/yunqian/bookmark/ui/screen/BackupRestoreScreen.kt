package com.yunqian.bookmark.ui.screen

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yunqian.bookmark.data.model.Bookmark
import com.yunqian.bookmark.data.repository.BookmarkRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.koin.compose.koinInject
import java.io.File
import java.io.FilenameFilter
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRestoreScreen(
    onBack: () -> Unit,
    bookmarkRepository: BookmarkRepository = koinInject()
) {
    val context = LocalContext.current
    var backupFiles by remember { mutableStateOf<List<Pair<File, String>>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isRestoring by remember { mutableStateOf(false) }
    var selectedFile by remember { mutableStateOf<File?>(null) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        isLoading = true
        try {
            val backupDir = File(context.getExternalFilesDir(null), "backups")
            if (backupDir.exists() && backupDir.isDirectory) {
                val files = backupDir.listFiles(FilenameFilter { _, name ->
                    (name.startsWith("导入备份_") || name.startsWith("bookmark_backup_")) && name.endsWith(".json")
                })?.sortedByDescending { it.lastModified() }?.map { file ->
                    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                    val dateStr = dateFormat.format(Date(file.lastModified()))
                    file to dateStr
                } ?: emptyList()
                backupFiles = files
            }
        } catch (e: Exception) {
            Toast.makeText(context, "加载备份文件失败: ${e.message}", Toast.LENGTH_SHORT).show()
        }
        isLoading = false
    }

    if (showConfirmDialog && selectedFile != null) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("确认恢复") },
            text = { Text("确定要从以下备份恢复数据吗？\n\n${selectedFile?.name}\n此操作将覆盖现有数据。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmDialog = false
                        isRestoring = true
                        scope.launch {
                            try {
                                val file = selectedFile ?: return@launch
                                val content = file.readText()
                                val backupArray = try {
                                    JSONArray(content)
                                } catch (_: Exception) {
                                    JSONArray().apply { put(JSONObject(content)) }
                                }

                                withContext(Dispatchers.IO) {
                                    var restored = 0
                                    var skipped = 0
                                    for (i in 0 until backupArray.length()) {
                                        val item = backupArray.getJSONObject(i)
                                        val url = item.getString("url")
                                        if (bookmarkRepository.findByUrl(url) != null) {
                                            skipped++
                                            continue
                                        }
                                        val bookmark = Bookmark(
                                            title = item.getString("title"),
                                            url = url,
                                            folderId = item.optLong("folderId", 0),
                                            source = item.optString("source", ""),
                                            isHomeBookmark = item.optBoolean("isHomeBookmark", false)
                                        )
                                        bookmarkRepository.insertBookmark(bookmark)
                                        restored++
                                    }
                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(context, "恢复完成：$restored 条新增，$skipped 条跳过（已存在）", Toast.LENGTH_SHORT).show()
                                        onBack()
                                    }
                                }
                            } catch (e: Exception) {
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, "恢复失败: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                            isRestoring = false
                        }
                    }
                ) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("从备份恢复") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                isRestoring -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(16.dp))
                        Text("正在恢复数据...")
                    }
                }
                backupFiles.isEmpty() -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("未找到备份文件", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Text("请先通过导入功能创建备份", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Text(
                                "选择要恢复的备份版本：",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        items(backupFiles) { (file, dateStr) ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedFile = file
                                        showConfirmDialog = true
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.Restore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            file.name.removePrefix("导入备份_").removePrefix("bookmark_backup_").removeSuffix(".json"),
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            "创建时间: $dateStr",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
