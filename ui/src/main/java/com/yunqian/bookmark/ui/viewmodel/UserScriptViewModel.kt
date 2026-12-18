package com.yunqian.bookmark.ui.viewmodel

import android.app.Application
import android.content.Context
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yunqian.bookmark.data.model.UserScript
import com.yunqian.bookmark.data.repository.UserScriptRepository
import com.yunqian.bookmark.ui.browser.UserScriptParser
import com.yunqian.bookmark.ui.util.AppLogger
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File

class UserScriptViewModel(
    context: Context,
    private val repository: UserScriptRepository
) : ViewModel() {

    private val application: Application = context.applicationContext as Application

    private val _scripts = MutableStateFlow<List<UserScript>>(emptyList())
    val scripts: StateFlow<List<UserScript>> = _scripts.asStateFlow()

    private val _editingScript = MutableStateFlow<UserScript?>(null)
    val editingScript: StateFlow<UserScript?> = _editingScript.asStateFlow()

    private val _showInstallDialog = MutableStateFlow(false)
    val showInstallDialog: StateFlow<Boolean> = _showInstallDialog.asStateFlow()

    private val _pendingSourceCode = MutableStateFlow("")
    val pendingSourceCode: StateFlow<String> = _pendingSourceCode.asStateFlow()

    private val _pendingScriptMeta = MutableStateFlow<UserScript?>(null)
    val pendingScriptMeta: StateFlow<UserScript?> = _pendingScriptMeta.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                repository.getAll().collect { _scripts.value = it }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                AppLogger.e("UserScriptVM", "加载脚本列表失败: ${e.message}")
                _scripts.value = emptyList()
            }
        }
    }

    fun toggleEnabled(script: UserScript) {
        viewModelScope.launch {
            repository.setEnabled(script.id, !script.enabled)
        }
    }

    fun deleteScript(script: UserScript) {
        viewModelScope.launch {
            val file = File(application.filesDir, "scripts/${script.scriptId}.js")
            if (file.exists()) file.delete()
            repository.delete(script)
            Toast.makeText(application, "已删除「${script.name}」", Toast.LENGTH_SHORT).show()
        }
    }

    fun editScript(script: UserScript) {
        _editingScript.value = script
    }

    fun saveScript(script: UserScript, newSourceCode: String) {
        viewModelScope.launch {
            val parsed = UserScriptParser.parse(newSourceCode)
            val updated = script.copy(
                name = parsed.name,
                matchPatterns = parsed.matchPatterns,
                runAt = parsed.runAt,
                grant = parsed.grant,
                connect = parsed.connect,
                requireUrls = parsed.requireUrls,
                resource = parsed.resource,
                version = parsed.version,
                author = parsed.author,
                description = parsed.description,
                updateUrl = parsed.updateUrl,
                sourceCode = newSourceCode,
                updatedAt = System.currentTimeMillis()
            )
            repository.update(updated)
            saveScriptFile(updated)
            _editingScript.value = null
        }
    }

    fun cancelEdit() {
        _editingScript.value = null
    }

    fun prepareInstall(sourceCode: String) {
        val meta = UserScriptParser.parse(sourceCode)
        _pendingSourceCode.value = sourceCode
        _pendingScriptMeta.value = meta
        _showInstallDialog.value = true
    }

    fun confirmInstall() {
        val meta = _pendingScriptMeta.value ?: return
        val source = _pendingSourceCode.value
        viewModelScope.launch {
            val existing = repository.getByScriptId(meta.scriptId)
            if (existing != null) {
                val cmp = UserScriptParser.compareVersion(meta.version, existing.version)
                if (cmp > 0) {
                    val updated = existing.copy(
                        name = meta.name,
                        matchPatterns = meta.matchPatterns,
                        runAt = meta.runAt,
                        grant = meta.grant,
                        version = meta.version,
                        author = meta.author,
                        description = meta.description,
                        updateUrl = meta.updateUrl,
                        sourceCode = source,
                        updatedAt = System.currentTimeMillis()
                    )
                    repository.update(updated)
                    saveScriptFile(updated)
                    Toast.makeText(application, "已更新「${meta.name}」", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(application, "已安装相同或更新版本", Toast.LENGTH_SHORT).show()
                }
            } else {
                val newScript = meta.copy(sourceCode = source)
                val id = repository.insert(newScript)
                saveScriptFile(newScript.copy(id = id))
                Toast.makeText(application, "已安装「${meta.name}」", Toast.LENGTH_SHORT).show()
            }
            _showInstallDialog.value = false
            _pendingSourceCode.value = ""
            _pendingScriptMeta.value = null
        }
    }

    fun cancelInstall() {
        _showInstallDialog.value = false
        _pendingSourceCode.value = ""
        _pendingScriptMeta.value = null
    }

    fun newScript() {
        val template = """
// ==UserScript==
// @name        新脚本
// @version     1.0
// @author      我
// @match       *://*/*
// @run-at      document-end
// @grant       none
// ==/UserScript==

(function() {
    'use strict';
    // 在此编写脚本代码
})();
""".trimIndent()
        prepareInstall(template)
    }

    private fun saveScriptFile(script: UserScript) {
        val dir = File(application.filesDir, "scripts")
        dir.mkdirs()
        val file = File(dir, "${script.scriptId}.js")
        file.writeText(script.sourceCode)
    }

    fun getScriptsForUrl(url: String, runAt: String): List<UserScript> {
        return UserScriptParser.getMatchingScripts(url, runAt, _scripts.value)
    }

    fun getScriptCode(scriptId: String): String? {
        val file = File(application.filesDir, "scripts/$scriptId.js")
        return if (file.exists()) file.readText() else null
    }
}
