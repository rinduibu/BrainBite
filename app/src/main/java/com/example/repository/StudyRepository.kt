package com.example.repository

import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.ai.GeminiStudyService
import com.example.ai.SampleStudyData
import com.example.database.QuizAttemptDao
import com.example.database.QuizAttemptEntity
import com.example.database.ReviewerDao
import com.example.database.ReviewerEntity
import com.example.model.FlashcardItem
import com.example.model.GeneratedReviewer
import com.example.model.PdfAttachment
import com.example.model.QuizAttemptRecord
import com.example.model.SavedReviewer
import com.example.model.StudyDifficulty
import com.example.model.StudyLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class StudyRepository(
    private val context: Context,
    private val reviewerDao: ReviewerDao,
    private val quizAttemptDao: QuizAttemptDao,
    private val geminiService: GeminiStudyService = GeminiStudyService()
) {

    fun observeAllReviewers(): Flow<List<SavedReviewer>> =
        reviewerDao.observeAllReviewers().map { entities ->
            entities.map { it.toDomain() }
        }

    fun observeAllQuizAttempts(): Flow<List<QuizAttemptRecord>> =
        quizAttemptDao.observeAllAttempts().map { entities ->
            entities.map { it.toDomain() }
        }

    suspend fun getReviewerById(id: String): Result<SavedReviewer?> {
        return try {
            val longId = id.toLongOrNull()
                ?: return Result.success(null)
            Result.success(reviewerDao.getReviewerById(longId)?.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun generateReviewerWithGemini(
        lessonTitle: String,
        subject: String,
        notes: String,
        attachedImages: List<Bitmap> = emptyList(),
        attachedPdfs: List<PdfAttachment> = emptyList(),
        language: StudyLanguage,
        difficulty: StudyDifficulty,
        onProgressChars: (Int) -> Unit = {}
    ): Result<GeneratedReviewer> {
        if (!isNetworkAvailable()) {
            return Result.failure(
                Exception("You appear to be offline. Connect to the internet to generate with Gemini AI, or open Demo Mode / saved reviewers offline.")
            )
        }
        return geminiService.generateReviewer(
            lessonTitle = lessonTitle,
            subject = subject,
            notes = notes,
            attachedImages = attachedImages,
            attachedPdfs = attachedPdfs,
            language = language,
            difficulty = difficulty,
            onProgressChars = onProgressChars
        )
    }

    fun createSampleDemoReviewer(
        language: StudyLanguage,
        difficulty: StudyDifficulty
    ): GeneratedReviewer = SampleStudyData.createSampleReviewer(language, difficulty)

    suspend fun generateMoreFlashcards(
        lessonTitle: String,
        notes: String,
        language: StudyLanguage,
        existingQuestions: List<String>
    ): Result<List<FlashcardItem>> {
        if (!isNetworkAvailable()) {
            return Result.failure(
                Exception("Internet connection required to generate additional flashcards with Gemini.")
            )
        }
        return geminiService.generateMoreFlashcards(
            lessonTitle = lessonTitle,
            notes = notes,
            language = language,
            existingQuestions = existingQuestions
        )
    }

    suspend fun saveGeneratedReviewer(generated: GeneratedReviewer): Result<String> {
        return try {
            val entity = ReviewerEntity(
                lessonTitle = generated.lessonTitle,
                subject = generated.subject,
                sourceNotes = generated.sourceNotes,
                languageCode = generated.language.code,
                difficultyCode = generated.difficulty.code,
                summary = generated.summary,
                simplifiedExplanation = generated.simplifiedExplanation,
                missingInfoNote = generated.missingInfoNote,
                keyConcepts = generated.keyConcepts,
                flashcards = generated.flashcards,
                quizQuestions = generated.quizQuestions,
                isDemoContent = generated.isDemoContent,
                createdAtMillis = System.currentTimeMillis()
            )
            val id = reviewerDao.insertReviewer(entity)
            Result.success(id.toString())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateFlashcards(
        reviewerId: String,
        flashcards: List<FlashcardItem>
    ): Result<Unit> {
        return try {
            val longId = reviewerId.toLongOrNull()
                ?: return Result.failure(IllegalArgumentException("Invalid reviewer ID."))
            reviewerDao.updateFlashcards(longId, flashcards)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordQuizAttempt(
        reviewer: SavedReviewer,
        score: Int,
        totalQuestions: Int
    ): Result<Unit> {
        return try {
            val longId = reviewer.id.toLongOrNull()
                ?: return Result.failure(IllegalArgumentException("Invalid reviewer ID."))
            val safeTotal = totalQuestions.coerceAtLeast(1)
            val safeScore = score.coerceIn(0, safeTotal)
            val percentage = ((safeScore * 100f) / safeTotal).toInt().coerceIn(0, 100)

            quizAttemptDao.insertAttempt(
                QuizAttemptEntity(
                    reviewerId = longId,
                    reviewerTitle = reviewer.lessonTitle,
                    subject = reviewer.subject,
                    score = safeScore,
                    totalQuestions = safeTotal,
                    percentage = percentage,
                    attemptedAtMillis = System.currentTimeMillis()
                )
            )
            reviewerDao.updateLatestQuizScore(longId, safeScore, safeTotal)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteReviewer(id: String): Result<Unit> {
        return try {
            val longId = id.toLongOrNull()
                ?: return Result.failure(IllegalArgumentException("Invalid reviewer ID."))
            reviewerDao.deleteReviewerById(longId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearAllStudyHistory(): Result<Unit> {
        return try {
            quizAttemptDao.deleteAllAttempts()
            reviewerDao.deleteAllReviewers()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
