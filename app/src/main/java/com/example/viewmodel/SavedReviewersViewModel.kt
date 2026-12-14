package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.model.SavedReviewer
import com.example.model.StudyLanguage
import com.example.repository.StudyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SavedReviewersUiState(
    val reviewers: List<SavedReviewer> = emptyList(),
    val searchQuery: String = "",
    val selectedLanguageFilter: StudyLanguage? = null,
    val totalCount: Int = 0
)

class SavedReviewersViewModel(
    private val studyRepository: StudyRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val languageFilter = MutableStateFlow<StudyLanguage?>(null)

    val uiState: StateFlow<SavedReviewersUiState> = combine(
        studyRepository.allReviewers,
        searchQuery,
        languageFilter
    ) { all, query, lang ->
        val trimmed = query.trim()
        val filtered = all.filter { item ->
            val matchesQuery = trimmed.isEmpty() ||
                item.lessonTitle.contains(trimmed, ignoreCase = true) ||
                item.subject.contains(trimmed, ignoreCase = true)
            val matchesLang = lang == null || item.language == lang
            matchesQuery && matchesLang
        }
        SavedReviewersUiState(
            reviewers = filtered,
            searchQuery = query,
            selectedLanguageFilter = lang,
            totalCount = all.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SavedReviewersUiState()
    )

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun selectLanguageFilter(language: StudyLanguage?) {
        languageFilter.value = language
    }

    fun deleteReviewer(id: Long) {
        viewModelScope.launch {
            studyRepository.deleteReviewer(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            studyRepository.clearAllStudyHistory()
        }
    }

    class Factory(
        private val studyRepository: StudyRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SavedReviewersViewModel(studyRepository) as T
        }
    }
}
