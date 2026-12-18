package com.yunqian.bookmark.ui.screen

import android.content.Context

data class HelpGroup(
    val title: String,
    val items: List<HelpItemData>
)

data class HelpItemData(
    val title: String,
    val content: String
)

object HelpDataParser {

    fun parse(context: Context): List<HelpGroup> {
        val text = context.assets.open("help.txt").bufferedReader().use { it.readText() }
        return parse(text)
    }

    internal fun parse(text: String): List<HelpGroup> {
        val groups = mutableListOf<HelpGroup>()
        var currentGroupTitle: String? = null
        var currentItems = mutableListOf<HelpItemData>()
        var currentItemTitle: String? = null
        val currentItemContent = StringBuilder()

        fun flushItem() {
            if (currentItemTitle != null) {
                currentItems.add(HelpItemData(currentItemTitle!!, currentItemContent.toString().trim()))
                currentItemTitle = null
                currentItemContent.clear()
            }
        }

        fun flushGroup() {
            flushItem()
            if (currentGroupTitle != null && currentItems.isNotEmpty()) {
                groups.add(HelpGroup(currentGroupTitle!!, currentItems.toList()))
                currentItems = mutableListOf()
            }
            currentGroupTitle = null
        }

        for (line in text.lines()) {
            val trimmed = line.trim()
            when {
                trimmed.startsWith("# ") -> {
                    flushGroup()
                    currentGroupTitle = trimmed.removePrefix("# ")
                }
                trimmed.startsWith("## ") -> {
                    flushItem()
                    currentItemTitle = trimmed.removePrefix("## ")
                }
                trimmed.isEmpty() -> {
                    // skip blank lines
                }
                else -> {
                    if (currentItemTitle != null) {
                        if (currentItemContent.isNotEmpty()) {
                            currentItemContent.append("\n")
                        }
                        currentItemContent.append(trimmed)
                    }
                }
            }
        }

        flushGroup()
        return groups
    }
}
