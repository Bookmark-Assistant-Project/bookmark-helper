package com.yunqian.bookmark.ui.browser.功能.浏览框.webview

import android.webkit.JavascriptInterface
import com.yunqian.bookmark.ui.browser.功能.浏览框.浏览框状态
import com.yunqian.bookmark.ui.browser.工具.mlog

/**
 * 浏览框 JavaScript 桥接接口
 * 供 mbrowser.js 调用的 @JavascriptInterface 方法
 * JavaScript 端通过 window.webmx.xxx() 调用
 */
class 浏览框JsBridge(val state: 浏览框状态) {

    @JavascriptInterface
    fun readyState(str: String) {
        mlog("浏览框JsBridge: readyState=$str")
        when {
            str.equals("complete", true) -> {
                if (state.加载进度.value < 20) {
                    state.重置()
                    return
                }
                state.交互脚本是否已注入 = true
            }
            str.equals("interactive", true) -> {
                // DOM 就绪
            }
            str.equals("scriptEnd", true) -> {
                state.交互脚本是否已注入 = true
                mlog("浏览框JsBridge: 交互脚本注入完成")
            }
        }
    }

    @JavascriptInterface
    fun m_elemenTools_SelContentChange(type: Int, content: String) {
        mlog("浏览框JsBridge: 元素选择变更 type=$type, 内容长度=${content.length}")
        when (type) {
            0 -> {
                // 当前选中元素的 outerHTML
                state.选中元素代码.value.value = content
            }
            1 -> {
                // 父元素的 outerHTML
                state.选中父元素代码.value.value = content
            }
        }
    }

    @JavascriptInterface
    fun log(v: String) {
        mlog("浏览框JsBridge: $v")
    }

    @JavascriptInterface
    fun log(a: String, v: String) {
        mlog("浏览框JsBridge: [$a] $v")
    }

    @JavascriptInterface
    fun htmlCallback(text: String?) {
        state.读源码听众?.invoke(text ?: "")
    }

    @JavascriptInterface
    fun iframeSize(w: Int, h: Int, w2: Int, h2: Int) {
        state.更新页面框架层大小(w, h, w2, h2)
    }

    @JavascriptInterface
    fun childrenLength(length: Int) {
        state.空白页面 = length == 0
    }

    @JavascriptInterface
    fun openUrl(url: String?) {
        url?.let { state.加载(it) }
    }

    @JavascriptInterface
    fun getAdblockElement(): String = ""

    @JavascriptInterface
    fun m_elementhide_upstartitem(count: Int) {
        mlog("浏览框JsBridge: 广告隐藏父元素数量=$count")
    }

    @JavascriptInterface
    fun m_hide_rule_callback(rules: String) {
        mlog("浏览框JsBridge: 广告隐藏规则回调: ${rules.take(100)}")
    }

    @JavascriptInterface
    fun m_changeHideElementRule(rule: String) {
        mlog("浏览框JsBridge: 广告隐藏元素规则: $rule")
    }

    @JavascriptInterface
    fun xmlhttprequest(timeout: Int, method: String, url: String, data: String, headers: String, responseType: String?): String {
        mlog("浏览框JsBridge: xmlhttprequest: $method $url")
        return "{\"response\":\"\",\"status\":0}"
    }

    @JavascriptInterface
    fun install(type: Int, value: String?) {
        mlog("浏览框JsBridge: install type=$type")
    }

    @JavascriptInterface
    fun copyCode(value: String?) {
        mlog("浏览框JsBridge: copyCode")
    }

    @JavascriptInterface
    fun getCopyContent(): String = ""

    @JavascriptInterface
    fun getweblogs(key: String): String? = null

    @JavascriptInterface
    fun getweblog(key: String): String? = null
}
