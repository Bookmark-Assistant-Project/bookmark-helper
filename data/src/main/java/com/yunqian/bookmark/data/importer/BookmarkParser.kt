package com.yunqian.bookmark.data.importer

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.yunqian.bookmark.data.model.Bookmark
import com.yunqian.bookmark.data.model.ImportResult
import org.json.JSONArray
import org.json.JSONObject
import java.io.*
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream

class BookmarkParser(private val context: Context) {

    fun parseDb(inputStream: InputStream, source: String): ImportResult {
        val tmp = File(context.cacheDir, "db_${System.currentTimeMillis()}.db")
        tmp.outputStream().use { inputStream.copyTo(it) }
        val folders = mutableMapOf<String, MutableList<Bookmark>>()
        val hierarchy = mutableMapOf<String, String?>()
        folders["默认"] = mutableListOf()
        try {
            SQLiteDatabase.openDatabase(tmp.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
                    val tables = mutableListOf<String>()
                    while (c.moveToNext()) tables.add(c.getString(0))
                    for (t in tables) {
                        when {
                            t == "bookmarks" -> parseXiaomi(db, t, folders, hierarchy, source)
                            t == "bookmark" -> parseQuark(db, t, folders, hierarchy, source)
                            t in listOf("mtt_bookmarks","pc_bookmark","pad_bookmark","mainbookmark") -> parseQQ(db, t, folders, hierarchy, source)
                        }
                    }
                }
            }
        } catch (_: Exception) {}
        tmp.delete()
        return ImportResult(0, 0, 0, source, folders, hierarchy)
    }

    private fun parseXiaomi(
        db: SQLiteDatabase, table: String,
        folders: MutableMap<String, MutableList<Bookmark>>,
        hierarchy: MutableMap<String, String?>,
        src: String
    ) {
        db.rawQuery("SELECT * FROM $table", null).use { c ->
            val fm = mutableMapOf<Int, String>()
            while (c.moveToNext()) {
                val t = c.getString(c.getColumnIndexOrThrow("title")) ?: continue
                val u = c.getString(c.getColumnIndexOrThrow("url")) ?: ""
                val fid = c.getInt(c.getColumnIndexOrThrow("folder"))
                val pid = c.getInt(c.getColumnIndexOrThrow("parent"))
                val id = c.getInt(c.getColumnIndexOrThrow("_id"))
                if (fid == 1) {
                    fm[id] = t
                    if (t !in folders) folders[t] = mutableListOf()
                    val parentName = fm[pid]
                    hierarchy[t] = parentName
                } else {
                    val pn = fm[pid] ?: "默认"
                    if (pn !in folders) folders[pn] = mutableListOf()
                    if (u.isNotEmpty()) folders[pn]!!.add(Bookmark(title = t, url = u, source = src))
                }
            }
        }
    }

    private fun parseQuark(
        db: SQLiteDatabase, table: String,
        folders: MutableMap<String, MutableList<Bookmark>>,
        hierarchy: MutableMap<String, String?>,
        src: String
    ) {
        db.rawQuery("SELECT * FROM $table", null).use { c ->
            while (c.moveToNext()) {
                val t = c.getString(c.getColumnIndexOrThrow("title")) ?: continue
                val u = c.getString(c.getColumnIndexOrThrow("url")) ?: ""
                val path = c.getString(c.getColumnIndexOrThrow("path")) ?: ""
                if (c.getInt(c.getColumnIndexOrThrow("folder")) == 0) {
                    if (path.isNotEmpty() && "/" in path) {
                        val parts = path.split("/")
                        var currentParent: String? = null
                        for (part in parts) {
                            if (part.isEmpty()) continue
                            if (part !in folders) {
                                folders[part] = mutableListOf()
                                hierarchy[part] = currentParent ?: "默认"
                            }
                            currentParent = part
                        }
                        val leafFolder = parts.last { it.isNotEmpty() }
                        if (u.isNotEmpty()) folders[leafFolder]!!.add(Bookmark(title = t, url = u, source = src))
                    } else {
                        val fn = if (path.isEmpty()) "默认" else path
                        if (fn !in folders) folders[fn] = mutableListOf()
                        if (u.isNotEmpty()) folders[fn]!!.add(Bookmark(title = t, url = u, source = src))
                    }
                }
            }
        }
    }

    private fun parseQQ(
        db: SQLiteDatabase, table: String,
        folders: MutableMap<String, MutableList<Bookmark>>,
        hierarchy: MutableMap<String, String?>,
        src: String
    ) {
        db.rawQuery("SELECT * FROM $table", null).use { c ->
            val fm = mutableMapOf<String, String>()
            while (c.moveToNext()) {
                val t = c.getString(c.getColumnIndexOrThrow("title")) ?: continue
                val u = c.getString(c.getColumnIndexOrThrow("url")) ?: ""
                val folder = c.getInt(c.getColumnIndexOrThrow("folder"))
                val uuid = c.getString(c.getColumnIndexOrThrow("uuid")) ?: ""
                val puuid = c.getString(c.getColumnIndexOrThrow("parent_uuid")) ?: ""
                if (folder == 1) {
                    fm[uuid] = t
                    if (t !in folders) folders[t] = mutableListOf()
                    val parentName = fm[puuid]
                    hierarchy[t] = parentName
                } else {
                    val pn = fm[puuid] ?: "默认"
                    if (pn !in folders) folders[pn] = mutableListOf()
                    if (u.isNotEmpty()) folders[pn]!!.add(Bookmark(title = t, url = u, source = src))
                }
            }
        }
    }

    fun parseMbak(inputStream: InputStream, source: String): ImportResult {
        val folders = mutableMapOf<String, MutableList<Bookmark>>()
        val hierarchy = mutableMapOf<String, String?>()
        folders["默认"] = mutableListOf()
        try {
            ZipInputStream(inputStream).use { zis ->
                var e = zis.nextEntry
                while (e != null) {
                    if (e.name == "bak2/bookmark.json") {
                        val json = zis.bufferedReader().use { it.readText() }
                        val arr = JSONArray(json)
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            parseMbakItem(obj, folders, hierarchy, source, null)
                        }
                    }
                    e = zis.nextEntry
                }
            }
        } catch (_: Exception) {}
        return ImportResult(0, 0, 0, source, folders, hierarchy)
    }

    private fun parseMbakItem(
        obj: JSONObject,
        folders: MutableMap<String, MutableList<Bookmark>>,
        hierarchy: MutableMap<String, String?>,
        src: String,
        parentName: String?
    ) {
        val name = obj.optString("name", "默认")
        if (obj.optInt("type", 0) == 15) {
            if (name !in folders) {
                folders[name] = mutableListOf()
                hierarchy[name] = parentName
            }
            obj.optJSONArray("datas")?.let { datas ->
                for (j in 0 until datas.length()) {
                    val item = datas.getJSONObject(j)
                    if (item.optInt("type", 0) == 15) {
                        parseMbakItem(item, folders, hierarchy, src, name)
                    } else {
                        val u = item.optString("url", "")
                        if (u.isNotEmpty()) folders[name]!!.add(
                            Bookmark(title = item.optString("name", ""), url = u, source = src)
                        )
                    }
                }
            }
        } else {
            val u = obj.optString("url", "")
            if (u.isNotEmpty()) folders["默认"]!!.add(
                Bookmark(title = obj.optString("name", ""), url = u, source = src)
            )
        }
    }

    fun parseBack(inputStream: InputStream, source: String): ImportResult {
        val folders = mutableMapOf<String, MutableList<Bookmark>>()
        val hierarchy = mutableMapOf<String, String?>()
        folders["默认"] = mutableListOf()
        val tmp = File(context.cacheDir, "bk_${System.currentTimeMillis()}.zip")
        try {
            tmp.outputStream().use { inputStream.copyTo(it) }
            ZipFile(tmp).use { zip ->
                val entry = zip.getEntry("bookmark.back")
                    ?: return ImportResult(0, 0, 0, source, folders, hierarchy)
                parseRainSee(
                    zip.getInputStream(entry).bufferedReader().use { it.readText() },
                    folders, hierarchy, source
                )
            }
        } catch (_: Exception) {}
        finally { tmp.delete() }
        return ImportResult(0, 0, 0, source, folders, hierarchy)
    }

    private fun parseRainSee(
        json: String,
        folders: MutableMap<String, MutableList<Bookmark>>,
        hierarchy: MutableMap<String, String?>,
        src: String
    ) {
        try {
            val arr = JSONArray(json)
            fun walk(data: JSONObject, parentName: String?) {
                val fn = data.optString("title", "默认").ifEmpty { parentName ?: "默认" }
                if (fn !in folders) {
                    folders[fn] = mutableListOf()
                    hierarchy[fn] = parentName
                }
                data.optJSONArray("children")?.let { children ->
                    for (i in 0 until children.length()) {
                        val child = children.getJSONObject(i)
                        if (child.optString("type", "") == "folder") walk(child, fn)
                        else {
                            val u = child.optString("url", "")
                            if (u.isNotEmpty()) folders[fn]!!.add(
                                Bookmark(title = child.optString("title", ""), url = u, source = src)
                            )
                        }
                    }
                } ?: run {
                    val u = data.optString("url", "")
                    if (u.isNotEmpty()) folders[fn]!!.add(
                        Bookmark(title = data.optString("title", ""), url = u, source = src)
                    )
                }
            }
            for (i in 0 until arr.length()) walk(arr.getJSONObject(i), "默认")
        } catch (_: Exception) {}
    }

    fun parseZip(inputStream: InputStream, source: String): ImportResult {
        val folders = mutableMapOf<String, MutableList<Bookmark>>()
        val hierarchy = mutableMapOf<String, String?>()
        folders["默认"] = mutableListOf()
        val tmp = File(context.cacheDir, "zp_${System.currentTimeMillis()}.zip")
        try {
            tmp.outputStream().use { inputStream.copyTo(it) }
            ZipFile(tmp).use { zip ->
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val e = entries.nextElement()
                    if (e.name == "bookmarks.html") {
                        parseNetscape(
                            zip.getInputStream(e).bufferedReader().use { it.readText() },
                            folders, hierarchy, source
                        )
                    }
                }
            }
        } catch (_: Exception) {}
        finally { tmp.delete() }
        return ImportResult(0, 0, 0, source, folders, hierarchy)
    }

    fun parseBf(inputStream: InputStream, source: String): ImportResult {
        val folders = mutableMapOf<String, MutableList<Bookmark>>()
        val hierarchy = mutableMapOf<String, String?>()
        folders["默认"] = mutableListOf()
        try {
            val content = inputStream.bufferedReader().use { it.readText() }
            val blockR = Regex("""#スタート#(.*?)#終わった#""", RegexOption.DOT_MATCHES_ALL)
            val itemR = Regex("""\{#标题是#:(.*?)#网址是#:(.*?)#时间是#:.*?\}""")
            for (block in blockR.findAll(content)) {
                val rawFolder = block.groupValues[1].trim().substringBefore("#")
                val fn = try { java.net.URLDecoder.decode(rawFolder, "UTF-8") } catch (_: Exception) { rawFolder }
                if (fn !in folders) {
                    folders[fn] = mutableListOf()
                    hierarchy[fn] = null
                }
                for (item in itemR.findAll(block.value)) {
                    val title = try { java.net.URLDecoder.decode(item.groupValues[1].trim(), "UTF-8") } catch (_: Exception) { item.groupValues[1].trim() }
                    val u = try { java.net.URLDecoder.decode(item.groupValues[2].trim(), "UTF-8") } catch (_: Exception) { item.groupValues[2].trim() }
                    if (u.isNotEmpty()) folders[fn]!!.add(Bookmark(title = title, url = u, source = source))
                }
            }
        } catch (_: Exception) {}
        return ImportResult(0, 0, 0, source, folders, hierarchy)
    }

    fun parseHtml(inputStream: InputStream, source: String): ImportResult {
        val folders = mutableMapOf<String, MutableList<Bookmark>>()
        val hierarchy = mutableMapOf<String, String?>()
        folders["默认"] = mutableListOf()
        try {
            parseNetscape(
                inputStream.bufferedReader().use { it.readText() },
                folders, hierarchy, source
            )
        } catch (_: Exception) {}
        return ImportResult(0, 0, 0, source, folders, hierarchy)
    }

    private fun parseNetscape(
        html: String,
        folders: MutableMap<String, MutableList<Bookmark>>,
        hierarchy: MutableMap<String, String?>,
        src: String
    ) {
        val stack = mutableListOf("默认")
        val h3R = Regex("""<H3[^>]*>(.*?)</H3>""", RegexOption.IGNORE_CASE)
        val aR = Regex("""<A\s+[^>]*HREF="([^"]*)"[^>]*>(.*?)</A>""", RegexOption.IGNORE_CASE)
        var inDl = false
        for (line in html.lines()) {
            val t = line.trim()
            when {
                t.contains("<DL>", true) -> inDl = true
                t.contains("</DL>", true) -> {
                    if (stack.size > 1) stack.removeAt(stack.lastIndex)
                    inDl = false
                }
                t.contains("<H3", true) -> h3R.find(t)?.let { m ->
                    val fn = m.groupValues[1].trim().let {
                        if (it in listOf("Bookmarks", "书签栏", "收藏夹栏")) src else it
                    }
                    if (fn !in folders) {
                        folders[fn] = mutableListOf()
                        val parentName = if (inDl && stack.size > 1) stack.lastOrNull() else null
                        hierarchy[fn] = parentName
                    }
                    if (inDl) stack.add(fn)
                }
                t.contains("<A ", true) -> aR.find(t)?.let { m ->
                    val u = m.groupValues[1].trim()
                    val title = m.groupValues[2].trim()
                    if (u.isNotEmpty() && title.isNotEmpty() && !u.startsWith("javascript:")) {
                        val cf = stack.lastOrNull() ?: "默认"
                        if (cf !in folders) folders[cf] = mutableListOf()
                        folders[cf]!!.add(Bookmark(title = title, url = u, source = src))
                    }
                }
            }
        }
    }

    fun parseJson(inputStream: InputStream, source: String): ImportResult {
        val folders = mutableMapOf<String, MutableList<Bookmark>>()
        val hierarchy = mutableMapOf<String, String?>()
        folders["默认"] = mutableListOf()
        try {
            val json = inputStream.bufferedReader().use { it.readText() }
            fun extract(obj: JSONObject, parentName: String?) {
                for (key in obj.keys()) {
                    val v = obj.get(key)
                    when (v) {
                        is JSONObject -> {
                            val t = v.optString("title", "")
                            val u = v.optString("url", "")
                            if (t.isNotEmpty() && u.isNotEmpty()) {
                                val fn = if (parentName == "默认" && key != "默认") key else parentName ?: "默认"
                                if (fn !in folders) folders[fn] = mutableListOf()
                                folders[fn]!!.add(Bookmark(title = t, url = u, source = source))
                            } else {
                                val fn = key
                                if (fn !in folders) {
                                    folders[fn] = mutableListOf()
                                    hierarchy[fn] = parentName
                                }
                                extract(v, fn)
                            }
                        }
                        is JSONArray -> {
                            val fn = if (parentName == "默认" && key != "默认") key else parentName ?: "默认"
                            if (fn !in folders && fn != "默认") {
                                folders[fn] = mutableListOf()
                                hierarchy[fn] = parentName
                            }
                            for (i in 0 until v.length()) {
                                val item = v.getJSONObject(i)
                                val t = item.optString("title", item.optString("name", ""))
                                val u = item.optString("url", "")
                                if (t.isNotEmpty() && u.isNotEmpty()) {
                                    if (fn !in folders) folders[fn] = mutableListOf()
                                    folders[fn]!!.add(Bookmark(title = t, url = u, source = source))
                                } else {
                                    extract(item, fn)
                                }
                            }
                        }
                    }
                }
            }
            if (json.trimStart().startsWith("[")) {
                JSONArray(json).let { for (i in 0 until it.length()) extract(it.getJSONObject(i), "默认") }
            } else {
                extract(JSONObject(json), "默认")
            }
        } catch (_: Exception) {}
        return ImportResult(0, 0, 0, source, folders, hierarchy)
    }
}
