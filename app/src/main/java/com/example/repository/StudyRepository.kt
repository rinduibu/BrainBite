package com.example.repository

import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.R
import com.example.ai.GeminiStudyService
import com.example.ai.SampleStudyData
import com.example.firebase.FirestoreQuizAttempt
import com.example.firebase.FirestoreReviewer
import com.example.firebase.FirestoreStudyMapper
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.FlashcardItem
import com.example.model.GeneratedReviewer
import com.example.model.PdfAttachment
import com.example.model.QuizAttemptRecord
import com.example.model.SavedReviewer
import com.example.model.StudyDifficulty
import com.example.model.StudyLanguage
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudyRepository(
    private val context: Context,
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    ),
    private val geminiService: GeminiStudyService = GeminiStudyService()
) {
    private val auth = Firebase.auth

    private fun requireUserId(expectedUserId: String? = null): String {
        val currentUid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null && currentUid != expectedUserId) {
            throw IllegalStateException("Authenticated user changed during Firestore operation.")
        }
        return currentUid
    }

    private fun reviewersCollection(uid: String) =
        db.collection("users").document(uid).collection("reviewers")

    private fun quizAttemptsCollection(uid: String) =
        db.collection("users").document(uid).collection("quizAttempts")

    fun observeAllReviewers(userId: String): Flow<List<SavedReviewer>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/reviewers"
        emitAll(
            reviewersCollection(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            FirestoreReviewer::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.toDomain()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllQuizAttempts(userId: String): Flow<List<QuizAttemptRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/quizAttempts"
        emitAll(
            quizAttemptsCollection(uid)
                .orderBy("attemptedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            FirestoreQuizAttempt::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.toDomain()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun getReviewerById(userId: String, id: String): Result<SavedReviewer?> {
        var docPath = "users/$userId/reviewers/$id"
        return try {
            val uid = requireUserId(userId)
            require(id.isNotBlank()) { "Reviewer ID must not be blank." }
            val docRef = reviewersCollection(uid).document(id)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            val reviewer = snapshot.toObject(
                FirestoreReviewer::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )?.toDomain()
            Result.success(reviewer)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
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

    suspend fun saveGeneratedReviewer(
        userId: String,
        generated: GeneratedReviewer
    ): Result<String> {
        var docPath = "users/$userId/reviewers"
        return try {
            val uid = requireUserId(userId)
            val docRef = reviewersCollection(uid).document()
            docPath = docRef.path
            val payload = FirestoreStudyMapper.toReviewerCreatePayload(uid, generated)
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateFlashcards(
        userId: String,
        reviewerId: String,
        flashcards: List<FlashcardItem>
    ): Result<Unit> {
        var docPath = "users/$userId/reviewers/$reviewerId"
        return try {
            val uid = requireUserId(userId)
            require(reviewerId.isNotBlank()) { "Reviewer ID must not be blank for update." }
            val docRef = reviewersCollection(uid).document(reviewerId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "flashcards" to FirestoreStudyMapper.toFlashcardMaps(flashcards),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordQuizAttempt(
        userId: String,
        reviewer: SavedReviewer,
        score: Int,
        totalQuestions: Int
    ): Result<Unit> {
        var opPath = "users/$userId/quizAttempts"
        return try {
            val uid = requireUserId(userId)
            require(reviewer.id.isNotBlank()) { "Reviewer ID must not be blank." }
            val safeTotal = totalQuestions.coerceAtLeast(1)
            val safeScore = score.coerceIn(0, safeTotal)
            val percentage = ((safeScore * 100f) / safeTotal).toInt().coerceIn(0, 100)

            val attemptRef = quizAttemptsCollection(uid).document()
            val reviewerRef = reviewersCollection(uid).document(reviewer.id)
            opPath = attemptRef.path

            val attemptPayload = FirestoreStudyMapper.toQuizAttemptCreatePayload(
                userId = uid,
                reviewerId = reviewer.id,
                reviewerTitle = reviewer.lessonTitle,
                subject = reviewer.subject,
                score = safeScore,
                totalQuestions = safeTotal,
                percentage = percentage
            )

            val batch = db.batch()
            batch.set(attemptRef, attemptPayload)
            batch.update(
                reviewerRef,
                mapOf(
                    "latestQuizScore" to safeScore,
                    "latestQuizTotal" to safeTotal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, opPath)
            Result.failure(e)
        }
    }

    suspend fun deleteReviewer(userId: String, id: String): Result<Unit> {
        var docPath = "users/$userId/reviewers/$id"
        return try {
            val uid = requireUserId(userId)
            require(id.isNotBlank()) { "Reviewer ID must not be blank for deletion." }
            val reviewerRef = reviewersCollection(uid).document(id)
            docPath = reviewerRef.path

            val attemptSnapshots = quizAttemptsCollection(uid)
                .whereEqualTo("reviewerId", id)
                .get()
                .await()

            val refsToDelete = attemptSnapshots.documents.map { it.reference } + reviewerRef
            deleteInBatches(refsToDelete)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearAllStudyHistory(userId: String): Result<Unit> {
        val path = "users/$userId/reviewers"
        return try {
            val uid = requireUserId(userId)
            val attempts = quizAttemptsCollection(uid).get().await()
            val reviewers = reviewersCollection(uid).get().await()
            val allRefs = attempts.documents.map { it.reference } + reviewers.documents.map { it.reference }
            deleteInBatches(allRefs)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteInBatches(refs: List<DocumentReference>) {
        if (refs.isEmpty()) return
        refs.chunked(450).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { ref -> batch.delete(ref) }
            batch.commit().await()
        }
    }
}
