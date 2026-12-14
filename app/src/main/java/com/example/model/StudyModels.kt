package com.example.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class KeyConcept(
    val term: String,
    val definition: String
)

@JsonClass(generateAdapter = true)
data class FlashcardItem(
    val id: Int = 0,
    val question: String,
    val answer: String,
    val status: FlashcardStatus = FlashcardStatus.UNSEEN
)

enum class FlashcardStatus {
    UNSEEN,
    KNOW_IT,
    NEED_REVIEW
}

@JsonClass(generateAdapter = true)
data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctAnswerIndex: Int,
    val explanation: String
)

data class GeneratedReviewer(
    val lessonTitle: String,
    val subject: String,
    val sourceNotes: String,
    val language: StudyLanguage,
    val difficulty: StudyDifficulty,
    val summary: String,
    val simplifiedExplanation: String,
    val missingInfoNote: String?,
    val keyConcepts: List<KeyConcept>,
    val flashcards: List<FlashcardItem>,
    val quizQuestions: List<QuizQuestion>,
    val isDemoContent: Boolean = false
)

data class SavedReviewer(
    val id: String = "",
    val lessonTitle: String,
    val subject: String,
    val sourceNotes: String,
    val language: StudyLanguage,
    val difficulty: StudyDifficulty,
    val summary: String,
    val simplifiedExplanation: String,
    val missingInfoNote: String?,
    val keyConcepts: List<KeyConcept>,
    val flashcards: List<FlashcardItem>,
    val quizQuestions: List<QuizQuestion>,
    val isDemoContent: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val latestQuizScore: Int? = null,
    val latestQuizTotal: Int? = null
)

data class QuizAttemptRecord(
    val id: String = "",
    val reviewerId: String,
    val reviewerTitle: String,
    val subject: String,
    val score: Int,
    val totalQuestions: Int,
    val percentage: Int,
    val attemptedAtMillis: Long = System.currentTimeMillis()
)

data class PdfAttachment(
    val fileName: String,
    val bytes: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PdfAttachment) return false
        return fileName == other.fileName && bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int = 31 * fileName.hashCode() + bytes.contentHashCode()
}

