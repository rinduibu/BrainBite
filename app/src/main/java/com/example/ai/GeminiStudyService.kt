package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.FlashcardItem
import com.example.model.GeneratedReviewer
import com.example.model.KeyConcept
import com.example.model.PdfAttachment
import com.example.model.QuizQuestion
import com.example.model.StudyDifficulty
import com.example.model.StudyLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.SerializationException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException

private const val TAG = "GeminiStudyService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val TERTIARY_MODEL = "gemini-3.8-flash"
private const val PRIMARY_TIMEOUT_MS = 19_000L
private const val FALLBACK_TIMEOUT_MS = 20_000L
private const val TERTIARY_TIMEOUT_MS = 18_000L
private const val RETRY_BACKOFF_PRIMARY_MS = 1_000L
private const val RETRY_BACKOFF_SECONDARY_MS = 1_200L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

internal class IncompleteReviewerException(message: String) : IllegalStateException(message)

class GeminiStudyService {

    private val reviewerSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "lessonTitle" to Schema.string(description = "Clear lesson title"),
                "summary" to Schema.string(description = "Concise 3-5 sentence summary of the lesson"),
                "simplifiedExplanation" to Schema.string(description = "Easy-to-understand explanation of difficult concepts using simple analogies or everyday terms"),
                "missingInfoNote" to Schema.string(
                    description = "Note identifying any incomplete parts or missing context in the supplied notes, or empty string if notes are complete",
                    nullable = true
                ),
                "keyConcepts" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "term" to Schema.string(description = "Key concept or technical term"),
                            "definition" to Schema.string(description = "Student-friendly definition grounded in the notes")
                        )
                    ),
                    description = "4 to 6 important key concepts and vocabulary terms"
                ),
                "flashcards" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string(description = "Front of card: question or term"),
                            "answer" to Schema.string(description = "Back of card: concise answer or explanation")
                        )
                    ),
                    description = "5 to 6 study flashcards"
                ),
                "quizQuestions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string(description = "Multiple choice question answerable from the notes without revealing the answer"),
                            "options" to Schema.array(
                                items = Schema.string(),
                                description = "Exactly 4 answer choices"
                            ),
                            "correctAnswerIndex" to Schema.integer(description = "Zero-based index (0 to 3) of the single correct option"),
                            "explanation" to Schema.string(description = "Clear student-friendly explanation for why the correct answer is right")
                        )
                    ),
                    description = "4 to 5 multiple-choice quiz questions with exactly 4 options each"
                )
            ),
            optionalProperties = listOf("missingInfoNote")
        )
    }

    private val flashcardsOnlySchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "flashcards" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string(description = "Front of card: question or term"),
                            "answer" to Schema.string(description = "Back of card: concise answer or explanation")
                        )
                    ),
                    description = "5 additional study flashcards grounded in the notes"
                )
            )
        )
    }

    private val systemPromptText = """
        You are BrainBite, an academic study reviewer assistant for students.
        Follow these grounding and quality rules strictly:
        1. Use the student's supplied lesson notes as the primary and authoritative source.
        2. Do NOT invent facts, dates, formulas, or claims that are not supported by the supplied notes.
        3. If the notes appear incomplete or cut off, note what information is missing in missingInfoNote. Otherwise leave missingInfoNote empty.
        4. Preserve important technical terms from the lesson, and explain difficult concepts in simpler, student-friendly language.
        5. Never distort or change the original meaning of the lesson.
        6. Every quiz question must be answerable directly from the supplied notes and must NOT contain the correct answer inside the question text.
        7. Every quiz question must have EXACTLY 4 distinct options, with ONLY ONE correct option and valid correctAnswerIndex (0, 1, 2, or 3).
        8. Make explanations educational and easy for students to understand.
        9. Follow the requested output language consistently across all fields.
    """.trimIndent()

    private fun createReviewerConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = reviewerSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun createFlashcardsConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = flashcardsOnlySchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryReviewerModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = createReviewerConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(systemPromptText) }
        )
    }

    private val fallbackReviewerModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = createReviewerConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(systemPromptText) }
        )
    }

    private val tertiaryReviewerModel: GenerativeModel by lazy {
        // gemini-3.8-flash rejects ThinkingLevel.MINIMAL with HTTP 400; use LOW safely.
        Firebase.ai.generativeModel(
            modelName = TERTIARY_MODEL,
            generationConfig = createReviewerConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(systemPromptText) }
        )
    }

    private val primaryFlashcardsModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = createFlashcardsConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(systemPromptText) }
        )
    }

    private val fallbackFlashcardsModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = createFlashcardsConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(systemPromptText) }
        )
    }

    private val tertiaryFlashcardsModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = TERTIARY_MODEL,
            generationConfig = createFlashcardsConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(systemPromptText) }
        )
    }

    suspend fun generateReviewer(
        lessonTitle: String,
        subject: String,
        notes: String,
        attachedImages: List<Bitmap> = emptyList(),
        attachedPdfs: List<PdfAttachment> = emptyList(),
        language: StudyLanguage,
        difficulty: StudyDifficulty,
        onProgressChars: (Int) -> Unit = {}
    ): Result<GeneratedReviewer> {
        val cleanTitle = lessonTitle.trim().ifBlank { "Study Lesson" }
        val cleanSubject = subject.trim().ifBlank { "General Studies" }
        val trimmedNotes = notes.trim()
        val promptText = buildReviewerPrompt(
            title = cleanTitle,
            subject = cleanSubject,
            notes = trimmedNotes,
            hasImages = attachedImages.isNotEmpty(),
            pdfNames = attachedPdfs.map { it.fileName },
            language = language,
            difficulty = difficulty
        )
        val multimodalInput = content {
            attachedPdfs.forEach { pdf -> inlineData(pdf.bytes, "application/pdf") }
            attachedImages.forEach { bitmap -> image(bitmap) }
            text(promptText)
        }

        val attachmentLabels = buildList {
            if (attachedPdfs.isNotEmpty()) {
                add("${attachedPdfs.size} PDF handout(s): ${attachedPdfs.joinToString { it.fileName }}")
            }
            if (attachedImages.isNotEmpty()) {
                add("${attachedImages.size} attached photo note(s)")
            }
        }
        val savedNotesSummary = when {
            trimmedNotes.isNotBlank() && attachmentLabels.isNotEmpty() ->
                "$trimmedNotes\n\n[+ ${attachmentLabels.joinToString(" and ")}]"
            trimmedNotes.isNotBlank() -> trimmedNotes
            attachmentLabels.isNotEmpty() ->
                "[Generated from ${attachmentLabels.joinToString(" and ")}]"
            else -> ""
        }

        return try {
            val parsed = runWithFallback(
                models = listOf(
                    Triple(PRIMARY_MODEL, primaryReviewerModel, PRIMARY_TIMEOUT_MS),
                    Triple(FALLBACK_MODEL, fallbackReviewerModel, FALLBACK_TIMEOUT_MS),
                    Triple(TERTIARY_MODEL, tertiaryReviewerModel, TERTIARY_TIMEOUT_MS)
                ),
                onAttemptStart = { onProgressChars(0) }
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(multimodalInput).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onProgressChars(buffer.length)
                    }
                }
                val jsonString = buffer.toString().trim()
                if (jsonString.isBlank()) {
                    throw IncompleteReviewerException("Gemini returned an empty response.")
                }
                parseReviewerJson(
                    jsonString = jsonString,
                    fallbackTitle = cleanTitle,
                    subject = cleanSubject,
                    sourceNotes = savedNotesSummary,
                    language = language,
                    difficulty = difficulty
                )
            }
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Reviewer generation timed out", e)
            Result.failure(Exception("Request timed out while generating your reviewer. Please check your connection and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Reviewer generation failed: ${e::class.simpleName}: ${e.message}", e)
            Result.failure(Exception(mapFriendlyErrorMessage(e)))
        }
    }

    suspend fun generateMoreFlashcards(
        lessonTitle: String,
        notes: String,
        language: StudyLanguage,
        existingQuestions: List<String>
    ): Result<List<FlashcardItem>> {
        val prompt = """
            Generate 5 NEW study flashcards based strictly on the lesson notes below.
            Language requirement: ${language.promptInstruction}
            Lesson Title: $lessonTitle
            Avoid repeating these existing flashcard questions:
            ${existingQuestions.joinToString("\n") { "- $it" }}

            Lesson Notes:
            $notes
        """.trimIndent()

        return try {
            val parsedCards = runWithFallback(
                models = listOf(
                    Triple(PRIMARY_MODEL, primaryFlashcardsModel, PRIMARY_TIMEOUT_MS),
                    Triple(FALLBACK_MODEL, fallbackFlashcardsModel, FALLBACK_TIMEOUT_MS),
                    Triple(TERTIARY_MODEL, tertiaryFlashcardsModel, TERTIARY_TIMEOUT_MS)
                )
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                val jsonString = buffer.toString().trim()
                if (jsonString.isBlank()) {
                    throw IncompleteReviewerException("Gemini returned empty flashcards JSON.")
                }
                parseFlashcardsJson(jsonString, startId = existingQuestions.size + 1)
            }
            if (parsedCards.isEmpty()) {
                Result.failure(IllegalStateException("No flashcards could be generated from these notes."))
            } else {
                Result.success(parsedCards)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Flashcard generation timed out", e)
            Result.failure(Exception("Flashcard generation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Flashcard generation failed: ${e::class.simpleName}: ${e.message}", e)
            Result.failure(Exception(mapFriendlyErrorMessage(e)))
        }
    }

    private fun buildReviewerPrompt(
        title: String,
        subject: String,
        notes: String,
        hasImages: Boolean,
        pdfNames: List<String>,
        language: StudyLanguage,
        difficulty: StudyDifficulty
    ): String {
        val hasPdfs = pdfNames.isNotEmpty()
        val hasTypedNotes = notes.isNotBlank()
        val sourceInstructions = buildList {
            if (hasPdfs) {
                add("Read and extract the key concepts, definitions, and details from the attached PDF handout(s): ${pdfNames.joinToString()}.")
            }
            if (hasImages) {
                add("Read all readable text, headings, formulas, and labeled diagrams in the attached lesson photo(s) carefully. If any section is blurry or cut off, mention that in missingInfoNote.")
            }
            if (hasTypedNotes) {
                add("Incorporate the student's typed lesson notes below.")
            }
        }.joinToString(" ")

        val notesBlock = if (hasTypedNotes) {
            """
            <lesson_notes>
            $notes
            </lesson_notes>
            """.trimIndent()
        } else {
            "No typed notes were provided; rely strictly on the attached study file(s) and/or photo(s)."
        }

        return """
            Create a structured study reviewer from the student's lesson materials.
            $sourceInstructions

            Lesson Title: $title
            Subject: $subject
            Output Language: ${language.displayName} — ${language.promptInstruction}
            Difficulty Level: ${difficulty.displayName} (${difficulty.description})

            Requirements:
            - summary: 3 to 5 concise sentences summarizing the core ideas from the notes/photos.
            - simplifiedExplanation: A clear, warm, easy-to-follow explanation of difficult ideas from the notes/photos.
            - missingInfoNote: Mention any gaps or illegible/cut-off photo areas if incomplete; otherwise return "".
            - keyConcepts: 4 to 6 key terms/concepts with concise definitions grounded in the materials.
            - flashcards: 5 to 6 active-recall flashcards (question/term on front, concise answer on back).
            - quizQuestions: 4 to 5 multiple-choice questions, each with EXACTLY 4 options, 1 correctAnswerIndex (0..3), and a clear explanation.

            $notesBlock
        """.trimIndent()
    }

    private suspend fun <T> runWithFallback(
        models: List<Triple<String, GenerativeModel, Long>>,
        onAttemptStart: () -> Unit = {},
        block: suspend (GenerativeModel) -> T
    ): T {
        val backoffDelaysMs = listOf(RETRY_BACKOFF_PRIMARY_MS, RETRY_BACKOFF_SECONDARY_MS)
        var lastError: Exception? = null

        for ((index, entry) in models.withIndex()) {
            val (modelName, model, timeoutMs) = entry
            val hasNext = index < models.lastIndex
            onAttemptStart()
            try {
                return withTimeout(timeoutMs) { block(model) }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
                Log.w(TAG, "Model $modelName timed out after ${timeoutMs}ms${if (hasNext) "; falling back" else ""}", e)
                if (!hasNext) throw e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!hasNext || !isRecoverableAttemptFailure(e)) {
                    throw e
                }
                lastError = e
                Log.w(TAG, "Model $modelName failed (${e::class.simpleName}: ${e.message}); falling back", e)
            }

            if (hasNext) {
                val delayMs = backoffDelaysMs.getOrElse(index) { RETRY_BACKOFF_SECONDARY_MS }
                delay(delayMs)
                currentCoroutineContext().ensureActive()
            }
        }

        throw lastError ?: IllegalStateException("All Gemini models failed to respond.")
    }

    private fun isRecoverableAttemptFailure(e: Exception): Boolean {
        val chain = generateSequence<Throwable>(e) { it.cause }.toList()
        val combinedMessage = chain.mapNotNull { it.message }.joinToString(" ").lowercase()

        if ("app check" in combinedMessage || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combinedMessage)) {
            return false
        }

        val hasRecoverableType = chain.any { cause ->
            cause is RequestTimeoutException ||
                cause is QuotaExceededException ||
                cause is SocketTimeoutException ||
                cause is ResponseStoppedException ||
                cause is SerializationException ||
                cause is JSONException ||
                cause is IncompleteReviewerException
        }
        if (hasRecoverableType) {
            return true
        }

        val hasServerException = chain.any { it is ServerException }
        if (hasServerException) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combinedMessage) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in combinedMessage }
        }

        return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combinedMessage) ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in combinedMessage }
    }

    private fun mapFriendlyErrorMessage(e: Exception): String {
        val chain = generateSequence<Throwable>(e) { it.cause }.toList()
        val lower = chain.mapNotNull { it.message }.joinToString(" ").lowercase()
        val hasQuota = chain.any { it is QuotaExceededException }
        val hasNetworkIo = chain.any { it is IOException }
        val hasResponseStopped = chain.any { it is ResponseStoppedException }
        val hasParseFailure = chain.any {
            it is JSONException || it is SerializationException || it is IncompleteReviewerException
        }
        return when {
            hasQuota || "429" in lower || "quota" in lower || "rate limit" in lower || "too many requests" in lower ->
                "Gemini AI usage limit reached right now. Please wait a moment and tap Retry, or explore Demo Mode offline."
            "overloaded" in lower || "503" in lower || "504" in lower || "high demand" in lower || "unavailable" in lower ->
                "Gemini AI servers are temporarily busy right now. Please wait a few seconds and tap Retry, or explore Demo Mode offline."
            "app check" in lower || "403" in lower ->
                "App verification error (App Check). Please reopen the app or check Firebase configuration."
            hasNetworkIo || "unable to resolve host" in lower || "network" in lower || "connect" in lower ->
                "No internet connection detected. Connect to Wi-Fi or mobile data to generate with Gemini, or open Demo Mode / saved reviewers offline."
            hasResponseStopped ->
                "The AI response reached its length limit before finishing. Please tap Retry or try shorter notes."
            hasParseFailure || "json" in lower || "incomplete" in lower ->
                "BrainBite received an incomplete AI response. Please tap Retry."
            else ->
                e.localizedMessage ?: "Something went wrong while generating your reviewer. Please try again."
        }
    }

    companion object {
        internal fun parseFlashcardsJson(jsonString: String, startId: Int): List<FlashcardItem> {
            val root = JSONObject(jsonString.trim())
            val cardsArray = root.optJSONArray("flashcards") ?: JSONArray()
            return (0 until cardsArray.length()).mapNotNull { idx ->
                val item = cardsArray.optJSONObject(idx) ?: return@mapNotNull null
                val q = item.optString("question").trim()
                val a = item.optString("answer").trim()
                if (q.isEmpty() || a.isEmpty()) null
                else FlashcardItem(id = startId + idx, question = q, answer = a)
            }
        }

        internal fun parseReviewerJson(
            jsonString: String,
            fallbackTitle: String,
            subject: String,
            sourceNotes: String,
            language: StudyLanguage,
            difficulty: StudyDifficulty
        ): GeneratedReviewer {
            val root = JSONObject(jsonString.trim())

            val title = root.optString("lessonTitle").trim().ifBlank { fallbackTitle }
            val summaryRaw = root.optString("summary").trim()
            val simplifiedRaw = root.optString("simplifiedExplanation").trim()
            val missingNoteRaw = root.optString("missingInfoNote").trim()
            val missingNote = missingNoteRaw.takeIf {
                it.isNotBlank() && !it.equals("null", ignoreCase = true)
            }

            val conceptsArray = root.optJSONArray("keyConcepts") ?: JSONArray()
            val keyConcepts = (0 until conceptsArray.length()).mapNotNull { i ->
                val obj = conceptsArray.optJSONObject(i) ?: return@mapNotNull null
                val term = obj.optString("term").trim()
                val def = obj.optString("definition").trim()
                if (term.isNotEmpty() && def.isNotEmpty()) KeyConcept(term, def) else null
            }

            val flashcardsArray = root.optJSONArray("flashcards") ?: JSONArray()
            val flashcards = (0 until flashcardsArray.length()).mapNotNull { i ->
                val obj = flashcardsArray.optJSONObject(i) ?: return@mapNotNull null
                val q = obj.optString("question").trim()
                val a = obj.optString("answer").trim()
                if (q.isNotEmpty() && a.isNotEmpty()) FlashcardItem(id = i + 1, question = q, answer = a) else null
            }

            val quizArray = root.optJSONArray("quizQuestions") ?: JSONArray()
            val quizQuestions = (0 until quizArray.length()).mapNotNull { i ->
                val obj = quizArray.optJSONObject(i) ?: return@mapNotNull null
                val q = obj.optString("question").trim()
                val optsArray = obj.optJSONArray("options") ?: return@mapNotNull null
                val options = (0 until optsArray.length()).map { idx ->
                    optsArray.optString(idx).trim()
                }.filter { it.isNotEmpty() }

                if (q.isEmpty() || options.size != 4) return@mapNotNull null
                val rawIndex = obj.optInt("correctAnswerIndex", 0)
                val safeIndex = rawIndex.coerceIn(0, 3)
                val explanation = obj.optString("explanation").trim()
                    .ifBlank { "The correct answer is \"${options[safeIndex]}\"." }

                QuizQuestion(
                    question = q,
                    options = options,
                    correctAnswerIndex = safeIndex,
                    explanation = explanation
                )
            }

            val summary = summaryRaw.ifBlank { simplifiedRaw }
            val simplified = simplifiedRaw.ifBlank { summaryRaw }

            if (summary.isBlank() || (keyConcepts.isEmpty() && flashcards.isEmpty() && quizQuestions.isEmpty())) {
                throw IncompleteReviewerException("Gemini returned an incomplete study reviewer. Please tap Retry.")
            }

            return GeneratedReviewer(
                lessonTitle = title,
                subject = subject,
                sourceNotes = sourceNotes,
                language = language,
                difficulty = difficulty,
                summary = summary,
                simplifiedExplanation = simplified,
                missingInfoNote = missingNote,
                keyConcepts = keyConcepts,
                flashcards = flashcards,
                quizQuestions = quizQuestions,
                isDemoContent = false
            )
        }
    }
}
