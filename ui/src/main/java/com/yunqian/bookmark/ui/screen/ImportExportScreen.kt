package com.yunqian.bookmark.ui.screen

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.yunqian.bookmark.data.importer.BookmarkExporter
import com.yunqian.bookmark.data.importer.BookmarkImporter
import com.yunqian.bookmark.data.repository.OperationLogger
import com.yunqian.bookmark.ui.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import java.io.File

private data class ImportOption(val label: String, val source: String, val mimeType: String = "*/*")
private data class ExportOption(val label: String, val format: String, val extension: String, val mimeType: String = "*/*")

private val importOptions = listOf(
    ImportOption("默认", "导入", "*/*"),
    ImportOption("电脑书签", "Chrome", "*/*"),
    ImportOption("小米浏览器", "小米浏览器", "*/*"),
    ImportOption("夸克", "夸克", "*/*"),
    ImportOption("书签助手", "书签助手", "*/*"),
    ImportOption("狐猴浏览器", "狐猴浏览器", "*/*"),
    ImportOption("Via", "Via", "*/*"),
    ImportOption("土狗浏览器", "土狗浏览器", "*/*"),
    ImportOption("雨见", "雨见", "*/*"),
    ImportOption("可拓浏览器", "可拓浏览器", "*/*"),
    ImportOption("Rains浏览器", "Rains浏览器", "*/*"),
    ImportOption("X浏览器", "X浏览器", "*/*"),
    ImportOption("Alook", "Alook", "*/*"),
    ImportOption("Vie", "Vie", "*/*"),
)

private val exportOptions = listOf(
    ExportOption("默认导出", "json", ".json"),
    ExportOption("电脑端通用", "html", ".html"),
    ExportOption("书签助手", "mbak", ".mbak"),
    ExportOption("狐猴浏览器", "html", ".html"),
    ExportOption("Via书签格式", "html", ".html"),
    ExportOption("土狗浏览器", "mbak", ".mbak"),
    ExportOption("雨见", "html", ".html"),
    ExportOption("可拓浏览器", "html", ".html"),
    ExportOption("Rains浏览器", "html", ".html"),
    ExportOption("X浏览器", "html", ".html"),
    ExportOption("Alook", "html", ".html"),
    ExportOption("Vie", "bf", ".bf"),
)

private val IMPORT_EXTENSIONS = setOf("json", "html", "htm", "mbak", "bf", "txt", "xml")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportExportScreen(
    onBack: () -> Unit,
    bookmarkImporter: BookmarkImporter = koinInject(),
    bookmarkExporter: BookmarkExporter = koinInject(),
    operationLogger: OperationLogger = koinInject()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val logger = operationLogger

    // ── 权限与文件浏览器状态 ──
    var hasStoragePermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager()
            else ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        )
    }
    var showFilePicker by remember { mutableStateOf(false) }
    var pendingImportSource by remember { mutableStateOf<String?>(null) }

    val storagePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        hasStoragePermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
        if (hasStoragePermission) showFilePicker = true
    }

    val runtimePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasStoragePermission = granted
        if (granted) showFilePicker = true
        else Toast.makeText(context, "需要存储权限才能浏览文件", Toast.LENGTH_SHORT).show()
    }

    fun requestStorageAndBrowse() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                val intent = android.content.Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = android.net.Uri.parse("package:${context.packageName}")
                }
                storagePermissionLauncher.launch(intent)
                return
            }
        } else {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                runtimePermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
                return
            }
        }
        showFilePicker = true
    }

    // ── 导入：使用系统文件选择器（OpenDocument）──
    var selectedImportSource by remember { mutableStateOf<String?>(null) }
    var selectedImportOptionIndex by remember { mutableStateOf(0) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val source = selectedImportSource ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                try {
                    val inputStream = context.contentResolver.openInputStream(uri) ?: return@launch
                    val fileName = uri.lastPathSegment ?: "import"
                    val result = withContext(Dispatchers.IO) {
                        inputStream.use { stream -> bookmarkImporter.importFromUri(stream, fileName, source) }
                    }
                    val savedBookmarks = result.savedBookmarks
                    if (savedBookmarks.isNotEmpty()) {
                        withContext(Dispatchers.IO) { logger.logImport(savedBookmarks, source, source) }
                    }
                    AppLogger.i("ImportExport", "导入成功: ${result.imported} 新增, ${result.skipped} 跳过, 来源=$source")
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "导入完成：${result.imported} 个新增，${result.skipped} 个重复跳过", Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    AppLogger.e("ImportExport", "导入失败: ${e.message}, 来源=$source")
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "导入失败: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    // ── 导出 ──
    var selectedExportOption by remember { mutableStateOf<ExportOption?>(null) }
    var selectedExportOptionIndex by remember { mutableStateOf(0) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val option = selectedExportOption ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                try {
                    val data = withContext(Dispatchers.IO) { bookmarkExporter.loadData() }
                    val outputStream = context.contentResolver.openOutputStream(uri) ?: return@launch
                    withContext(Dispatchers.IO) {
                        outputStream.use { os ->
                            when (option.format) {
                                "json" -> bookmarkExporter.exportJson(data, os)
                                "html" -> bookmarkExporter.exportHtml(data, os)
                                "mbak" -> bookmarkExporter.exportMbak(data, os)
                                "bf" -> bookmarkExporter.exportBf(data, os)
                            }
                        }
                    }
                    val exportCount = data.bookmarks.size
                    withContext(Dispatchers.IO) { logger.logExport(exportCount, option.label) }
                    AppLogger.i("ImportExport", "导出成功: $exportCount 个书签, 格式=${option.label}")
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "导出成功", Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    AppLogger.e("ImportExport", "导出失败: ${e.message}, 格式=${option.label}")
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "导出失败: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    // ── 自定义文件浏览器对话框 ──
    if (showFilePicker) {
        var currentDir by remember {
            mutableStateOf(
                File(Environment.getExternalStorageDirectory(), "Download").takeIf { it.exists() }
                    ?: File(Environment.getExternalStorageDirectory(), "Documents").takeIf { it.exists() }
                    ?: Environment.getExternalStorageDirectory()
            )
        }
        val source = pendingImportSource ?: "导入"

        AlertDialog(
            onDismissRequest = { showFilePicker = false },
            title = {
                Column {
                    Text("选择文件", fontWeight = FontWeight.Bold)
                    Text(
                        text = currentDir.absolutePath,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            text = {
                val files = remember(currentDir) {
                    currentDir.listFiles()
                        ?.filter { it.isDirectory || it.extension.lowercase() in IMPORT_EXTENSIONS }
                        ?.sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name })
                        ?: emptyList()
                }

                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    // 返回上级目录
                    if (currentDir.absolutePath != Environment.getExternalStorageDirectory().absolutePath) {
                        item {
                            ListItem(
                                headlineContent = { Text(".. 返回上级") },
                                leadingContent = { Icon(Icons.Filled.Folder, null, tint = MaterialTheme.colorScheme.primary) },
                                modifier = Modifier.clickable { currentDir = currentDir.parentFile ?: currentDir }
                            )
                        }
                    }

                    if (files.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                                Text("此目录下没有可导入的文件", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(files, key = { it.absolutePath }) { file ->
                            ListItem(
                                headlineContent = {
                                    Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                supportingContent = if (file.isFile) {
                                    { Text("${file.length() / 1024} KB", style = MaterialTheme.typography.bodySmall) }
                                } else null,
                                leadingContent = {
                                    Icon(
                                        imageVector = if (file.isDirectory) Icons.Filled.Folder else Icons.Filled.InsertDriveFile,
                                        contentDescription = null,
                                        tint = if (file.isDirectory) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                modifier = Modifier.clickable {
                                    if (file.isDirectory) {
                                        currentDir = file
                                    } else {
                                        // 选择文件，执行导入
                                        showFilePicker = false
                                        scope.launch {
                                            try {
                                                val result = withContext(Dispatchers.IO) {
                                                    file.inputStream().use { stream ->
                                                        bookmarkImporter.importFromUri(stream, file.name, source)
                                                    }
                                                }
                                                val savedBookmarks = result.savedBookmarks
                                                if (savedBookmarks.isNotEmpty()) {
                                                    withContext(Dispatchers.IO) { logger.logImport(savedBookmarks, source, source) }
                                                }
                                                withContext(Dispatchers.Main) {
                                                    Toast.makeText(context, "导入完成：${result.imported} 个新增，${result.skipped} 个重复跳过", Toast.LENGTH_LONG).show()
                                                }
                                            } catch (e: Exception) {
                                                withContext(Dispatchers.Main) {
                                                    Toast.makeText(context, "导入失败: ${e.message}", Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFilePicker = false }) { Text("取消") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("导入导出") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            // 导入卡片：点击标题栏展开说明与操作按钮
            ExpandableActionCard(
                icon = Icons.Filled.FileUpload,
                title = "导入",
                subtitle = "从其它浏览器迁移书签",
                description = "支持 Chrome、小米、UC、Via 等浏览器导出的书签文件，也可导入本应用的 .mbak / .json 备份。选择文件后自动识别格式。",
                selectorLabel = "来源",
                optionLabels = importOptions.map { it.label },
                selectedOptionIndex = selectedImportOptionIndex,
                onOptionSelected = { selectedImportOptionIndex = it },
                actionLabel = "去导入",
                actionIcon = Icons.Filled.FileUpload,
                onAction = {
                    val option = importOptions[selectedImportOptionIndex]
                    pendingImportSource = option.source
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        // Android 8+ 使用系统文件选择器
                        selectedImportSource = option.source
                        importLauncher.launch(arrayOf("*/*"))
                    } else {
                        // Android 7 及以下使用自定义文件浏览器
                        requestStorageAndBrowse()
                    }
                }
            )

            // 导出卡片：点击标题栏展开说明与操作按钮
            ExpandableActionCard(
                icon = Icons.Filled.FileDownload,
                title = "导出",
                subtitle = "备份或分享书签",
                description = "可将书签导出为通用 HTML、JSON 或本应用备份文件，保存到你选择的位置，方便迁移或备份。",
                selectorLabel = "格式",
                optionLabels = exportOptions.map { it.label },
                selectedOptionIndex = selectedExportOptionIndex,
                onOptionSelected = { selectedExportOptionIndex = it },
                actionLabel = "去导出",
                actionIcon = Icons.Filled.FileDownload,
                onAction = {
                    val option = exportOptions[selectedExportOptionIndex]
                    selectedExportOption = option
                    exportLauncher.launch("bookmarks${option.extension}")
                }
            )
        }
    }
}

/**
 * 可展开的导入/导出卡片。
 * 标题栏点击后箭头转向下方，展开说明、格式/来源选择与操作按钮。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpandableActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    description: String,
    selectorLabel: String,
    optionLabels: List<String>,
    selectedOptionIndex: Int,
    onOptionSelected: (Int) -> Unit,
    actionLabel: String,
    actionIcon: ImageVector,
    onAction: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = spring(stiffness = 300f, dampingRatio = 0.6f),
        label = "arrowRotation"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column {
            // 标题栏：整行可点击展开
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = if (expanded) "收起" else "展开",
                    modifier = Modifier.rotate(arrowRotation),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 展开内容：说明 + 格式/来源选择 + 操作按钮
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))

                    Box {
                        OutlinedButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "$selectorLabel：${optionLabels.getOrElse(selectedOptionIndex) { optionLabels.firstOrNull().orEmpty() }}",
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            optionLabels.forEachIndexed { index, label ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    onClick = {
                                        onOptionSelected(index)
                                        menuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onAction,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = actionIcon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = actionLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
