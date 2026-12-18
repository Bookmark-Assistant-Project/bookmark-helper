package com.yunqian.bookmark.ui.browser.功能.浏览框

enum class 浏览框加载状态 {
    初始化,
    加载开始, // document-start
    静态元素加载完毕, // document-body ，只是静态页面加载完毕，动态 脚本及CSS样式未加载
    加载完毕, // 网页完整加载完毕
}