package com.example.data

import android.content.Context
import com.example.R
import com.example.ai.GeminiStudyService
import com.example.repository.StudyRepository
import com.google.firebase.firestore.FirebaseFirestore

class BrainBiteContainer(context: Context) {
    private val appContext = context.applicationContext

    private val firestoreDb: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(
            appContext.getString(R.string.firestore_database_id)
        )
    }

    val userPreferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext)
    }

    val studyRepository: StudyRepository by lazy {
        StudyRepository(
            context = appContext,
            db = firestoreDb,
            geminiService = GeminiStudyService()
        )
    }
}
