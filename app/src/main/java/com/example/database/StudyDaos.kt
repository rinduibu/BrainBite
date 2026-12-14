package com.example.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.model.FlashcardItem
import kotlinx.coroutines.flow.Flow

@Dao
interface ReviewerDao {
    @Query("SELECT * FROM reviewers ORDER BY createdAtMillis DESC")
    fun observeAllReviewers(): Flow<List<ReviewerEntity>>

    @Query("SELECT * FROM reviewers WHERE id = :id")
    fun observeReviewerById(id: Long): Flow<ReviewerEntity?>

    @Query("SELECT * FROM reviewers WHERE id = :id")
    suspend fun getReviewerById(id: Long): ReviewerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviewer(reviewer: ReviewerEntity): Long

    @Update
    suspend fun updateReviewer(reviewer: ReviewerEntity)

    @Query("UPDATE reviewers SET flashcards = :flashcards WHERE id = :reviewerId")
    suspend fun updateFlashcards(reviewerId: Long, flashcards: List<FlashcardItem>)

    @Query("UPDATE reviewers SET latestQuizScore = :score, latestQuizTotal = :total WHERE id = :reviewerId")
    suspend fun updateLatestQuizScore(reviewerId: Long, score: Int, total: Int)

    @Query("DELETE FROM reviewers WHERE id = :id")
    suspend fun deleteReviewerById(id: Long)

    @Query("DELETE FROM reviewers")
    suspend fun deleteAllReviewers()
}

@Dao
interface QuizAttemptDao {
    @Query("SELECT * FROM quiz_attempts ORDER BY attemptedAtMillis DESC")
    fun observeAllAttempts(): Flow<List<QuizAttemptEntity>>

    @Query("SELECT * FROM quiz_attempts WHERE reviewerId = :reviewerId ORDER BY attemptedAtMillis DESC")
    fun observeAttemptsForReviewer(reviewerId: Long): Flow<List<QuizAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: QuizAttemptEntity): Long

    @Query("DELETE FROM quiz_attempts")
    suspend fun deleteAllAttempts()
}
