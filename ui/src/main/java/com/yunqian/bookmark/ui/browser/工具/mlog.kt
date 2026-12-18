package com.yunqian.bookmark.ui.browser.工具

import android.util.Log

fun mlog(vararg vs : Any?) {
    val str = StringBuilder()
    vs.forEach {
        str.append("$it, ")
    }
    Log.i("mlog", str.toString())
}