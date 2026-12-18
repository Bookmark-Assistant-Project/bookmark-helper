package com.yunqian.bookmark.ui.browser.功能.浏览框.webview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import com.yunqian.bookmark.ui.browser.功能.浏览框.浏览框加载状态
import com.yunqian.bookmark.ui.browser.功能.浏览框.浏览框状态
import com.yunqian.bookmark.ui.browser.工具.mlog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.BufferedReader
import java.io.InputStreamReader

@SuppressLint("RequiresFeature", "ClickableViewAccessibility")
class MWebView(
    context : Context,
    val state : 浏览框状态
) : WebView(context) {

    private var currentIsDark: Boolean = false

    init {
        mlog("MWebView初始化: ${state.uuid.takeLast(6)}")

        // 初始暗色模式检测
        val nightModeFlags = context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
        currentIsDark = nightModeFlags == android.content.res.Configuration.UI_MODE_NIGHT_YES

        // 暗色模式下设置深色背景，与主题 DeepCharcoal 一致
        setBackgroundColor(if (currentIsDark) 0xFF1C1C1E.toInt() else Color.WHITE)

        setInitialScale(0)

        // 滚动兼容
        overScrollMode = View.OVER_SCROLL_NEVER

        // 设置滚动优化
        isVerticalScrollBarEnabled = false
        isHorizontalScrollBarEnabled = false

        // 设置clipToOutline为true，解决Compose中WebView加载完不显示的问题
        clipToOutline = true

        // 阻断滚动事件冒泡到Compose
        setOnScrollChangeListener { _, scrollX, scrollY, oldScrollX, oldScrollY ->
            if ((scrollX != oldScrollX || scrollY != oldScrollY) && (Math.abs(scrollY - oldScrollY) > 5 || Math.abs(scrollX - oldScrollX) > 5)) {
                parent?.requestDisallowInterceptTouchEvent(true)
            }
        }

        // 阻断触摸事件冒泡
        setOnTouchListener { _, _ ->
            false
        }

        // 自定义WebViewClient
        webViewClient = MWebClient(state)
        webChromeClient = MVueChromeClient(state)

        // 下载监听器
        setDownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
            state.响应下载?.invoke(url, userAgent, contentDisposition, mimeType, contentLength)
        }

        // 页内搜索结果监听
        setFindListener { activeMatchOrdinal, numberOfMatches, isDoneCounting ->
            if (isDoneCounting) {
                state.搜索结果总数 = numberOfMatches
                state.搜索结果当前位置 = if (numberOfMatches > 0) activeMatchOrdinal + 1 else 0
            }
        }

        // 注册 JavaScript 桥接接口（mbrowser.js 通过 window.webmx 调用）
        val jsBridge = 浏览框JsBridge(state)
        addJavascriptInterface(jsBridge, "webmx")
        addJavascriptInterface(jsBridge, "mbrowser")
        addJavascriptInterface(jsBridge, "mx_browser_obj")
        addJavascriptInterface(jsBridge, "via")

        // 手势
        初始化手势兼容(this)

        // 长按处理
        setOnLongClickListener(getLongClickListener())

        加载配置(isDark = currentIsDark)
    }

    fun 加载配置(isDark: Boolean = false){
        currentIsDark = isDark
        // 默认加载模式
        if (!state.页面配置.极简模式){
            // 启用PC模式则统一谷歌win10
            if (state.页面配置.启用电脑模式) settings.userAgentString = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
            else if (state.页面配置.UA标识.isNotEmpty()) settings.userAgentString = state.页面配置.UA标识

            // 缓存
            if (state.页面配置.启用无痕模式) settings.cacheMode = WebSettings.LOAD_NO_CACHE else settings.cacheMode = WebSettings.LOAD_DEFAULT

            // cookie
            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)
            cookieManager.setAcceptThirdPartyCookies(this, state.页面配置.允许第三方Cookie)

            // 无图
            settings.blockNetworkImage = state.页面配置.启用无图模式

            // javascript
            settings.javaScriptEnabled = state.页面配置.启用脚本支持
        }

        // 基础设置
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.defaultTextEncodingName = "UTF-8"
        settings.allowContentAccess = true
        settings.allowFileAccess = true
        settings.allowFileAccessFromFileURLs = true
        settings.allowUniversalAccessFromFileURLs = true
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW

        // 窗口与脚本
        settings.setSupportMultipleWindows(true)
        settings.javaScriptCanOpenWindowsAutomatically = true
        settings.setMediaPlaybackRequiresUserGesture(true)

        // 缩放
        settings.setSupportZoom(true)
        settings.builtInZoomControls = true
        settings.displayZoomControls = false

        // 布局算法：桌面模式用 TEXT_AUTOSIZING 保持桌面布局，移动端用 SINGLE_COLUMN
        settings.layoutAlgorithm = if (state.页面配置.启用电脑模式)
            WebSettings.LayoutAlgorithm.TEXT_AUTOSIZING
        else
            WebSettings.LayoutAlgorithm.SINGLE_COLUMN

        isHorizontalScrollBarEnabled = false
        settings.setGeolocationEnabled(true)
        settings.setNeedInitialFocus(true)

        // 字体
        settings.defaultFixedFontSize = 16
        settings.defaultFontSize = 16
        settings.minimumFontSize = 10
        settings.textZoom = runBlocking {
            try {
                com.yunqian.bookmark.ui.settings.AppSettings.readFontScale(context).first()
            } catch (_: Exception) { 100 }
        }

        // 缓存与密码
        settings.savePassword = true
        val appCachePath = context.cacheDir.absolutePath + "/webcache"
        settings.setGeolocationDatabasePath(appCachePath)

        // 渲染优化
        settings.setRenderPriority(WebSettings.RenderPriority.HIGH)
        isScrollbarFadingEnabled = false

        currentIsDark = isDark

        // 暗色模式：WebView 跟随 APP 深色模式
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+ 使用算法暗化（已废弃 forceDark，改用新 API）
            settings.isAlgorithmicDarkeningAllowed = isDark
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 10~12 使用 forceDark
            androidx.webkit.WebSettingsCompat.setForceDark(settings, if (isDark) androidx.webkit.WebSettingsCompat.FORCE_DARK_ON else androidx.webkit.WebSettingsCompat.FORCE_DARK_OFF)
        }
        // 背景色跟随深色模式，与主题 DeepCharcoal 一致
        setBackgroundColor(if (isDark) 0xFF1C1C1E.toInt() else android.graphics.Color.WHITE)
    }

    override fun reload() {
        加载配置(isDark = currentIsDark)
        super.reload()
    }

    private fun onStartLoad(url : String){
        state.重置()
        state.地址.value = url
        try {
            加载配置(isDark = currentIsDark)
        }catch (e : Exception){
            e.printStackTrace()
        }
    }

    override fun loadUrl(url: String) {
        loadUrl(url, "", null)
    }

    fun loadUrl(url: String, referer : String, post : String?) {
        if (!url.startsWith("javascript")){
            onStartLoad(url)
            if (referer.isNotEmpty()){
                val heads : MutableMap<String, String> = HashMap()
                heads.put("Referer", referer.trim())
                super.loadUrl(url, heads)
            }
            else{
                if (!post.isNullOrEmpty()){
                    super.postUrl(url, post.toByteArray())
                }
                else{
                    super.loadUrl(url)
                }
            }
        }
        else{
            super.loadUrl(url)
        }
    }

    override fun loadData(data: String, mimeType: String?, encoding: String?) {
        onStartLoad("")
        super.loadData(data, mimeType, encoding)
    }

    override fun loadDataWithBaseURL(baseUrl: String?, data: String, mimeType: String?, encoding: String?, historyUrl: String?) {
        onStartLoad(baseUrl ?: "")
        super.loadDataWithBaseURL(baseUrl, data, mimeType, encoding, historyUrl)
    }

    // -- 脚本及交互 --
    fun injectScript(script : String){
        if (!state.是否暂停.value) evaluateJavascript(script) {}
    }

    /**
     * 从 assets 读取 mbrowser.js 并注入到 WebView
     */
    fun 注入交互脚本() {
        try {
            val js = context.assets.open("js/mbrowser.js").bufferedReader().use(BufferedReader::readText)
            evaluateJavascript(js) {}
            mlog("MWebView: mbrowser.js 注入成功")
        } catch (e: Exception) {
            mlog("MWebView: mbrowser.js 注入失败: ${e.message}")
        }
    }

    // -- 手势处理 --
    var nDownX : Float = 0f
    var nDownY : Float = 0f
    var nViewX : Float = 0f
    var nViewY : Float = 0f
    var 是否为用户手势: Boolean = false
    private var 滑动导航手势判定 = false // 水平滑动手势已判定，等待 ACTION_UP 执行
    private var 滑动导航方向 = 0 // -1=后退, 1=前进

    @SuppressLint("ClickableViewAccessibility")
    fun 初始化手势兼容(view : View) {
        view.setOnTouchListener(OnTouchListener { v: View?, event: android.view.MotionEvent ->
            if (event.action == android.view.MotionEvent.ACTION_DOWN) {
                if (state.状态 == 浏览框加载状态.静态元素加载完毕){
                    view.parent.requestDisallowInterceptTouchEvent(true)
                }
                else {
                    view.parent.requestDisallowInterceptTouchEvent(false)
                }
                nDownX = event.rawX
                nDownY = event.rawY
                nViewX = event.x
                nViewY = event.y
                滑动导航手势判定 = false
                滑动导航方向 = 0
            }
            else if (event.action == android.view.MotionEvent.ACTION_UP) {
                if (滑动导航手势判定) {
                    // 执行滑动导航
                    when (滑动导航方向) {
                        -1 -> { // 后退
                            if (canGoBack()) {
                                mlog("WebView手势-滑动导航: 后退")
                                goBack()
                            }
                        }
                        1 -> { // 前进
                            if (canGoForward()) {
                                mlog("WebView手势-滑动导航: 前进")
                                goForward()
                            }
                        }
                    }
                }
                是否为用户手势 = false
                滑动导航手势判定 = false
                滑动导航方向 = 0
            }
            else if (event.action == android.view.MotionEvent.ACTION_MOVE) {
                if (是否为用户手势) return@OnTouchListener false
                val dx = Math.abs(event.x - nDownX)
                val dy = Math.abs(event.y - nDownY)
                是否为用户手势 = dx > 10 || dy > 10

                if (是否为用户手势) {
                    mlog("WebView手势-检测到用户滚动: dx=$dx, dy=$dy")
                    view.parent.requestDisallowInterceptTouchEvent(true)

                    // 滑动导航：水平滑动判定
                    val swipeNavMode = try {
                        kotlinx.coroutines.runBlocking {
                            com.yunqian.bookmark.ui.settings.AppSettings.readSwipeNavigation(context).first()
                        }
                    } catch (_: Exception) { 0 }

                    if (!滑动导航手势判定 && dx > dy * 1.5f && dx > 40f) {
                        // 水平滑动距离明显大于垂直，且超过阈值
                        val viewWidth = view.width.toFloat()
                        val startX = nDownX
                        val viewLeft = view.left.toFloat()

                        val shouldTrigger = when (swipeNavMode) {
                            1 -> { // 反半屏：从屏幕右半部分开始滑动
                                startX > viewLeft + viewWidth * 0.5f
                            }
                            2 -> { // 边缘：从屏幕边缘 40dp 内开始滑动
                                val edgeThreshold = 40f * view.context.resources.displayMetrics.density
                                startX < viewLeft + edgeThreshold || startX > viewLeft + viewWidth - edgeThreshold
                            }
                            3 -> false // 禁用
                            else -> true // 智能识别：默认启用
                        }

                        if (shouldTrigger) {
                            val rawDx = event.rawX - nDownX
                            滑动导航方向 = if (rawDx > 0) -1 else 1 // 左→右=后退, 右→左=前进
                            滑动导航手势判定 = true
                            mlog("WebView手势-滑动导航判定: direction=$滑动导航方向, swipeNavMode=$swipeNavMode")
                        }
                    }
                }
            }
            false
        })
    }


    // -- 长按处理 --
    var 长按选中地址: String? = null
    var 长按选中图片地址: String? = null
    var 长按选中标题: String? = null

    public fun getLongClickListener(): OnLongClickListener {
        return OnLongClickListener { v: View? ->
            // 调试状态不响应长按
            if (state.启用开发者模式) return@OnLongClickListener true

            // 普通文本长按 — 交给 WebView 原生处理（复制/选择菜单）
            if (hitTestResult.type == HitTestResult.UNKNOWN_TYPE || hitTestResult.type == HitTestResult.GEO_TYPE) {
                return@OnLongClickListener false
            }

            // 获取点击位置内容（仅链接/图片需要）
            val msg = android.os.Message()
            msg.target = android.os.Handler { mes: android.os.Message? ->
                长按选中地址 = msg.data.getString("url")
                长按选中图片地址 = msg.data.getString("src")
                长按选中标题 = msg.data.getString("title")
                false
            }
            requestFocusNodeHref(msg)

            when(hitTestResult.type){
                // a地址
                HitTestResult.SRC_ANCHOR_TYPE -> {
                    state.响应显示菜单?.invoke(listOf(
                        com.yunqian.bookmark.ui.browser.功能.浏览框.模型.浏览框功能枚举.打开地址,
                        com.yunqian.bookmark.ui.browser.功能.浏览框.模型.浏览框功能枚举.新窗口打开,
                        com.yunqian.bookmark.ui.browser.功能.浏览框.模型.浏览框功能枚举.复制地址))
                }
                // 图片
                HitTestResult.IMAGE_TYPE -> {
                    state.响应显示菜单?.invoke(listOf(
                        com.yunqian.bookmark.ui.browser.功能.浏览框.模型.浏览框功能枚举.查看图片,
                        com.yunqian.bookmark.ui.browser.功能.浏览框.模型.浏览框功能枚举.保存图片,
                        com.yunqian.bookmark.ui.browser.功能.浏览框.模型.浏览框功能枚举.识别二维码,
                        com.yunqian.bookmark.ui.browser.功能.浏览框.模型.浏览框功能枚举.标记广告))
                }

                // 带a链接 的图片
                HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                    state.响应显示菜单?.invoke(listOf(
                        com.yunqian.bookmark.ui.browser.功能.浏览框.模型.浏览框功能枚举.打开地址,
                        com.yunqian.bookmark.ui.browser.功能.浏览框.模型.浏览框功能枚举.新窗口打开,
                        com.yunqian.bookmark.ui.browser.功能.浏览框.模型.浏览框功能枚举.复制地址,
                        com.yunqian.bookmark.ui.browser.功能.浏览框.模型.浏览框功能枚举.查看图片,
                        com.yunqian.bookmark.ui.browser.功能.浏览框.模型.浏览框功能枚举.保存图片,
                        com.yunqian.bookmark.ui.browser.功能.浏览框.模型.浏览框功能枚举.识别二维码,
                        com.yunqian.bookmark.ui.browser.功能.浏览框.模型.浏览框功能枚举.标记广告))
                }

                else -> return@OnLongClickListener false
            }
            return@OnLongClickListener true
        }
    }

    /**
     * 强制触发WebView渲染
     */
    fun 强制触发渲染() {
        invalidate()
        requestLayout()

        if (alpha == 1.0f) {
            animate()
                .alpha(0.99f)
                .setDuration(1)
                .withEndAction {
                    animate()
                        .alpha(1.0f)
                        .setDuration(1)
                        .start()
                }
                .start()
        }

        setWillNotDraw(false)
        postInvalidateOnAnimation()
    }

    /**
     * 监听窗口可见性变化
     */
    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == View.VISIBLE) {
            postDelayed({ 强制触发渲染() }, 100)
        }
    }
}