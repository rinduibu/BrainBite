package com.example

import com.example.ai.DocumentNoteUtils
import com.example.ai.SampleStudyData
import com.example.database.StudyTypeConverters
import com.example.model.FlashcardStatus
import com.example.model.StudyDifficulty
import com.example.model.StudyLanguage
import com.example.model.ThemePreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `sample demo reviewer generates valid multilingual content`() {
        StudyLanguage.entries.forEach { lang ->
            val reviewer = SampleStudyData.createSampleReviewer(lang, StudyDifficulty.MEDIUM)
            assertTrue(reviewer.isDemoContent)
            assertTrue(reviewer.summary.isNotBlank())
            assertTrue(reviewer.simplifiedExplanation.isNotBlank())
            assertTrue(reviewer.keyConcepts.isNotEmpty())
            assertTrue(reviewer.flashcards.isNotEmpty())
            assertTrue(reviewer.quizQuestions.isNotEmpty())
            reviewer.quizQuestions.forEach { q ->
                assertEquals(4, q.options.size)
                assertTrue(q.correctAnswerIndex in 0..3)
                assertTrue(q.explanation.isNotBlank())
            }
        }
    }

    @Test
    fun `study type converters round trip cleanly`() {
        val converters = StudyTypeConverters()
        val sample = SampleStudyData.createSampleReviewer(StudyLanguage.FILIPINO, StudyDifficulty.HARD)

        val conceptsJson = converters.fromKeyConcepts(sample.keyConcepts)
        val restoredConcepts = converters.toKeyConcepts(conceptsJson)
        assertEquals(sample.keyConcepts, restoredConcepts)

        val cardsWithStatus = sample.flashcards.mapIndexed { idx, item ->
            if (idx == 0) item.copy(status = FlashcardStatus.KNOW_IT) else item
        }
        val cardsJson = converters.fromFlashcards(cardsWithStatus)
        val restoredCards = converters.toFlashcards(cardsJson)
        assertEquals(cardsWithStatus, restoredCards)

        val quizJson = converters.fromQuizQuestions(sample.quizQuestions)
        val restoredQuiz = converters.toQuizQuestions(quizJson)
        assertEquals(sample.quizQuestions, restoredQuiz)
    }

    @Test
    fun `preference code mapping defaults safely`() {
        assertEquals(StudyLanguage.ENGLISH, StudyLanguage.fromCode(null))
        assertEquals(StudyLanguage.FILIPINO, StudyLanguage.fromCode("fil"))
        assertEquals(StudyLanguage.BISAYA, StudyLanguage.fromCode("ceb"))
        assertEquals(StudyDifficulty.EASY, StudyDifficulty.fromCode("easy"))
        assertEquals(StudyDifficulty.MEDIUM, StudyDifficulty.fromCode("unknown"))
        assertEquals(ThemePreference.DARK, ThemePreference.fromCode("dark"))
    }

    @Test
    fun `document import helper formats titles and detects supported types`() {
        assertEquals(
            "Week 3 Photosynthesis Notes",
            DocumentNoteUtils.suggestLessonTitle("Week_3-Photosynthesis_Notes.pdf")
        )
        assertTrue(DocumentNoteUtils.isPdfDocument("application/pdf", "handout.bin"))
        assertTrue(DocumentNoteUtils.isPdfDocument("", "Chapter_2.PDF"))
        assertFalse(DocumentNoteUtils.isPdfDocument("text/plain", "notes.txt"))

        assertTrue(DocumentNoteUtils.isTextDocument("text/plain", "notes.txt"))
        assertTrue(DocumentNoteUtils.isTextDocument("", "module1.md"))
        assertTrue(DocumentNoteUtils.isTextDocument("", "terms.csv"))
        assertFalse(DocumentNoteUtils.isTextDocument("image/png", "photo.png"))
    }
}
