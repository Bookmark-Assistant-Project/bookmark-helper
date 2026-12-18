package com.yunqian.bookmark.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yunqian.bookmark.data.model.Bookmark
import com.yunqian.bookmark.data.repository.BookmarkRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class BookmarkHomeUiState(
    val homeBookmarks: List<Bookmark> = listOf(),
    val isGridLayout: Boolean = true,
    val isLoading: Boolean = false,
    val error: String? = null
)

class BookmarkHomeViewModel(
    private val bookmarkRepository: BookmarkRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BookmarkHomeUiState())
    val uiState: StateFlow<BookmarkHomeUiState> = _uiState

    init {
        loadHomeBookmarks()
    }

    private fun loadHomeBookmarks() {
        viewModelScope.launch {
            bookmarkRepository.getHomeBookmarks().collect { bookmarks ->
                _uiState.value = _uiState.value.copy(homeBookmarks = bookmarks)
            }
        }
    }

    fun toggleLayout() {
        _uiState.value = _uiState.value.copy(isGridLayout = !_uiState.value.isGridLayout)
    }

    fun toggleHomeBookmark(bookmark: Bookmark) {
        viewModelScope.launch {
            try {
                bookmarkRepository.updateBookmark(bookmark.copy(isHomeBookmark = !bookmark.isHomeBookmark))
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "操作失败: ${e.message}")
            }
        }
    }
}
