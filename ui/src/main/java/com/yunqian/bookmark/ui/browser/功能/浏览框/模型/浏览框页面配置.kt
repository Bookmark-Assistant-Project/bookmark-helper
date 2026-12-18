package com.yunqian.bookmark.ui.browser.功能.浏览框.模型

data class 浏览框页面配置(
    var 起始地址 : String, // url - 必须
    var 来源地址 : String = "", // referrer
    var 极简模式 : Boolean = false,

    var 是否为搜索进入页 : Boolean = false, // 如果是搜索引擎跳转过来，则为true

    var UA标识 : String = "", // 指定标识

    var 启用自动翻译 : Boolean = false,
    var 启用暗色模式 : Boolean = false, // 强制暗色
    var 启用电脑模式 : Boolean = false, // 强制PC模式
    var 启用无痕模式 : Boolean = false, // 不记录
    var 启用无图模式 : Boolean = false,

    var 启用内容合规检测 : Boolean = true,
    var 启用脚本支持 : Boolean = true,
    var 启用用户脚本 : Boolean = true,
    var 启用广告拦截 : Boolean = true,
    var 允许第三方Cookie : Boolean = true,

    var 禁止唤醒第三方APP : Boolean = false,
)