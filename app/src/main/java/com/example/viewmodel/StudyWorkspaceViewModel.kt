package com.example.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.DocumentImportResult
import com.example.ai.SampleStudyData
import com.example.model.FlashcardItem
import com.example.model.FlashcardStatus
import com.example.model.GeneratedReviewer
import com.example.model.PdfAttachment
import com.example.model.SavedReviewer
import com.example.model.StudyDifficulty
import com.example.model.StudyLanguage
import com.example.navigation.BrainBiteRoutes
import com.example.repository.StudyRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface GenerationState {
    data object Idle : GenerationState
    data class Loading(
        val receivedChars: Int = 0,
        val message: String = "Analyzing your notes with Gemini..."
    ) : GenerationState
    data object Success : GenerationState
    data class Error(val message: String) : GenerationState
}

data class ActiveReviewerSession(
    val savedId: String? = null,
    val reviewer: GeneratedReviewer,
    val isSaved: Boolean = false,
    val isGeneratingMoreFlashcards: Boolean = false,
    val actionMessage: String? = null
)

data class AttachedPhotoNote(
    val id: Long = System.nanoTime(),
    val bitmap: Bitmap
)

data class AttachedPdfNote(
    val id: Long = System.nanoTime(),
    val fileName: String,
    val pdfBytes: ByteArray,
    val pageCount: Int,
    val sizeKb: Int,
    val previewBitmap: Bitmap?
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AttachedPdfNote) return false
        return id == other.id && fileName == other.fileName && pageCount == other.pageCount && sizeKb == other.sizeKb
    }

    override fun hashCode(): Int = id.hashCode()
}

data class CreateFormState(
    val lessonTitle: String = "",
    val subject: String = "",
    val notes: String = "",
    val attachedPhotos: List<AttachedPhotoNote> = emptyList(),
    val attachedPdfs: List<AttachedPdfNote> = emptyList(),
    val documentStatusMessage: String? = null,
    val language: StudyLanguage = StudyLanguage.ENGLISH,
    val difficulty: StudyDifficulty = StudyDifficulty.MEDIUM,
    val validationError: String? = null
)

class StudyWorkspaceViewModel(
    private val studyRepository: StudyRepository,
    private val userId: String
) : ViewModel() {

    private val _formState = MutableStateFlow(CreateFormState())
    val formState: StateFlow<CreateFormState> = _formState.asStateFlow()

    private val _generationState = MutableStateFlow<GenerationState>(GenerationState.Idle)
    val generationState: StateFlow<GenerationState> = _generationState.asStateFlow()

    private val _activeSession = MutableStateFlow<ActiveReviewerSession?>(null)
    val activeSession: StateFlow<ActiveReviewerSession?> = _activeSession.asStateFlow()

    fun syncDefaultLanguage(language: StudyLanguage) {
        _formState.update { current ->
            if (current.notes.isBlank() && current.lessonTitle.isBlank()) {
                current.copy(language = language)
            } else {
                current
            }
        }
    }

    fun updateLessonTitle(value: String) {
        _formState.update { it.copy(lessonTitle = value, validationError = null) }
    }

    fun updateSubject(value: String) {
        _formState.update { it.copy(subject = value, validationError = null) }
    }

    fun updateNotes(value: String) {
        _formState.update { it.copy(notes = value, validationError = null) }
    }

    fun updateLanguage(language: StudyLanguage) {
        _formState.update { it.copy(language = language) }
    }

    fun updateDifficulty(difficulty: StudyDifficulty) {
        _formState.update { it.copy(difficulty = difficulty) }
    }

    fun addPhotoNote(bitmap: Bitmap) {
        _formState.update { current ->
            if (current.attachedPhotos.size >= 3) {
                current.copy(validationError = "You can attach up to 3 photo notes at a time.")
            } else {
                current.copy(
                    attachedPhotos = current.attachedPhotos + AttachedPhotoNote(bitmap = bitmap),
                    validationError = null
                )
            }
        }
    }

    fun removePhotoNote(photoId: Long) {
        _formState.update { current ->
            current.copy(
                attachedPhotos = current.attachedPhotos.filterNot { it.id == photoId },
                validationError = null
            )
        }
    }

    fun applyImportedDocument(result: DocumentImportResult) {
        _formState.update { current ->
            when (result) {
                is DocumentImportResult.TextNotes -> {
                    val combinedNotes = if (current.notes.isBlank()) {
                        result.text
                    } else {
                        "${current.notes.trim()}\n\n--- Imported from ${result.fileName} ---\n${result.text}"
                    }
                    val updatedTitle = current.lessonTitle.ifBlank { result.suggestedTitle }
                    val status = if (result.wasTruncated) {
                        "Imported ${result.fileName} (trimmed to 30,000 characters)."
                    } else {
                        "Imported text notes from ${result.fileName}."
                    }
                    current.copy(
                        lessonTitle = updatedTitle,
                        notes = combinedNotes,
                        documentStatusMessage = status,
                        validationError = null
                    )
                }
                is DocumentImportResult.PdfDocument -> {
                    if (current.attachedPdfs.size >= 2) {
                        current.copy(
                            documentStatusMessage = "You can attach up to 2 PDF handouts at a time."
                        )
                    } else {
                        val updatedTitle = current.lessonTitle.ifBlank { result.suggestedTitle }
                        val pdfItem = AttachedPdfNote(
                            fileName = result.fileName,
                            pdfBytes = result.pdfBytes,
                            pageCount = result.pageCount,
                            sizeKb = result.sizeKb,
                            previewBitmap = result.previewBitmap
                        )
                        current.copy(
                            lessonTitle = updatedTitle,
                            attachedPdfs = current.attachedPdfs + pdfItem,
                            documentStatusMessage = "Attached ${result.fileName} (${result.pageCount} page${if (result.pageCount == 1) "" else "s"}).",
                            validationError = null
                        )
                    }
                }
                is DocumentImportResult.Error -> {
                    current.copy(documentStatusMessage = result.message)
                }
            }
        }
    }

    fun removePdfNote(pdfId: Long) {
        _formState.update { current ->
            current.copy(
                attachedPdfs = current.attachedPdfs.filterNot { it.id == pdfId },
                documentStatusMessage = null,
                validationError = null
            )
        }
    }

    fun fillSampleNotesForDemo() {
        _formState.update {
            it.copy(
                lessonTitle = SampleStudyData.sampleNotesTitle,
                subject = SampleStudyData.sampleNotesSubject,
                notes = SampleStudyData.sampleNotesText,
                validationError = null
            )
        }
    }

    fun loadSampleDemoReviewer(onReady: () -> Unit) {
        val currentForm = _formState.value
        val demo = studyRepository.createSampleDemoReviewer(
            language = currentForm.language,
            difficulty = currentForm.difficulty
        )
        _activeSession.value = ActiveReviewerSession(
            savedId = null,
            reviewer = demo,
            isSaved = false
        )
        _generationState.value = GenerationState.Success
        onReady()
    }

    fun resetGenerationState() {
        _generationState.value = GenerationState.Idle
    }

    fun clearActionMessage() {
        _activeSession.update { it?.copy(actionMessage = null) }
    }

    fun generateReviewer(onSuccessNavigate: () -> Unit) {
        if (_generationState.value is GenerationState.Loading) return

        val form = _formState.value
        val trimmedNotes = form.notes.trim()
        val hasPhotos = form.attachedPhotos.isNotEmpty()
        val hasPdfs = form.attachedPdfs.isNotEmpty()
        if (trimmedNotes.isEmpty() && !hasPhotos && !hasPdfs) {
            _formState.update {
                it.copy(validationError = "Please paste notes, import a PDF/text handout, or attach a photo note.")
            }
            return
        }
        if (trimmedNotes.isNotEmpty() && trimmedNotes.length < 40 && !hasPhotos && !hasPdfs) {
            _formState.update {
                it.copy(validationError = "Please enter at least 40 characters of notes (or attach a PDF or photo note).")
            }
            return
        }

        viewModelScope.launch {
            _generationState.value = GenerationState.Loading(
                receivedChars = 0,
                message = when {
                    hasPdfs -> "Reading your PDF handout and building study bites..."
                    hasPhotos -> "Scanning your photo notes and building study bites..."
                    else -> "Reading your notes and building study bites..."
                }
            )
            try {
                val result = studyRepository.generateReviewerWithGemini(
                    lessonTitle = form.lessonTitle,
                    subject = form.subject,
                    notes = trimmedNotes,
                    attachedImages = form.attachedPhotos.map { it.bitmap },
                    attachedPdfs = form.attachedPdfs.map { PdfAttachment(it.fileName, it.pdfBytes) },
                    language = form.language,
                    difficulty = form.difficulty,
                    onProgressChars = { chars ->
                        _generationState.value = GenerationState.Loading(
                            receivedChars = chars,
                            message = when {
                                chars < 200 -> "Writing summary & simplified explanation..."
                                chars < 700 -> "Extracting key concepts & flashcards..."
                                else -> "Finalizing practice quiz questions..."
                            }
                        )
                    }
                )
                result.onSuccess { generated ->
                    _activeSession.value = ActiveReviewerSession(
                        savedId = null,
                        reviewer = generated,
                        isSaved = false
                    )
                    _generationState.value = GenerationState.Success
                    onSuccessNavigate()
                }.onFailure { err ->
                    _generationState.value = GenerationState.Error(
                        err.message ?: "Failed to generate reviewer. Please try again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _generationState.value = GenerationState.Error(
                    e.localizedMessage ?: "Unexpected error while generating reviewer."
                )
            }
        }
    }

    fun regenerateActiveReviewer(newLanguage: StudyLanguage? = null) {
        val current = _activeSession.value ?: return
        if (_generationState.value is GenerationState.Loading) return

        val targetLanguage = newLanguage ?: current.reviewer.language
        if (current.reviewer.isDemoContent && !studyRepository.isNetworkAvailable()) {
            val demo = studyRepository.createSampleDemoReviewer(
                language = targetLanguage,
                difficulty = current.reviewer.difficulty
            )
            _activeSession.value = current.copy(
                reviewer = demo,
                isSaved = false,
                savedId = null,
                actionMessage = "Updated Demo reviewer to ${targetLanguage.displayName}"
            )
            return
        }

        viewModelScope.launch {
            _generationState.value = GenerationState.Loading(
                message = "Generating in ${targetLanguage.displayName}..."
            )
            try {
                val effectiveSource = buildEffectiveSourceNotes(current.reviewer)
                val result = studyRepository.generateReviewerWithGemini(
                    lessonTitle = current.reviewer.lessonTitle,
                    subject = current.reviewer.subject,
                    notes = effectiveSource,
                    language = targetLanguage,
                    difficulty = current.reviewer.difficulty,
                    onProgressChars = { chars ->
                        _generationState.value = GenerationState.Loading(
                            receivedChars = chars,
                            message = "Translating and adapting reviewer to ${targetLanguage.displayName}..."
                        )
                    }
                )
                result.onSuccess { updated ->
                    _activeSession.value = ActiveReviewerSession(
                        savedId = null,
                        reviewer = updated,
                        isSaved = false,
                        actionMessage = "Reviewer updated in ${targetLanguage.displayName}"
                    )
                    _generationState.value = GenerationState.Success
                }.onFailure { err ->
                    _generationState.value = GenerationState.Error(
                        err.message ?: "Failed to regenerate reviewer."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _generationState.value = GenerationState.Error(
                    e.localizedMessage ?: "Failed to regenerate reviewer."
                )
            }
        }
    }

    fun saveActiveReviewer() {
        val session = _activeSession.value ?: return
        if (session.isSaved && !session.savedId.isNullOrBlank()) return

        viewModelScope.launch {
            studyRepository.saveGeneratedReviewer(userId, session.reviewer)
                .onSuccess { id ->
                    _activeSession.update { current ->
                        current?.copy(
                            savedId = id,
                            isSaved = true,
                            actionMessage = "Reviewer saved to Cloud Reviewers!"
                        )
                    }
                }
                .onFailure { err ->
                    _activeSession.update { current ->
                        current?.copy(
                            actionMessage = err.localizedMessage ?: "Could not save reviewer."
                        )
                    }
                }
        }
    }

    fun loadSavedReviewer(reviewerId: String) {
        if (reviewerId.isBlank() || reviewerId == BrainBiteRoutes.DRAFT_REVIEWER_ID) return
        val existing = _activeSession.value
        if (existing?.savedId == reviewerId && existing.isSaved) return

        viewModelScope.launch {
            studyRepository.getReviewerById(userId, reviewerId)
                .onSuccess { saved ->
                    if (saved != null) {
                        _activeSession.value = ActiveReviewerSession(
                            savedId = saved.id,
                            reviewer = saved.toGeneratedReviewer(),
                            isSaved = true
                        )
                        _generationState.value = GenerationState.Success
                    }
                }
                .onFailure { err ->
                    _activeSession.update { current ->
                        current?.copy(
                            actionMessage = err.localizedMessage ?: "Unable to load saved reviewer."
                        )
                    }
                }
        }
    }

    fun generateMoreFlashcards() {
        val session = _activeSession.value ?: return
        if (session.isGeneratingMoreFlashcards) return

        viewModelScope.launch {
            _activeSession.update { it?.copy(isGeneratingMoreFlashcards = true, actionMessage = null) }
            val result = studyRepository.generateMoreFlashcards(
                lessonTitle = session.reviewer.lessonTitle,
                notes = buildEffectiveSourceNotes(session.reviewer),
                language = session.reviewer.language,
                existingQuestions = session.reviewer.flashcards.map { it.question }
            )
            result.onSuccess { extraCards ->
                val merged = session.reviewer.flashcards + extraCards
                val updatedReviewer = session.reviewer.copy(flashcards = merged)
                session.savedId?.takeIf { it.isNotBlank() }?.let { id ->
                    studyRepository.updateFlashcards(userId, id, merged)
                }
                _activeSession.update {
                    it?.copy(
                        reviewer = updatedReviewer,
                        isGeneratingMoreFlashcards = false,
                        actionMessage = "Added ${extraCards.size} new flashcards!"
                    )
                }
            }.onFailure { err ->
                _activeSession.update {
                    it?.copy(
                        isGeneratingMoreFlashcards = false,
                        actionMessage = err.message ?: "Could not generate extra flashcards."
                    )
                }
            }
        }
    }

    fun updateFlashcardStatus(index: Int, status: FlashcardStatus) {
        val session = _activeSession.value ?: return
        val cards = session.reviewer.flashcards.toMutableList()
        if (index !in cards.indices) return
        cards[index] = cards[index].copy(status = status)
        val updatedReviewer = session.reviewer.copy(flashcards = cards)
        _activeSession.update { it?.copy(reviewer = updatedReviewer) }

        val savedId = session.savedId
        if (!savedId.isNullOrBlank() && session.isSaved) {
            viewModelScope.launch {
                studyRepository.updateFlashcards(userId, savedId, cards)
            }
        }
    }

    fun recordQuizCompletion(score: Int, totalQuestions: Int) {
        val session = _activeSession.value ?: return
        viewModelScope.launch {
            val resolvedId = session.savedId?.takeIf { it.isNotBlank() }
                ?: studyRepository.saveGeneratedReviewer(userId, session.reviewer).getOrNull()
                ?: return@launch

            val savedReviewer = SavedReviewer(
                id = resolvedId,
                lessonTitle = session.reviewer.lessonTitle,
                subject = session.reviewer.subject,
                sourceNotes = session.reviewer.sourceNotes,
                language = session.reviewer.language,
                difficulty = session.reviewer.difficulty,
                summary = session.reviewer.summary,
                simplifiedExplanation = session.reviewer.simplifiedExplanation,
                missingInfoNote = session.reviewer.missingInfoNote,
                keyConcepts = session.reviewer.keyConcepts,
                flashcards = session.reviewer.flashcards,
                quizQuestions = session.reviewer.quizQuestions,
                isDemoContent = session.reviewer.isDemoContent
            )
            studyRepository.recordQuizAttempt(userId, savedReviewer, score, totalQuestions)
            _activeSession.update {
                it?.copy(
                    savedId = resolvedId,
                    isSaved = true
                )
            }
        }
    }

    private fun buildEffectiveSourceNotes(reviewer: GeneratedReviewer): String {
        val raw = reviewer.sourceNotes.trim()
        if (raw.isNotBlank() && !raw.startsWith("[Generated from ")) {
            return raw
        }
        val conceptsText = reviewer.keyConcepts.joinToString("\n") { "- ${it.term}: ${it.definition}" }
        return buildString {
            appendLine("Lesson Summary: ${reviewer.summary}")
            appendLine()
            appendLine("Explanation: ${reviewer.simplifiedExplanation}")
            if (conceptsText.isNotBlank()) {
                appendLine()
                appendLine("Key Concepts:")
                appendLine(conceptsText)
            }
        }.trim()
    }

    private fun SavedReviewer.toGeneratedReviewer(): GeneratedReviewer = GeneratedReviewer(
        lessonTitle = lessonTitle,
        subject = subject,
        sourceNotes = sourceNotes,
        language = language,
        difficulty = difficulty,
        summary = summary,
        simplifiedExplanation = simplifiedExplanation,
        missingInfoNote = missingInfoNote,
        keyConcepts = keyConcepts,
        flashcards = flashcards,
        quizQuestions = quizQuestions,
        isDemoContent = isDemoContent
    )

    class Factory(
        private val studyRepository: StudyRepository,
        private val userId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudyWorkspaceViewModel(studyRepository, userId) as T
        }
    }
}
