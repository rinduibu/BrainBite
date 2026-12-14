package com.example.ai

import com.example.model.FlashcardItem
import com.example.model.GeneratedReviewer
import com.example.model.KeyConcept
import com.example.model.QuizQuestion
import com.example.model.StudyDifficulty
import com.example.model.StudyLanguage

object SampleStudyData {

    val sampleNotesTitle = "Cell Structure and Organelles"
    val sampleNotesSubject = "General Biology"
    val sampleNotesText = """
        The cell is the basic structural and functional unit of all living organisms.
        Prokaryotic cells (such as bacteria) lack a membrane-bound nucleus, while eukaryotic cells (found in plants, animals, and fungi) contain a true nucleus and specialized organelles.
        The cell membrane (plasma membrane) is a selectively permeable phospholipid bilayer that regulates what enters and exits the cell.
        The nucleus stores genetic material (DNA) and coordinates cell activities like growth and reproduction.
        Mitochondria are known as the powerhouses of the cell because they generate ATP through cellular respiration.
        Ribosomes synthesize proteins from amino acids, while the Golgi apparatus modifies, sorts, and packages proteins for transport.
        Plant cells also have a rigid cell wall made of cellulose and chloroplasts that perform photosynthesis.
    """.trimIndent()

    fun createSampleReviewer(
        language: StudyLanguage,
        difficulty: StudyDifficulty
    ): GeneratedReviewer {
        return when (language) {
            StudyLanguage.ENGLISH -> GeneratedReviewer(
                lessonTitle = sampleNotesTitle,
                subject = sampleNotesSubject,
                sourceNotes = sampleNotesText,
                language = language,
                difficulty = difficulty,
                summary = "Cells are the fundamental units of life, divided into simpler prokaryotic cells without a nucleus and more complex eukaryotic cells with membrane-bound organelles. Key organelles work together like a factory: the nucleus holds DNA instructions, ribosomes build proteins, the Golgi apparatus packages them, and mitochondria produce ATP energy. Plant cells also feature a protective cellulose cell wall and chloroplasts for photosynthesis.",
                simplifiedExplanation = "Think of a eukaryotic cell like a busy city. The cell membrane is the security gate controlling who enters and leaves. The nucleus is City Hall storing the master blueprint (DNA). Mitochondria are the power plants making electricity (ATP), ribosomes are the workshops building products (proteins), and the Golgi apparatus is the post office shipping them where they need to go.",
                missingInfoNote = null,
                keyConcepts = listOf(
                    KeyConcept("Prokaryotic vs. Eukaryotic", "Prokaryotes (like bacteria) have no membrane-bound nucleus; eukaryotes (plants, animals, fungi) have a true nucleus and organelles."),
                    KeyConcept("Plasma Membrane", "A selectively permeable phospholipid bilayer controlling transport into and out of the cell."),
                    KeyConcept("Mitochondria", "Organelles that produce ATP energy through cellular respiration."),
                    KeyConcept("Ribosomes & Golgi Apparatus", "Ribosomes make proteins; the Golgi apparatus modifies, sorts, and packages them."),
                    KeyConcept("Chloroplasts & Cell Wall", "Found in plant cells for photosynthesis and rigid structural support.")
                ),
                flashcards = listOf(
                    FlashcardItem(1, "What is the main difference between prokaryotic and eukaryotic cells?", "Eukaryotic cells have a membrane-bound nucleus and organelles; prokaryotic cells do not."),
                    FlashcardItem(2, "What is the function of mitochondria?", "They generate ATP energy for the cell through cellular respiration."),
                    FlashcardItem(3, "Which organelle synthesizes proteins?", "Ribosomes synthesize proteins from amino acids."),
                    FlashcardItem(4, "What does the Golgi apparatus do?", "It modifies, sorts, and packages proteins for transport."),
                    FlashcardItem(5, "Which two structures are highlighted for plant cells?", "A rigid cellulose cell wall and chloroplasts for photosynthesis.")
                ),
                quizQuestions = listOf(
                    QuizQuestion(
                        question = "Which organelle generates ATP through cellular respiration?",
                        options = listOf("Mitochondria", "Ribosome", "Golgi apparatus", "Cell wall"),
                        correctAnswerIndex = 0,
                        explanation = "Mitochondria are the cell's powerhouses because they produce ATP via cellular respiration."
                    ),
                    QuizQuestion(
                        question = "What controls which substances enter and leave the cell?",
                        options = listOf("Nucleus", "Plasma membrane", "Chloroplast", "Ribosome"),
                        correctAnswerIndex = 1,
                        explanation = "The selectively permeable plasma membrane regulates movement into and out of the cell."
                    ),
                    QuizQuestion(
                        question = "Which organisms consist of prokaryotic cells?",
                        options = listOf("Plants", "Animals", "Bacteria", "Fungi"),
                        correctAnswerIndex = 2,
                        explanation = "Bacteria are prokaryotic and lack a membrane-bound nucleus."
                    ),
                    QuizQuestion(
                        question = "Which organelle modifies, sorts, and packages proteins?",
                        options = listOf("Golgi apparatus", "Mitochondria", "Chloroplast", "Nucleus"),
                        correctAnswerIndex = 0,
                        explanation = "After ribosomes synthesize proteins, the Golgi apparatus modifies, sorts, and packages them."
                    )
                ),
                isDemoContent = true
            )

            StudyLanguage.FILIPINO -> GeneratedReviewer(
                lessonTitle = sampleNotesTitle,
                subject = sampleNotesSubject,
                sourceNotes = sampleNotesText,
                language = language,
                difficulty = difficulty,
                summary = "Ang cell ang pangunahing yunit ng lahat ng nabubuhay na organismo. Nahahati ito sa prokaryotic cells na walang nucleus at eukaryotic cells na may tunay na nucleus at espesyalisadong organelles. Nagtutulungan ang bawat bahagi—mula sa nucleus na nagtatago ng DNA hanggang sa mitochondria na gumagawa ng enerhiya (ATP) at ribosomes na gumagawa ng protina.",
                simplifiedExplanation = "Isipin ang eukaryotic cell na parang isang abalang pabrika. Ang cell membrane ang guwardiya sa gate na nagbabantay kung ano ang pumapasok at lumalabas. Ang nucleus ang opisina ng manager na may hawak ng blueprint (DNA). Ang mitochondria ang generator ng kuryente (ATP), habang ang ribosomes at Golgi apparatus naman ang gumagawa at nagbabalot ng mga protina.",
                missingInfoNote = null,
                keyConcepts = listOf(
                    KeyConcept("Prokaryotic vs. Eukaryotic", "Walang membrane-bound nucleus ang prokaryotic cells (tulad ng bacteria), samantalang may tunay na nucleus ang eukaryotic cells."),
                    KeyConcept("Plasma Membrane", "Isang selectively permeable na harang na kumokontrol sa pagpasok at paglabas ng mga bagay sa cell."),
                    KeyConcept("Mitochondria", "Gumagawa ng enerhiyang ATP sa pamamagitan ng cellular respiration."),
                    KeyConcept("Ribosomes at Golgi Apparatus", "Gumagawa ng protina ang ribosomes; inaayos at binabalot naman ito ng Golgi apparatus."),
                    KeyConcept("Cell Wall at Chloroplasts", "Matatagpuan sa plant cells para sa matibay na hugis at photosynthesis.")
                ),
                flashcards = listOf(
                    FlashcardItem(1, "Ano ang pagkakaiba ng prokaryotic at eukaryotic cell?", "May membrane-bound nucleus ang eukaryotic cell, samantalang wala nito ang prokaryotic cell."),
                    FlashcardItem(2, "Ano ang pangunahing tungkulin ng mitochondria?", "Gumagawa ito ng ATP na nagsisilbing enerhiya ng cell."),
                    FlashcardItem(3, "Aling bahagi ang gumagawa ng protina?", "Ang ribosomes ang bumubuo ng protina mula sa amino acids."),
                    FlashcardItem(4, "Ano ang ginagawa ng Golgi apparatus?", "Inaayos, minomodipika, at binabalot nito ang mga protina para ipadala."),
                    FlashcardItem(5, "Ano ang dalawang bahaging nabanggit na nasa plant cells?", "Matibay na cellulose cell wall at chloroplasts para sa photosynthesis.")
                ),
                quizQuestions = listOf(
                    QuizQuestion(
                        question = "Aling organelle ang gumagawa ng ATP sa pamamagitan ng cellular respiration?",
                        options = listOf("Mitochondria", "Ribosome", "Golgi apparatus", "Cell wall"),
                        correctAnswerIndex = 0,
                        explanation = "Ang mitochondria ang tinatawag na powerhouse ng cell dahil dito nagmumula ang ATP."
                    ),
                    QuizQuestion(
                        question = "Ano ang kumokontrol sa pumapasok at lumalabas sa cell?",
                        options = listOf("Nucleus", "Plasma membrane", "Chloroplast", "Ribosome"),
                        correctAnswerIndex = 1,
                        explanation = "Selectively permeable ang plasma membrane kaya nito nakokontrol ang daloy ng mga substansya."
                    ),
                    QuizQuestion(
                        question = "Alin sa mga sumusunod ang halimbawa ng prokaryotic cell?",
                        options = listOf("Halaman", "Hayop", "Bacteria", "Fungi"),
                        correctAnswerIndex = 2,
                        explanation = "Ang bacteria ay prokaryotic at walang membrane-bound nucleus."
                    ),
                    QuizQuestion(
                        question = "Aling bahagi ang nag-aayos at nagbabalot ng protina?",
                        options = listOf("Golgi apparatus", "Mitochondria", "Chloroplast", "Nucleus"),
                        correctAnswerIndex = 0,
                        explanation = "Ang Golgi apparatus ang nag-aayos at nagpapadala ng mga protinang ginawa ng ribosomes."
                    )
                ),
                isDemoContent = true
            )

            StudyLanguage.BISAYA -> GeneratedReviewer(
                lessonTitle = sampleNotesTitle,
                subject = sampleNotesSubject,
                sourceNotes = sampleNotesText,
                language = language,
                difficulty = difficulty,
                summary = "Ang cell mao ang pinakabatakang bahin sa tanang buhing organismo. Adunay prokaryotic cells (sama sa bacteria) nga walay tinuod nga nucleus, ug eukaryotic cells (sama sa tanom ug hayop) nga adunay nucleus ug mga organelles. Ang matag organelle adunay kaugalingong trabaho aron magpabiling buhi ug kusgan ang cell.",
                simplifiedExplanation = "Hunahunaa nga ang eukaryotic cell sama sa usa ka lungsod. Ang cell membrane mao ang security guard sa pultahan nga nagbantay sa mosulod ug mogawas. Ang nucleus mao ang opisina nga nagtipig sa DNA. Ang mitochondria mao ang planta sa kuryente nga naghimo og ATP nga kusog, samtang ang ribosomes ug Golgi apparatus maoy naghimo ug nagputos sa mga protina.",
                missingInfoNote = null,
                keyConcepts = listOf(
                    KeyConcept("Prokaryotic vs. Eukaryotic", "Ang prokaryotic walay membrane-bound nucleus, samtang ang eukaryotic adunay tinuod nga nucleus ug mga organelles."),
                    KeyConcept("Plasma Membrane", "Selectively permeable nga sapot nga nagkontrol sa pagsulod ug paggawas sa mga substansya."),
                    KeyConcept("Mitochondria", "Naghimo og ATP nga enerhiya pinaagi sa cellular respiration."),
                    KeyConcept("Ribosomes ug Golgi Apparatus", "Ribosomes ang naghimo og protina; Golgi apparatus ang nag-usab, naghan-ay, ug nagputos niini."),
                    KeyConcept("Cell Wall ug Chloroplasts", "Anaa sa plant cells alang sa lig-on nga porma ug photosynthesis.")
                ),
                flashcards = listOf(
                    FlashcardItem(1, "Unsay kalainan sa prokaryotic ug eukaryotic cells?", "Ang eukaryotic cells adunay membrane-bound nucleus, samtang ang prokaryotic walay ingon niini."),
                    FlashcardItem(2, "Unsay trabaho sa mitochondria?", "Naghimo kini og ATP nga enerhiya alang sa cell."),
                    FlashcardItem(3, "Unsang bahina ang naghimo og protina?", "Ang ribosomes ang naghimo og protina gikan sa amino acids."),
                    FlashcardItem(4, "Unsay papel sa Golgi apparatus?", "Kini ang naghan-ay ug nagputos sa mga protina aron maapod-apod."),
                    FlashcardItem(5, "Unsay duha ka espesyal nga bahin sa plant cell?", "Lig-on nga cellulose cell wall ug chloroplasts alang sa photosynthesis.")
                ),
                quizQuestions = listOf(
                    QuizQuestion(
                        question = "Asa nga organelle ang naghimo og ATP pinaagi sa cellular respiration?",
                        options = listOf("Mitochondria", "Ribosome", "Golgi apparatus", "Cell wall"),
                        correctAnswerIndex = 0,
                        explanation = "Ang mitochondria mao ang powerhouse sa cell nga naghimo og ATP nga enerhiya."
                    ),
                    QuizQuestion(
                        question = "Unsay nagbantay sa mosulod ug mogawas sa cell?",
                        options = listOf("Nucleus", "Plasma membrane", "Chloroplast", "Ribosome"),
                        correctAnswerIndex = 1,
                        explanation = "Ang plasma membrane kay selectively permeable aron makontrol ang mosulod ug mogawas."
                    ),
                    QuizQuestion(
                        question = "Asa niini ang pananglitan sa prokaryotic cell?",
                        options = listOf("Tanom", "Hayop", "Bacteria", "Fungi"),
                        correctAnswerIndex = 2,
                        explanation = "Ang bacteria kay prokaryotic ug walay membrane-bound nucleus."
                    ),
                    QuizQuestion(
                        question = "Unsa ang naghan-ay ug nagputos sa mga protina?",
                        options = listOf("Golgi apparatus", "Mitochondria", "Chloroplast", "Nucleus"),
                        correctAnswerIndex = 0,
                        explanation = "Ang Golgi apparatus ang naghan-ay ug nagputos sa mga protina nga gihimo sa ribosomes."
                    )
                ),
                isDemoContent = true
            )
        }
    }
}
