package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.model.QuizAttemptRecord
import com.example.model.SavedReviewer
import com.example.repository.StudyRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeDashboardUiState(
    val totalReviewers: Int = 0,
    val totalQuizzesTaken: Int = 0,
    val averageQuizPercent: Int? = null,
    val recentReviewers: List<SavedReviewer> = emptyList(),
    val recentQuizAttempts: List<QuizAttemptRecord> = emptyList(),
    val latestReviewer: SavedReviewer? = null,
    val errorMessage: String? = null
)

class HomeDashboardViewModel(
    studyRepository: StudyRepository
) : ViewModel() {

    val uiState: StateFlow<HomeDashboardUiState> = combine(
        studyRepository.observeAllReviewers(),
        studyRepository.observeAllQuizAttempts()
    ) { reviewers, attempts ->
        val avg = if (attempts.isNotEmpty()) {
            attempts.map { it.percentage }.average().toInt()
        } else {
            null
        }
        HomeDashboardUiState(
            totalReviewers = reviewers.size,
            totalQuizzesTaken = attempts.size,
            averageQuizPercent = avg,
            recentReviewers = reviewers.take(4),
            recentQuizAttempts = attempts.take(4),
            latestReviewer = reviewers.firstOrNull(),
            errorMessage = null
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        emit(
            HomeDashboardUiState(
                errorMessage = error.message ?: "Unable to load your study dashboard."
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeDashboardUiState()
    )

    class Factory(
        private val studyRepository: StudyRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeDashboardViewModel(studyRepository) as T
        }
    }
}
