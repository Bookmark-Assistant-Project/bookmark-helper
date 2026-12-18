package com.yunqian.bookmark.ui.browser.功能.浏览框.模型

import androidx.annotation.Keep

@Keep
data class 网络文件信息(
    var 地址 : String = "" , // 文件绝对路径

    var 文件类型 : String = "", // 文件的 mine-type

    // 不为空则被广告过滤过滤了
    var 广告过滤规则 : String? = null)