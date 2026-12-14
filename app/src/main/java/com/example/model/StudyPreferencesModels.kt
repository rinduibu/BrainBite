package com.example.model

enum class StudyLanguage(
    val code: String,
    val displayName: String,
    val shortLabel: String,
    val promptInstruction: String
) {
    ENGLISH(
        code = "en",
        displayName = "English",
        shortLabel = "EN",
        promptInstruction = "Write all output in clear, natural, student-friendly academic English."
    ),
    FILIPINO(
        code = "fil",
        displayName = "Filipino (Tagalog)",
        shortLabel = "FIL",
        promptInstruction = "Write all output in natural, conversational-academic Filipino (Tagalog) that Filipino college and high school students easily understand. Keep key technical terms intact and explain them naturally in Filipino."
    ),
    BISAYA(
        code = "ceb",
        displayName = "Bisaya (Cebuano)",
        shortLabel = "BIS",
        promptInstruction = "Write all output in natural, authentic Bisaya (Cebuano) as spoken and understood by students in Visayas and Mindanao. Avoid stiff or awkward word-for-word machine translation. Keep important technical terms intact and explain them clearly in natural Cebuano."
    );

    companion object {
        fun fromCode(code: String?): StudyLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

enum class StudyDifficulty(
    val code: String,
    val displayName: String,
    val description: String
) {
    EASY(
        code = "easy",
        displayName = "Easy",
        description = "Simple vocabulary, foundational concepts, beginner-friendly questions"
    ),
    MEDIUM(
        code = "medium",
        displayName = "Medium",
        description = "Balanced depth, clear explanations, standard exam-style questions"
    ),
    HARD(
        code = "hard",
        displayName = "Hard",
        description = "Deeper analytical focus, application questions, nuanced distractors"
    );

    companion object {
        fun fromCode(code: String?): StudyDifficulty =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: MEDIUM
    }
}

enum class ThemePreference(val code: String, val displayName: String) {
    SYSTEM("system", "Follow System"),
    LIGHT("light", "Light Mode"),
    DARK("dark", "Dark Mode");

    companion object {
        fun fromCode(code: String?): ThemePreference =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: LIGHT
    }
}
