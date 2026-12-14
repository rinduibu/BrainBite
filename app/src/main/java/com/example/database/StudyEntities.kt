package com.example.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.FlashcardItem
import com.example.model.KeyConcept
import com.example.model.QuizAttemptRecord
import com.example.model.QuizQuestion
import com.example.model.SavedReviewer
import com.example.model.StudyDifficulty
import com.example.model.StudyLanguage

@Entity(tableName = "reviewers")
data class ReviewerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val lessonTitle: String,
    val subject: String,
    val sourceNotes: String,
    val languageCode: String,
    val difficultyCode: String,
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
) {
    fun toDomain(): SavedReviewer = SavedReviewer(
        id = id.toString(),
        lessonTitle = lessonTitle,
        subject = subject,
        sourceNotes = sourceNotes,
        language = StudyLanguage.fromCode(languageCode),
        difficulty = StudyDifficulty.fromCode(difficultyCode),
        summary = summary,
        simplifiedExplanation = simplifiedExplanation,
        missingInfoNote = missingInfoNote,
        keyConcepts = keyConcepts,
        flashcards = flashcards,
        quizQuestions = quizQuestions,
        isDemoContent = isDemoContent,
        createdAtMillis = createdAtMillis,
        latestQuizScore = latestQuizScore,
        latestQuizTotal = latestQuizTotal
    )

    companion object {
        fun fromDomain(reviewer: SavedReviewer): ReviewerEntity = ReviewerEntity(
            id = reviewer.id.toLongOrNull() ?: 0L,
            lessonTitle = reviewer.lessonTitle,
            subject = reviewer.subject,
            sourceNotes = reviewer.sourceNotes,
            languageCode = reviewer.language.code,
            difficultyCode = reviewer.difficulty.code,
            summary = reviewer.summary,
            simplifiedExplanation = reviewer.simplifiedExplanation,
            missingInfoNote = reviewer.missingInfoNote,
            keyConcepts = reviewer.keyConcepts,
            flashcards = reviewer.flashcards,
            quizQuestions = reviewer.quizQuestions,
            isDemoContent = reviewer.isDemoContent,
            createdAtMillis = reviewer.createdAtMillis,
            latestQuizScore = reviewer.latestQuizScore,
            latestQuizTotal = reviewer.latestQuizTotal
        )
    }
}

@Entity(
    tableName = "quiz_attempts",
    foreignKeys = [
        ForeignKey(
            entity = ReviewerEntity::class,
            parentColumns = ["id"],
            childColumns = ["reviewerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("reviewerId")]
)
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val reviewerId: Long,
    val reviewerTitle: String,
    val subject: String,
    val score: Int,
    val totalQuestions: Int,
    val percentage: Int,
    val attemptedAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): QuizAttemptRecord = QuizAttemptRecord(
        id = id.toString(),
        reviewerId = reviewerId.toString(),
        reviewerTitle = reviewerTitle,
        subject = subject,
        score = score,
        totalQuestions = totalQuestions,
        percentage = percentage,
        attemptedAtMillis = attemptedAtMillis
    )
}
