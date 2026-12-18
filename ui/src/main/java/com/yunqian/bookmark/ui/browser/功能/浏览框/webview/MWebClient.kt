package com.yunqian.bookmark.ui.browser.功能.浏览框.webview

import android.graphics.Bitmap
import android.net.http.SslError
import android.webkit.SslErrorHandler
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.yunqian.bookmark.data.model.History
import com.yunqian.bookmark.ui.browser.功能.浏览框.浏览框加载状态
import com.yunqian.bookmark.ui.browser.功能.浏览框.浏览框状态
import com.yunqian.bookmark.ui.browser.工具.mlog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

open class MWebClient(val state: 浏览框状态) : WebViewClient() {

    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        mlog("MWebClient: 页面开始加载: $url")
        state.更新加载状态(浏览框加载状态.加载开始)
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        mlog("MWebClient: 页面加载完成: $url")
        state.更新加载状态(浏览框加载状态.加载完毕)
        state.更新导航状态()

        // 记录浏览历史
        if (!url.isNullOrEmpty() && state.historyRepository != null && state.historyScope != null) {
            val title = view?.title ?: ""
            val skipPrefixes = listOf("about:", "javascript:", "data:", "chrome:", "file:")
            if (skipPrefixes.none { url.startsWith(it, ignoreCase = true) }) {
                state.historyScope!!.launch(Dispatchers.IO) {
                    try {
                        state.historyRepository!!.insert(History(title = title, url = url))
                    } catch (_: Exception) { }
                }
            }
        }

        // 检测 .user.js 脚本页面加载完毕后，读取内容并触发安装
        if (url != null && url.endsWith(".user.js", ignoreCase = true)) {
            mlog("MWebClient: 检测到用户脚本页面: $url")
            view?.evaluateJavascript(
                "(function(){ try { return document.body.innerText || document.body.textContent || ''; } catch(e) { return ''; } })()"
            ) { content ->
                val decoded = if (content.startsWith("\"") && content.endsWith("\"")) {
                    content.substring(1, content.length - 1)
                        .replace("\\\"", "\"")
                        .replace("\\n", "\n")
                        .replace("\\r", "\r")
                        .replace("\\t", "\t")
                        .replace("\\\\", "\\")
                } else {
                    content
                }
                if (decoded.isNotBlank() && decoded.contains("@name")) {
                    state.响应安装扩展或脚本?.invoke(decoded)
                }
            }
        }
    }

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        val url = request?.url?.toString() ?: return false
        mlog("MWebClient: 请求加载URL: $url")

        // 开发者审查模式下不跳转
        if (state.启用开发者模式) {
            mlog("MWebClient: 审查模式下拦截跳转: $url")
            return true
        }

        // .user.js 链接直接拦截，由 onPageFinished 处理安装
        if (url.endsWith(".user.js", ignoreCase = true)) {
            mlog("MWebClient: 拦截 .user.js 链接，等待内容加载: $url")
            return false // 允许 WebView 加载该 URL，onPageFinished 中处理
        }

        // 强制HTTPS：如果设置开启且URL以http://开头，替换为https://
        val forceSsl = try {
            kotlinx.coroutines.runBlocking {
                com.yunqian.bookmark.ui.settings.AppSettings.readForceSsl(view?.context ?: return@runBlocking false).first()
            }
        } catch (_: Exception) { false }
        if (forceSsl && url.startsWith("http://", ignoreCase = true)) {
            val httpsUrl = "https://" + url.removePrefix("http://").removePrefix("HTTP://")
            mlog("MWebClient: 强制HTTPS，重定向 $url -> $httpsUrl")
            view?.loadUrl(httpsUrl)
            return true
        }

        // 检查是否应该加载此URL
        if (state.响应可否加载文件(url, null) == false) {
            mlog("MWebClient: 拒绝加载URL: $url")
            return true
        }

        // 检查是否需要在新窗口打开
        if (state.加载新的页面(url, request)) {
            mlog("MWebClient: 在新窗口打开URL: $url")
            return true
        }

        return false
    }

    override fun onReceivedError(view: WebView?, errorCode: Int, description: String?, failingUrl: String?) {
        super.onReceivedError(view, errorCode, description, failingUrl)
        mlog("MWebClient: 加载错误: $failingUrl, 错误码: $errorCode, 描述: $description")
        val context = view?.context ?: return
        val showWarning = try {
            kotlinx.coroutines.runBlocking {
                com.yunqian.bookmark.ui.settings.AppSettings.readWebErrorWarning(context).first()
            }
        } catch (_: Exception) { true }
        if (showWarning) {
            val errorMsg = description ?: "加载失败"
            android.widget.Toast.makeText(context, "页面加载错误：$errorMsg", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    override fun onReceivedSslError(webView: WebView?, handler: SslErrorHandler, sslError: SslError?) {
        val context = webView?.context ?: run { handler.cancel(); return }
        val url = webView?.url ?: "未知地址"
        val errorCode = sslError?.primaryError ?: -1
        val errorMsg = when (errorCode) {
            SslError.SSL_EXPIRED -> "证书已过期"
            SslError.SSL_IDMISMATCH -> "证书不匹配"
            SslError.SSL_UNTRUSTED -> "证书不受信任"
            SslError.SSL_DATE_INVALID -> "证书日期无效"
            SslError.SSL_INVALID -> "证书无效"
            else -> "SSL证书错误 ($errorCode)"
        }
        mlog("MWebClient: SSL错误: $url, $errorMsg")
        android.app.AlertDialog.Builder(context)
            .setTitle("安全警告")
            .setMessage("网站 \"$url\" 的SSL证书存在问题：\n\n$errorMsg\n\n是否继续加载？\n（继续加载可能存在安全风险）")
            .setCancelable(true)
            .setOnCancelListener { handler.cancel() }
            .setPositiveButton("继续加载") { _, _ ->
                handler.proceed()
            }
            .setNegativeButton("取消") { _, _ ->
                handler.cancel()
            }
            .show()
    }
}