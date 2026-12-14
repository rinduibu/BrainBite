package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.model.SavedReviewer
import com.example.model.StudyLanguage
import com.example.repository.StudyRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SavedReviewersUiState(
    val reviewers: List<SavedReviewer> = emptyList(),
    val searchQuery: String = "",
    val selectedLanguageFilter: StudyLanguage? = null,
    val totalCount: Int = 0,
    val errorMessage: String? = null
)

class SavedReviewersViewModel(
    private val studyRepository: StudyRepository,
    private val userId: String
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val languageFilter = MutableStateFlow<StudyLanguage?>(null)
    private val actionError = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SavedReviewersUiState> = combine(
        studyRepository.observeAllReviewers(userId),
        searchQuery,
        languageFilter,
        actionError
    ) { all, query, lang, err ->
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
            totalCount = all.size,
            errorMessage = err
        )
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        emit(
            SavedReviewersUiState(
                searchQuery = searchQuery.value,
                selectedLanguageFilter = languageFilter.value,
                errorMessage = rootError.message ?: "Unable to load saved reviewers."
            )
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

    fun clearErrorMessage() {
        actionError.value = null
    }

    fun deleteReviewer(id: String) {
        viewModelScope.launch {
            studyRepository.deleteReviewer(userId, id).onFailure { err ->
                actionError.value = err.localizedMessage ?: "Failed to delete reviewer."
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            studyRepository.clearAllStudyHistory(userId).onFailure { err ->
                actionError.value = err.localizedMessage ?: "Failed to clear study history."
            }
        }
    }

    class Factory(
        private val studyRepository: StudyRepository,
        private val userId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SavedReviewersViewModel(studyRepository, userId) as T
        }
    }
}
