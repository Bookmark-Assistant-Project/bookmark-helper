package com.yunqian.bookmark.ui.browser

import com.yunqian.bookmark.data.model.UserScript
import java.util.UUID
import java.util.regex.Pattern

/**
 * 油猴脚本元数据解析器 + URL 匹配器
 */
object UserScriptParser {

    /**
     * 从脚本源码解析元数据，返回 UserScript 对象
     */
    fun parse(sourceCode: String): UserScript {
        val regex = "(^|\\s)((//)|(\\*))\\s+@([a-zA-Z0-9:_-]+)\\s+(.+)"
        val matcher = Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(sourceCode)

        val matchPatterns = mutableListOf<String>()
        val runAt = mutableListOf<String>()
        val grant = mutableListOf<String>()
        val connect = mutableListOf<String>()
        val requireUrls = mutableListOf<String>()
        val resource = mutableListOf<String>()

        var name = ""
        var author = ""
        var description = ""
        var version = ""
        var updateUrl = ""

        while (matcher.find()) {
            if (matcher.groupCount() != 6) continue
            val key = matcher.group(5) ?: continue
            val value = matcher.group(6) ?: continue

            when {
                key.equals("name", true) -> if (value.trim().isNotEmpty()) name = value.trim()
                key.equals("author", true) -> author = value.trim()
                key.equals("description", true) -> description = value.trim()
                key.equals("version", true) -> version = value.trim()
                key.equals("run-at", true) -> if (value.trim().isNotEmpty()) runAt.add(value.trim())
                key.equals("updateURL", true) -> if (value.trim().isNotEmpty()) updateUrl = value.trim()
                key.equals("match", true) || key.equals("include", true) -> {
                    val v = value.trim()
                    if (v.isNotEmpty() && v !in matchPatterns) matchPatterns.add(v)
                }
                key.equals("grant", true) -> if (value.trim().isNotEmpty()) grant.add(value.trim())
                key.equals("connect", true) -> if (value.trim().isNotEmpty()) connect.add(value.trim())
                key.equals("require", true) -> if (value.trim().isNotEmpty() && value.trim() !in requireUrls) requireUrls.add(value.trim())
                key.equals("resource", true) -> if (value.trim().isNotEmpty()) resource.add(value.trim())
            }
        }

        return UserScript(
            name = name.ifEmpty { "未命名脚本" },
            matchPatterns = matchPatterns,
            runAt = runAt.ifEmpty { listOf("document-end") },
            grant = grant,
            connect = connect,
            requireUrls = requireUrls,
            resource = resource,
            version = version,
            author = author,
            description = description,
            updateUrl = updateUrl,
            scriptId = UUID.randomUUID().toString(),
            sourceCode = sourceCode
        )
    }

    /**
     * 匹配 URL 是否适用指定脚本
     */
    fun matchesUrl(url: String, patterns: List<String>): Boolean {
        return patterns.any { pattern -> matchPattern(url, pattern) }
    }

    private fun matchPattern(url: String, pattern: String): Boolean {
        if (pattern.isEmpty()) return false
        return try {
            if (pattern.startsWith("/") && pattern.endsWith("/")) {
                url.matches(Regex(pattern.substring(1, pattern.length - 1)))
            } else if (!pattern.contains("*")) {
                url == pattern
            } else {
                val regex = pattern.replace(".", "\\.")
                    .replace("?", "\\?")
                    .replace("*", ".*")
                    .replace("+", "\\+")
                url.matches(Regex(regex))
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * 根据 URL 和运行时机获取匹配的脚本列表
     */
    fun getMatchingScripts(
        url: String,
        runAt: String,
        scripts: List<UserScript>
    ): List<UserScript> {
        return scripts.filter { script ->
            script.enabled &&
                script.runAt.any { it.equals(runAt, ignoreCase = true) } &&
                matchesUrl(url, script.matchPatterns)
        }
    }

    /**
     * 比较版本号
     * @return 正数表示 v1 > v2，负数表示 v1 < v2，0 表示相等
     */
    fun compareVersion(v1: String, v2: String): Int {
        if (v1.isEmpty() && v2.isEmpty()) return 0
        if (v1.isEmpty()) return -1
        if (v2.isEmpty()) return 1
        val parts1 = v1.split(".").map { it.toIntOrNull() ?: 0 }
        val parts2 = v2.split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(parts1.size, parts2.size)) {
            val p1 = parts1.getOrNull(i) ?: 0
            val p2 = parts2.getOrNull(i) ?: 0
            if (p1 != p2) return p1 - p2
        }
        return 0
    }
}
