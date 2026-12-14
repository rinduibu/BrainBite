package com.example.navigation

object BrainBiteRoutes {
    const val ROUTE_ONBOARDING = "onboarding"
    const val ROUTE_HOME = "home"
    const val ROUTE_SAVED_REVIEWERS = "saved_reviewers"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_CREATE_REVIEWER = "create_reviewer"
    const val ROUTE_REVIEWER_RESULTS = "reviewer_results"
    const val ROUTE_FLASHCARDS = "flashcards"
    const val ROUTE_QUIZ = "quiz"

    fun reviewerResultsRoute(reviewerId: Long = -1L): String =
        "$ROUTE_REVIEWER_RESULTS/$reviewerId"

    fun flashcardsRoute(reviewerId: Long = -1L): String =
        "$ROUTE_FLASHCARDS/$reviewerId"

    fun quizRoute(reviewerId: Long = -1L): String =
        "$ROUTE_QUIZ/$reviewerId"
}
