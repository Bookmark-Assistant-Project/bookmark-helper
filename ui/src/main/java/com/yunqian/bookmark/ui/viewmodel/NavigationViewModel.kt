package com.yunqian.bookmark.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yunqian.bookmark.data.model.Bookmark
import com.yunqian.bookmark.data.model.Folder
import com.yunqian.bookmark.data.model.SearchEngine
import com.yunqian.bookmark.data.model.SearchHistory
import com.yunqian.bookmark.data.repository.BookmarkRepository
import com.yunqian.bookmark.data.repository.SearchEngineRepository
import com.yunqian.bookmark.data.repository.SearchHistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class NavigationUiState(
    val bookmarks: List<Bookmark> = emptyList(),
    val folders: List<Folder> = emptyList(),
    val engines: List<SearchEngine> = emptyList(),
    val searchHistory: List<SearchHistory> = emptyList()
)

class NavigationViewModel(
    private val bookmarkRepository: BookmarkRepository,
    private val searchEngineRepository: SearchEngineRepository,
    private val searchHistoryRepository: SearchHistoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NavigationUiState())
    val uiState: StateFlow<NavigationUiState> = _uiState

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            bookmarkRepository.getAllBookmarks().collect { bookmarks ->
                _uiState.value = _uiState.value.copy(bookmarks = bookmarks)
            }
        }
        viewModelScope.launch {
            bookmarkRepository.getAllFolders().collect { folders ->
                _uiState.value = _uiState.value.copy(folders = folders)
            }
        }
        viewModelScope.launch {
            searchEngineRepository.getAllEngines().collect { engines ->
                _uiState.value = _uiState.value.copy(engines = engines)
            }
        }
        viewModelScope.launch {
            searchHistoryRepository.getAll().collect { history ->
                _uiState.value = _uiState.value.copy(searchHistory = history)
            }
        }
    }
}
