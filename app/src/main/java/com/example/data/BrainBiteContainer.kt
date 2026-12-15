package com.example.data

import android.content.Context
import com.example.ai.GeminiStudyService
import com.example.database.BrainBiteDatabase
import com.example.repository.StudyRepository

class BrainBiteContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: BrainBiteDatabase by lazy {
        BrainBiteDatabase.getInstance(appContext)
    }

    val userPreferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext)
    }

    val studyRepository: StudyRepository by lazy {
        StudyRepository(
            context = appContext,
            reviewerDao = database.reviewerDao(),
            quizAttemptDao = database.quizAttemptDao(),
            geminiService = GeminiStudyService()
        )
    }
}
