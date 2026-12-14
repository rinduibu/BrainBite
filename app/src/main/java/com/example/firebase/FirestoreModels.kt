package com.example.firebase

import androidx.annotation.Keep
import com.example.model.FlashcardItem
import com.example.model.FlashcardStatus
import com.example.model.GeneratedReviewer
import com.example.model.KeyConcept
import com.example.model.QuizAttemptRecord
import com.example.model.QuizQuestion
import com.example.model.SavedReviewer
import com.example.model.StudyDifficulty
import com.example.model.StudyLanguage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreKeyConcept(
    val term: String = "",
    val definition: String = ""
) {
    fun toDomain(): KeyConcept = KeyConcept(term = term, definition = definition)

    fun toMap(): Map<String, Any> = mapOf(
        "term" to term,
        "definition" to definition
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreFlashcardItem(
    val cardId: Int = 0,
    val question: String = "",
    val answer: String = "",
    val status: String = FlashcardStatus.UNSEEN.name
) {
    fun toDomain(): FlashcardItem = FlashcardItem(
        id = cardId,
        question = question,
        answer = answer,
        status = FlashcardStatus.entries.firstOrNull { it.name == status } ?: FlashcardStatus.UNSEEN
    )

    fun toMap(): Map<String, Any> = mapOf(
        "cardId" to cardId,
        "question" to question,
        "answer" to answer,
        "status" to status
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreQuizQuestion(
    val question: String = "",
    val options: List<String> = emptyList(),
    val correctAnswerIndex: Int = 0,
    val explanation: String = ""
) {
    fun toDomain(): QuizQuestion = QuizQuestion(
        question = question,
        options = options,
        correctAnswerIndex = correctAnswerIndex,
        explanation = explanation
    )

    fun toMap(): Map<String, Any> = mapOf(
        "question" to question,
        "options" to options,
        "correctAnswerIndex" to correctAnswerIndex,
        "explanation" to explanation
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreReviewer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val lessonTitle: String = "",
    val subject: String = "",
    val sourceNotes: String = "",
    val languageCode: String = StudyLanguage.ENGLISH.code,
    val difficultyCode: String = StudyDifficulty.MEDIUM.code,
    val summary: String = "",
    val simplifiedExplanation: String = "",
    val missingInfoNote: String? = null,
    val keyConcepts: List<FirestoreKeyConcept> = emptyList(),
    val flashcards: List<FirestoreFlashcardItem> = emptyList(),
    val quizQuestions: List<FirestoreQuizQuestion> = emptyList(),
    val demoContent: Boolean = false,
    val latestQuizScore: Int? = null,
    val latestQuizTotal: Int? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): SavedReviewer = SavedReviewer(
        id = id,
        lessonTitle = lessonTitle,
        subject = subject,
        sourceNotes = sourceNotes,
        language = StudyLanguage.fromCode(languageCode),
        difficulty = StudyDifficulty.fromCode(difficultyCode),
        summary = summary,
        simplifiedExplanation = simplifiedExplanation,
        missingInfoNote = missingInfoNote,
        keyConcepts = keyConcepts.map { it.toDomain() },
        flashcards = flashcards.map { it.toDomain() },
        quizQuestions = quizQuestions.map { it.toDomain() },
        isDemoContent = demoContent,
        createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        latestQuizScore = latestQuizScore,
        latestQuizTotal = latestQuizTotal
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreQuizAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reviewerId: String = "",
    val reviewerTitle: String = "",
    val subject: String = "",
    val score: Int = 0,
    val totalQuestions: Int = 0,
    val percentage: Int = 0,
    @ServerTimestamp val attemptedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toDomain(): QuizAttemptRecord = QuizAttemptRecord(
        id = id,
        reviewerId = reviewerId,
        reviewerTitle = reviewerTitle,
        subject = subject,
        score = score,
        totalQuestions = totalQuestions,
        percentage = percentage,
        attemptedAtMillis = attemptedAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

object FirestoreStudyMapper {
    fun toReviewerCreatePayload(
        userId: String,
        generated: GeneratedReviewer
    ): Map<String, Any> {
        val safeTitle = generated.lessonTitle.trim().ifBlank { "Untitled Reviewer" }.take(200)
        val safeSubject = generated.subject.trim().ifBlank { "General Study" }.take(120)
        val safeNotes = generated.sourceNotes.take(50_000)
        val safeSummary = generated.summary.trim().ifBlank { "Study summary" }.take(10_000)
        val safeExplanation = generated.simplifiedExplanation.trim().ifBlank { safeSummary }.take(10_000)
        val safeMissingInfo = generated.missingInfoNote?.trim()?.takeIf { it.isNotEmpty() }?.take(2_000)

        val rawMap = mapOf<String, Any?>(
            "userId" to userId,
            "lessonTitle" to safeTitle,
            "subject" to safeSubject,
            "sourceNotes" to safeNotes,
            "languageCode" to generated.language.code,
            "difficultyCode" to generated.difficulty.code,
            "summary" to safeSummary,
            "simplifiedExplanation" to safeExplanation,
            "missingInfoNote" to safeMissingInfo,
            "keyConcepts" to generated.keyConcepts.take(30).map {
                FirestoreKeyConcept(term = it.term, definition = it.definition).toMap()
            },
            "flashcards" to toFlashcardMaps(generated.flashcards),
            "quizQuestions" to generated.quizQuestions.take(40).map {
                FirestoreQuizQuestion(
                    question = it.question,
                    options = it.options,
                    correctAnswerIndex = it.correctAnswerIndex,
                    explanation = it.explanation
                ).toMap()
            },
            "demoContent" to generated.isDemoContent,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return rawMap.filterValues { it != null }.mapValues { it.value!! }
    }

    fun toFlashcardMaps(flashcards: List<FlashcardItem>): List<Map<String, Any>> {
        return flashcards.take(60).map {
            FirestoreFlashcardItem(
                cardId = it.id,
                question = it.question,
                answer = it.answer,
                status = it.status.name
            ).toMap()
        }
    }

    fun toQuizAttemptCreatePayload(
        userId: String,
        reviewerId: String,
        reviewerTitle: String,
        subject: String,
        score: Int,
        totalQuestions: Int,
        percentage: Int
    ): Map<String, Any> {
        val safeTotal = totalQuestions.coerceIn(1, 1000)
        val safeScore = score.coerceIn(0, safeTotal)
        val safePercentage = percentage.coerceIn(0, 100)
        return mapOf(
            "userId" to userId,
            "reviewerId" to reviewerId.take(128),
            "reviewerTitle" to reviewerTitle.trim().ifBlank { "Untitled Reviewer" }.take(200),
            "subject" to subject.trim().ifBlank { "General Study" }.take(120),
            "score" to safeScore,
            "totalQuestions" to safeTotal,
            "percentage" to safePercentage,
            "attemptedAt" to FieldValue.serverTimestamp(),
            "createdAt" to FieldValue.serverTimestamp()
        )
    }
}
