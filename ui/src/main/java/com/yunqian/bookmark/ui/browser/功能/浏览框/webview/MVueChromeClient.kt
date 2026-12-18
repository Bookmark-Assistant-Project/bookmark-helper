package com.yunqian.bookmark.ui.browser.功能.浏览框.webview

import android.webkit.ConsoleMessage
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebView
import com.yunqian.bookmark.ui.browser.功能.浏览框.浏览框状态
import com.yunqian.bookmark.ui.browser.工具.mlog
import kotlinx.coroutines.launch

class MVueChromeClient(val state: 浏览框状态) : WebChromeClient() {

    override fun onProgressChanged(view: WebView?, newProgress: Int) {
        super.onProgressChanged(view, newProgress)
        state.加载进度.value = newProgress

        // 页面加载到 20% 时注入 viewport 和交互脚本（桌面模式 viewport JS 注入的关键路径）
        if (newProgress >= 20 && !state.状态检测脚本已注入) {
            state.状态检测脚本已注入 = true
            state.coroutine?.launch {
                state.请求更新页面状态()
            }
        }
    }

    override fun onReceivedTitle(view: WebView?, title: String?) {
        super.onReceivedTitle(view, title)
        state.标题.value = title ?: ""
    }

    override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
        consoleMessage?.let {
            mlog("MVueChromeClient: 控制台消息: ${it.message()}")
        }
        return super.onConsoleMessage(consoleMessage)
    }

    override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
        mlog("MVueChromeClient: JS警告: $message")
        state.响应输入框?.invoke(message ?: "", "") { response ->
            result?.confirm()
        }
        return true
    }

    override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
        mlog("MVueChromeClient: JS确认: $message")
        state.响应确认框?.invoke(message ?: "") { confirmed ->
            if (confirmed) result?.confirm() else result?.cancel()
        }
        return true
    }

    override fun onJsPrompt(view: WebView?, url: String?, message: String?, defaultValue: String?, result: android.webkit.JsPromptResult?): Boolean {
        mlog("MVueChromeClient: JS提示: $message")
        state.响应输入框?.invoke(message ?: "", defaultValue ?: "") { response ->
            if (response != null) result?.confirm(response) else result?.cancel()
        }
        return true
    }
}