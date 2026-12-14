package com.example.database

import androidx.room.TypeConverter
import com.example.model.FlashcardItem
import com.example.model.KeyConcept
import com.example.model.QuizQuestion
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

class StudyTypeConverters {
    private val moshi: Moshi = Moshi.Builder().build()

    private val keyConceptListAdapter = moshi.adapter<List<KeyConcept>>(
        Types.newParameterizedType(List::class.java, KeyConcept::class.java)
    )
    private val flashcardListAdapter = moshi.adapter<List<FlashcardItem>>(
        Types.newParameterizedType(List::class.java, FlashcardItem::class.java)
    )
    private val quizQuestionListAdapter = moshi.adapter<List<QuizQuestion>>(
        Types.newParameterizedType(List::class.java, QuizQuestion::class.java)
    )

    @TypeConverter
    fun fromKeyConcepts(list: List<KeyConcept>): String =
        keyConceptListAdapter.toJson(list)

    @TypeConverter
    fun toKeyConcepts(json: String): List<KeyConcept> =
        runCatching { keyConceptListAdapter.fromJson(json) }.getOrNull().orEmpty()

    @TypeConverter
    fun fromFlashcards(list: List<FlashcardItem>): String =
        flashcardListAdapter.toJson(list)

    @TypeConverter
    fun toFlashcards(json: String): List<FlashcardItem> =
        runCatching { flashcardListAdapter.fromJson(json) }.getOrNull().orEmpty()

    @TypeConverter
    fun fromQuizQuestions(list: List<QuizQuestion>): String =
        quizQuestionListAdapter.toJson(list)

    @TypeConverter
    fun toQuizQuestions(json: String): List<QuizQuestion> =
        runCatching { quizQuestionListAdapter.fromJson(json) }.getOrNull().orEmpty()
}
