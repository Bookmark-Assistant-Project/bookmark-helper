package com.yunqian.bookmark.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yunqian.bookmark.data.model.OperationLog
import com.yunqian.bookmark.data.repository.OperationLogRepository
import com.yunqian.bookmark.data.repository.OperationLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class OperationLogUiState(
    val logs: List<OperationLog> = emptyList(),
    val selectedIds: Set<Long> = emptySet(),
    val isSelectMode: Boolean = false,
    val undoResult: String? = null,
    val isLoading: Boolean = false
)

class OperationLogViewModel(
    private val logRepository: OperationLogRepository,
    private val operationLogger: OperationLogger
) : ViewModel() {

    private val _uiState = MutableStateFlow(OperationLogUiState())
    val uiState: StateFlow<OperationLogUiState> = _uiState

    init {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            logRepository.getAllLogs().collect { logs ->
                _uiState.value = _uiState.value.copy(logs = logs, isLoading = false)
            }
        }
    }

    fun toggleSelectMode() {
        _uiState.value = _uiState.value.copy(
            isSelectMode = !_uiState.value.isSelectMode,
            selectedIds = emptySet()
        )
    }

    fun toggleSelection(logId: Long) {
        val current = _uiState.value.selectedIds.toMutableSet()
        if (current.contains(logId)) current.remove(logId) else current.add(logId)
        _uiState.value = _uiState.value.copy(selectedIds = current)
    }

    fun selectAll() {
        val activeLogs = _uiState.value.logs.filter { !it.undone }
        _uiState.value = _uiState.value.copy(selectedIds = activeLogs.map { it.id }.toSet())
    }

    fun undoSelected() {
        val ids = _uiState.value.selectedIds.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val results = operationLogger.undoBatch(ids)
            val successCount = results.count { it.isSuccess }
            val failCount = results.count { it.isFailure }
            val msg = buildString {
                append("已撤回 $successCount 条操作")
                if (failCount > 0) append("，$failCount 条失败")
            }
            _uiState.value = _uiState.value.copy(
                selectedIds = emptySet(),
                isSelectMode = false,
                undoResult = msg
            )
        }
    }

    fun undoSingle(logId: Long) {
        viewModelScope.launch {
            val result = operationLogger.undo(logId)
            _uiState.value = _uiState.value.copy(
                undoResult = result.getOrElse { "撤回失败: ${it.message}" }
            )
        }
    }

    fun clearResult() {
        _uiState.value = _uiState.value.copy(undoResult = null)
    }
}
