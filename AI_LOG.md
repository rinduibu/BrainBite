# BrainBite — AI Prompt & Verification Log

**Student Name:** `Gian Carl S. Verano`  
**Course:** ITMSD 1 (AY 2026–2027) — DOrSU FaCET  
**Application Name:** BrainBite (*"Big lessons. Small bites. Smarter learning."*)  
**Package ID:** `com.aistudio.brainbite.qwrtxz` (`minSdk 26`, `targetSdk 36`)  
**Source Repository:** https://github.com/rinduibu/BrainBite

---

## (a) Key Prompts Used in Google AI Studio

1. **Core MVP Architecture & Multilingual Reviewer Build:**  
   Prompted Google AI Studio to build a native Kotlin + Jetpack Compose + Material Design 3 Android study reviewer named **BrainBite** using MVVM, Room Database, DataStore, and Google Gemini AI (via Firebase AI Logic + App Check) to transform student lesson notes into summaries, simplified explanations, key concepts, flashcards, and 4-choice quizzes in **English**, **Filipino (Tagalog)**, and **Bisaya (Cebuano)**, backed by an offline Sample Demo Mode.
2. **Snap & Study (Photo Notes) + Weak Cards Mastery Tracking:**  
   *"go add the study photo notes and weak cards & mastery progress bar"* — Added multimodal whiteboard/page photo capture (`CAMERA` runtime permission + zero-permission Android Photo Picker), `Know It` / `Need to Review` flashcard status tracking, a **Weak Cards** study filter, **Retry Missed Questions** in quizzes, and real-time **Mastery Progress Bars** across screens.
3. **PDF & Lecture Handout Document Importer:**  
   *"go add the feature number 1"* — Added zero-permission Storage Access Framework importing (`ActivityResultContracts.OpenDocument`) for up to 2 `.pdf` handouts (with `PdfRenderer` page-1 thumbnails, page counts, size limits, and multimodal Gemini PDF parsing) alongside `.txt`, `.md`, and `.csv` study files.
4. **Live Error Troubleshooting & UI Polish:**  
   *"help me fix this"* (submitted with an emulator screenshot showing a Gemini API overload card and low-contrast filter chips) — Diagnosed and resolved both the transient server failover gap and the Material 3 chip/button layout defects.

---

## (b) Bugs, Layout Issues & AI Hallucination Safeguards Caught and Fixed

### 1. Gemini Developer API Overload Error & Failover Gap (`GeminiStudyService.kt`)
* **Issue Caught:** Generating a Bisaya (Cebuano) reviewer surfaced `"Gemini Developer API is overloaded. Please try again later."` on the Create Reviewer screen because primary (`gemini-4-hydrogen`) and secondary (`gemini-3.5-flash-lite`) requests ran back-to-back with no retry delay and only two fallback tiers.
* **Fix Implemented:** Expanded failover to a 3-model chain (`gemini-4-hydrogen` with `ThinkingLevel.LOW` -> `gemini-3.5-flash-lite` with `ThinkingLevel.MINIMAL` -> `gemini-3.8-flash` with `ThinkingLevel.LOW`) using staggered timeouts (`20s` / `18s` / `18s`), short retry delays (`1.2s` / `1.5s`), full exception `cause` chain inspection for HTTP `429`/`503`/`504` overload errors, and student-friendly recovery guidance without faking AI responses.

### 2. Selected FilterChip Contrast & Button Wrapping Defect (`Color.kt`, `CreateReviewerScreen.kt`)
* **Issue Caught:** Visual inspection of the running emulator screenshot showed that selected `FilterChip` items (*Bisaya (Cebuano)* and *Medium*) blended nearly invisibly into the `#FAF8F5` cream background because `IndigoContainerLight` (`#F3F0FF`) lacked contrast and selected chips had no border. Inside the error card, *"Open Demo Mode"* also wrapped onto two cramped lines beside *"Retry"*.
* **Fix Implemented:** Strengthened `VioletContainerLight` (`#E7DFFF`) and `IndigoContainerLight` (`#E1D8FF`), added explicit `FilterChipDefaults` selected container fills, `1.5.dp` primary borders, and `Check` icons on active chips, and refined the error recovery button to `"Demo Mode"` with `maxLines = 1` and consistent `48.dp` accessible touch-target height.

### 3. AI Hallucination & Media-Source Grounding Safeguards (`GeminiStudyService.kt`, `StudyWorkspaceViewModel.kt`)
* **Issue Caught:** Without strict grounding, LLMs can invent outside facts on short notes or fail when a user taps **Regenerate** / **+5 More Cards** on a reviewer created purely from a photo or PDF handout.
* **Fix Implemented:** Configured `systemInstruction` to require strict grounding in the student's uploaded materials, report incomplete/blurry content in `missingInfoNote`, never reveal answers inside quiz questions, and enforce structured JSON via `responseSchema` (`Schema.obj`). Added `buildEffectiveSourceNotes()` in `StudyWorkspaceViewModel` so follow-up regeneration and extra flashcard generation fall back cleanly to the reviewer's saved summary and key concepts when `sourceNotes` is only a file/photo reference.

---

## (c) Verification & Device Testing Performed Before Submission

* **Automated Build & Unit Tests (`ExampleUnitTest.kt`):**
  * Verified clean Gradle compilation (`minSdk 26`, `targetSdk 36`).
  * Executed `./gradlew :app:testDebugUnitTest --tests "com.example.ExampleUnitTest"` (`BUILD SUCCESSFUL`), verifying:
    * Sample Demo generation across English, Filipino, and Bisaya (4 options per question, valid `0..3` answer indices, non-empty explanations).
    * Room Moshi `StudyTypeConverters` round-trip serialization for key concepts, flashcard statuses, and quiz questions.
    * DataStore preference enum fallback mapping and `DocumentNoteUtils` PDF/text MIME classification & lesson title formatting.
* **Device / Emulator Testing (`<Insert Your Phone Model or Emulator, e.g., Pixel 8 API 35 / Samsung Galaxy A54 Android 14>`):**
  * Verified first-launch **Onboarding** screen and DataStore persistence so subsequent launches open directly on the **Home Dashboard**.
  * Tested **Create Reviewer** with typed notes, `.pdf`/`.txt` document import (including page-1 preview & auto-title fill), photo selection via Android Photo Picker, and multilingual generation.
  * Tested **Reviewer Results** tabs (*Summary*, *Concepts*, *Cards*, *Quiz*), saving to Room, **Interactive Flashcards** 3D flip + *Weak Cards* filtering + *Mastery Progress Bar*, and **Practice Quiz** scoring + *Retry Missed Questions*.
  * Tested **Offline-Safe Behavior** with Airplane Mode / Wi-Fi disabled: confirmed **My Reviewers** search/filter, saved flashcards/quizzes, **Settings** Dark/Light theme switching, and **Sample Demo Mode** operate without crashes, while live Gemini generation displays a clear offline notice with a **Demo Mode** shortcut.
