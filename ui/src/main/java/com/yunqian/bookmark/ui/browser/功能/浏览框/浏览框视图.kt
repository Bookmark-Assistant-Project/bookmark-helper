package com.yunqian.bookmark.ui.browser.功能.浏览框

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.yunqian.bookmark.ui.browser.功能.浏览框.webview.MWebView
import com.yunqian.bookmark.ui.browser.工具.mlog
import com.yunqian.bookmark.ui.browser.数据.枚举类.代码类型枚举
import com.yunqian.bookmark.ui.theme.AppTheme
import com.yunqian.bookmark.ui.theme.LocalAppTheme
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.TouchApp
import kotlinx.coroutines.launch

/**
 * 浏览框视图组件
 *
 * 负责显示网页内容，并提供页面内容搜索和元素审查功能
 * 核心职责是网页内容的渲染，UI元素由调用方负责
 */
@Composable
fun 浏览框视图(state: 浏览框状态,modifier: Modifier = Modifier.fillMaxSize()) {
    state.coroutine = rememberCoroutineScope()
    DisposableEffect(Unit) {
        onDispose {
            state.coroutine = null
        }
    }

    Column(modifier.imePadding()) {
        // 页内搜索 -- 搜索页面内容
        if (state.启用页面内容搜索 && !state.启用开发者模式) {
            页面内容搜索视图(state)
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            // 使用key确保WebView不会因为周围Compose状态变化而重新创建
            Webview(
                state = state,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 审查元素
        if (state.启用开发者模式) {
            审查元素视图(state)
        }
    }
}

/**
 * 页面内容搜索视图
 * 实现页面内文本搜索功能
 */
@Composable
private fun 页面内容搜索视图(state: 浏览框状态) {
    var 搜索文本 by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(state.启用页面内容搜索) {
        搜索文本 = ""
        if (!state.启用页面内容搜索){
            state.关闭页面内容搜索()
        }
    }
    LaunchedEffect(搜索文本) {
        state.webview?.findAllAsync(搜索文本)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 搜索输入框
            OutlinedTextField(
                value = 搜索文本,
                onValueChange = {
                    搜索文本 = it
                    state.执行页面内容搜索(搜索文本)
                },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                placeholder = { Text("在页面中查找...") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        state.执行页面内容搜索(搜索文本)
                    }
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            // 向上查找按钮
            IconButton(onClick = { state.查找上一个() }) {
                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "向上查找")
            }

            // 向下查找按钮
            IconButton(onClick = { state.查找下一个() }) {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "向下查找")
            }

            // 关闭搜索按钮
            IconButton(onClick = { state.关闭页面内容搜索() }) {
                Icon(Icons.Default.Close, contentDescription = "关闭搜索")
            }
        }
    }

    // 自动获取焦点
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
}


/**
 * Webview视图
 * 负责网页内容的渲染和显示
 */
@Composable
private fun Webview(state: 浏览框状态, modifier: Modifier) {
    val context = LocalContext.current
    val appTheme = LocalAppTheme.current
    val systemDark = isSystemInDarkTheme()
    val isDark = when (appTheme) {
        AppTheme.Light -> false
        AppTheme.Dark -> true
        AppTheme.SystemDefault -> systemDark
    }

    // 使用remember缓存WebView实例，确保即使Compose重组也不会重新创建WebView
    val webView = remember(state.uuid) {
        if (state.webview == null) {
            state.webview = MWebView(context, state).apply {
                // 设置clipToOutline解决WebView加载完成但不显示的问题
                clipToOutline = true
            }

        }
        state.webview!!
    }
    var 已加载 by remember(state.uuid) { mutableStateOf(false) }

    // 深色模式变化时更新 WebView 配置
    LaunchedEffect(isDark) {
        state.webview?.加载配置(isDark)
    }

    LaunchedEffect(state.是否暂停.collectAsState()) {
        if (!state.是否暂停.value && !已加载 && state.浏览框创建完毕() && state.页面配置.起始地址.isNotEmpty()){
            已加载 = true
            state.加载(state.页面配置.起始地址, state.页面配置.来源地址)
        }
    }
    // 使用AndroidView封装WebView
    // 关键：update 为空操作，避免 Compose 重组时 removeAllViews+addView 导致页面重载
    // WebView 实例通过 remember(state.uuid) 缓存，factory 只在首次创建时执行
    AndroidView(
        factory = {
            val f = FrameLayout(context)
            f.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            val w = state.webview!!
            val lp = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            w.parent?.let { (it as ViewGroup).removeAllViews() }
            w.layoutParams = lp
            f.addView(w)
            if (!state.是否暂停.value && !已加载 && state.浏览框创建完毕() && state.页面配置.起始地址.isNotEmpty()) {
                已加载 = true
                state.加载(state.页面配置.起始地址, state.页面配置.来源地址)
            }
            f
        },
        update = {
            // 空操作：防止 Compose 重组时重建 WebView 导致页面刷新
            if (!state.是否暂停.value && !已加载 && state.浏览框创建完毕() && state.页面配置.起始地址.isNotEmpty()) {
                已加载 = true
                state.加载(state.页面配置.起始地址, state.页面配置.来源地址)
            }
            state.继续()
        },
        modifier = modifier,
        onReset = {
            state.暂停()
            webView.parent?.let { parent ->
                (parent as ViewGroup).removeView(webView)
            }
        },
        onRelease = {
            mlog("AndroidView释放", state.uuid, state.标题.value, state.webview == null)
        }
    )
}

/**
 * 元素审查视图
 * 提供开发者工具功能，审查网页元素
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun 审查元素视图(state: 浏览框状态) {
    var 全屏显示 by remember { mutableStateOf(false) }

    @Composable
    fun btn(icon: ImageVector, sel: Boolean = false, clickable: () -> Unit) {
        IconButton(clickable) {
            Icon(
                icon, "",
                modifier = Modifier.size(14.dp),
                tint = if (sel) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Column(Modifier.fillMaxWidth().fillMaxHeight(if (全屏显示) 1f else 0.5f)) {
        Row(
            Modifier.fillMaxWidth().height(38.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 选 - 是否开启可选元素
            btn(Icons.Filled.TouchApp, sel = state.启用元素选择器) {
                state.coroutine?.launch {
                    state.设置元素选择器启用状态(!state.启用元素选择器)
                }
            }

            // 父 - 取当前选中的父级
            btn(Icons.Filled.ArrowUpward) {
                state.coroutine?.launch {
                    if (!state.启用元素选择器) {
                        state.设置元素选择器启用状态(true)
                    } else {
                        state.注入脚本("javascript:m_to_parent()")
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // 全屏，关闭
            btn(Icons.Filled.Fullscreen, 全屏显示) {
                全屏显示 = !全屏显示
            }
            btn(Icons.Filled.Close) {
                state.coroutine?.launch {
                    state.关闭开发者工具()
                }
            }
        }

        // 格式化并高亮显示 HTML 源码（限制长度防止卡死）
        val htmlText = state.选中元素代码.value.value.let {
            if (it.length > 10000) it.substring(0, 10000) + "\n<!-- truncated -->" else it
        }
        val formattedHtml = remember(htmlText) { formatHtml(htmlText) }
        val annotatedHtml = remember(formattedHtml) {
            highlightHtml(formattedHtml)
        }

        SelectionContainer {
            Text(
                text = annotatedHtml,
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(8.dp)
                    .verticalScroll(rememberScrollState())
            )
        }
    }
}

// ─── HTML 格式化与语法高亮 ───────────────────────────────────

private val SELF_CLOSING_TAGS = setOf(
    "br", "hr", "img", "input", "meta", "link",
    "area", "base", "col", "embed", "source", "track", "wbr"
)

private fun formatHtml(html: String): String {
    if (html.isBlank()) return ""
    val sb = StringBuilder()
    var indent = 0
    var i = 0
    val len = html.length
    while (i < len) {
        if (html[i] == '<') {
            val tagEnd = html.indexOf('>', i)
            if (tagEnd == -1) { sb.append(html.substring(i)); break }
            val tag = html.substring(i, tagEnd + 1)
            val isClose = tag.startsWith("</")
            val isSelfClosing = tag.endsWith("/>") || run {
                val nameEnd = tag.indexOfAny(charArrayOf(' ', '>', '/'), if (tag[1] == '/') 2 else 1)
                val name = if (nameEnd > 0) tag.substring(if (tag[1] == '/') 2 else 1, nameEnd).lowercase() else ""
                SELF_CLOSING_TAGS.contains(name)
            }
            val isComment = tag.startsWith("<!--")
            if (isClose) indent = (indent - 1).coerceAtLeast(0)
            sb.append("  ".repeat(indent))
            sb.append(tag)
            sb.append('\n')
            if (!isClose && !isSelfClosing && !isComment) indent++
            i = tagEnd + 1
        } else {
            val tagStart = html.indexOf('<', i)
            val text = if (tagStart == -1) html.substring(i) else html.substring(i, tagStart)
            val trimmed = text.trim()
            if (trimmed.isNotEmpty()) {
                sb.append("  ".repeat(indent))
                sb.append(trimmed)
                sb.append('\n')
            }
            i = if (tagStart == -1) len else tagStart
        }
    }
    return sb.toString().trimEnd()
}

private fun highlightHtml(html: String): androidx.compose.ui.text.AnnotatedString {
    return buildAnnotatedString {
        var i = 0
        val len = html.length
        val tagColor = Color(0xFF569CD6)
        val attrColor = Color(0xFF9CDCFE)
        val valueColor = Color(0xFFCE9178)
        val textColor = Color(0xFFD4D4D4)
        val commentColor = Color(0xFF6A9955)

        while (i < len) {
            if (html[i] == '<') {
                if (html.startsWith("<!--", i)) {
                    val end = html.indexOf("-->", i)
                    val commentText = if (end == -1) html.substring(i) else html.substring(i, end + 3)
                    withStyle(SpanStyle(color = commentColor)) { append(commentText) }
                    i = if (end == -1) len else end + 3
                    continue
                }
                val tagEnd = html.indexOf('>', i)
                if (tagEnd == -1) { withStyle(SpanStyle(color = tagColor)) { append(html.substring(i)) }; break }
                val tag = html.substring(i, tagEnd + 1)
                parseAndHighlightTag(tag, tagColor, attrColor, valueColor)
                i = tagEnd + 1
            } else {
                val tagStart = html.indexOf('<', i)
                val text = if (tagStart == -1) html.substring(i) else html.substring(i, tagStart)
                if (text.isNotBlank()) {
                    withStyle(SpanStyle(color = textColor)) { append(text) }
                } else {
                    append(text)
                }
                i = if (tagStart == -1) len else tagStart
            }
        }
    }
}

private fun androidx.compose.ui.text.AnnotatedString.Builder.parseAndHighlightTag(
    tag: String,
    tagColor: Color,
    attrColor: Color,
    valueColor: Color
) {
    var pos = 0
    val len = tag.length

    if (pos < len) { withStyle(SpanStyle(color = tagColor)) { append(tag[pos]) }; pos++ }

    val isClose = pos < len && tag[pos] == '/'
    if (isClose) { withStyle(SpanStyle(color = tagColor)) { append(tag[pos]) }; pos++ }

    val nameStart = pos
    while (pos < len && !tag[pos].isWhitespace() && tag[pos] != '>' && tag[pos] != '/') pos++
    if (pos > nameStart) {
        withStyle(SpanStyle(color = tagColor, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)) {
            append(tag.substring(nameStart, pos))
        }
    }

    while (pos < len && tag[pos] != '>') {
        if (tag[pos].isWhitespace()) { append(tag[pos]); pos++; continue }
        if (tag[pos] == '/') { withStyle(SpanStyle(color = tagColor)) { append('/') }; pos++; continue }

        val aStart = pos
        while (pos < len && tag[pos] != '=' && tag[pos] != '>' && !tag[pos].isWhitespace()) pos++
        if (pos > aStart) { withStyle(SpanStyle(color = attrColor)) { append(tag.substring(aStart, pos)) } }

        if (pos < len && tag[pos] == '=') {
            withStyle(SpanStyle(color = tagColor)) { append('=') }; pos++
            if (pos < len && (tag[pos] == '"' || tag[pos] == '\'')) {
                val quote = tag[pos]
                val vStart = pos; pos++
                while (pos < len && tag[pos] != quote) pos++
                if (pos < len) pos++
                withStyle(SpanStyle(color = valueColor)) { append(tag.substring(vStart, pos)) }
            }
        }
    }
    if (pos < len) { withStyle(SpanStyle(color = tagColor)) { append(tag[pos]) }; pos++ }
}