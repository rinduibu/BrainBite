package com.example.navigation

import android.net.Uri

object BrainBiteRoutes {
    const val ROUTE_ONBOARDING = "onboarding"
    const val ROUTE_HOME = "home"
    const val ROUTE_SAVED_REVIEWERS = "saved_reviewers"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_CREATE_REVIEWER = "create_reviewer"
    const val ROUTE_REVIEWER_RESULTS = "reviewer_results"
    const val ROUTE_FLASHCARDS = "flashcards"
    const val ROUTE_QUIZ = "quiz"
    const val DRAFT_REVIEWER_ID = "draft"

    fun reviewerResultsRoute(reviewerId: String = DRAFT_REVIEWER_ID): String =
        "$ROUTE_REVIEWER_RESULTS/${Uri.encode(reviewerId.ifBlank { DRAFT_REVIEWER_ID })}"

    fun flashcardsRoute(reviewerId: String = DRAFT_REVIEWER_ID): String =
        "$ROUTE_FLASHCARDS/${Uri.encode(reviewerId.ifBlank { DRAFT_REVIEWER_ID })}"

    fun quizRoute(reviewerId: String = DRAFT_REVIEWER_ID): String =
        "$ROUTE_QUIZ/${Uri.encode(reviewerId.ifBlank { DRAFT_REVIEWER_ID })}"
}
