package app.spark.lang.core.domain

enum class Lang(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val levels: List<String>,
) {
    FR("fr", "French", "Français", listOf("A1", "A2", "B1", "B2")),
    JP("jp", "Japanese", "日本語", listOf("N5", "N4", "N3", "N2", "N1"));

    companion object {
        fun fromCode(code: String): Lang = entries.firstOrNull { it.code == code } ?: FR
    }
}

enum class ThemeMode { PHONE, DARK, LIGHT }

enum class PoolScope { STRICT_UNLOCKED, OPEN_SANDBOX }

enum class MemoryBand {
    NEW,
    LEARNING,
    KNOWN;

    companion object {
        const val KNOWN_THRESHOLD_DAYS = 21.0

        fun fromStability(stabilityDays: Double?): MemoryBand = when {
            stabilityDays == null -> NEW
            stabilityDays >= KNOWN_THRESHOLD_DAYS -> KNOWN
            else -> LEARNING
        }
    }
}

enum class PracticeKind(val label: String) {
    TODAY_MIX("Daily Mix"),
    I_PLUS_ONE("i+1 Sentences"),
    GRAMMAR_CLOZE("Grammar & Particles"),
    VERBS_OR_KANJI("Verbs & Kanji"),
    VOCAB("Vocabulary in Context"),
    STAGE0("Script & Sound"),
    LISTENING("Listening"),
    SPEAKING("Speaking"),
    HANDWRITING("Stroke Studio"),
    CHECKPOINT("Level Checkpoint"),
}

sealed interface PromptStyle {
    data class Choice(
        val options: List<String>,
        val correctIndex: Int,
    ) : PromptStyle

    data class TextInput(
        val acceptedAnswers: List<String>,
        val placeholder: String,
    ) : PromptStyle

    data class WordTiles(
        val correctTokens: List<String>,
        val distractorTokens: List<String>,
        val acceptedJoined: List<String>,
    ) : PromptStyle
}

data class DrillCard(
    val id: String,
    val itemKey: String,
    val lang: Lang,
    val level: String,
    val tag: String,
    val headline: String,
    val targetLanguagePrompt: String?,
    val supportingNote: String?,
    val audioText: String?,
    val tatoebaAudioId: Int?,
    val hint: String,
    val explanation: String,
    val style: PromptStyle,
    val trackWords: List<String> = emptyList(),
    val segments: List<String> = emptyList(),
    val glossMap: Map<String, String> = emptyMap(),
)

data class PassageQuestion(
    val type: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val hint: String,
    val solution: String,
)

data class PassageItem(
    val id: String,
    val lang: Lang,
    val mode: String,
    val level: String,
    val kind: String,
    val title: String,
    val lines: List<String>,
    val glossary: Map<String, String>,
    val translation: String,
    val questions: List<PassageQuestion>,
)

data class SyllabusLevelInfo(
    val lang: Lang,
    val level: String,
    val exam: String,
    val guidedHours: String,
    val canDo: List<String>,
    val grammar: List<String>,
)

data class PathStepInfo(
    val lang: Lang,
    val stepNum: Int,
    val stepId: String,
    val chapter: String,
    val kind: String,
    val title: String,
    val why: String,
    val estMin: Int,
    val tag: String,
    val done: Boolean = false,
)

data class LessonBrick(
    val display: String,
    val reading: String,
    val meaning: String,
    val literal: String,
    val audioText: String,
    val category: String,
    val tokens: List<String>,
)

data class ContrastPair(
    val left: String,
    val right: String,
    val note: String,
    val audioText: String,
)

data class ConceptBlueprint(
    val headline: String,
    val bullets: List<String>,
    val contrasts: List<ContrastPair>,
)

data class LessonBuildItem(
    val kind: String, // "tiles" or "text"
    val promptEn: String,
    val target: String,
    val tokens: List<String>,
    val distractors: List<String>,
    val accepted: List<String>,
    val hint: String,
    val explanation: String,
    val gloss: Map<String, String> = emptyMap(),
)

data class DialogueTurn(
    val speaker: String,
    val text: String,
    val tokens: List<String>,
    val eng: String,
)

data class LessonDialogue(
    val title: String,
    val plays: Int,
    val turns: List<DialogueTurn>,
    val questions: List<PassageQuestion>,
)

data class LessonCheckout(
    val scenario: String,
    val promptEn: String,
    val tokens: List<String>,
    val distractors: List<String>,
    val accepted: List<String>,
    val sample: String,
    val hint: String,
    val gloss: Map<String, String> = emptyMap(),
)

data class GuidedUnit(
    val id: String,
    val lang: Lang,
    val level: String,
    val ord: Int,
    val chapter: String,
    val title: String,
    val subtitle: String,
    val estMin: Int,
    val ltTracks: List<Int>,
    val bricks: List<LessonBrick>,
    val blueprint: ConceptBlueprint,
    val builds: List<LessonBuildItem>,
    val dialogue: LessonDialogue,
    val checkout: LessonCheckout,
)

data class LtDrillItem(
    val kind: String,
    val promptEn: String,
    val target: String,
    val tokens: List<String>,
    val distractors: List<String>,
    val accepted: List<String>,
    val hint: String,
)

data class LtTrackItem(
    val trackNum: Int,
    val id: String,
    val title: String,
    val focus: String,
    val linkedUnitId: String,
    val durationSec: Int,
    val lqObject: String,
    val lqBytes: Long,
    val hqObject: String,
    val drills: List<LtDrillItem>,
)

data class SpeechWordScore(
    val word: String,
    val score: Int,
    val errorType: String = "None",
    val weakPhonemes: List<String> = emptyList(),
)

data class SpeechEvalResult(
    val transcript: String,
    val matched: Boolean,
    val similarityPct: Int,
    val overallScore: Int? = null,
    val accuracyScore: Int? = null,
    val fluencyScore: Int? = null,
    val completenessScore: Int? = null,
    val wordScores: List<SpeechWordScore> = emptyList(),
    val tips: List<String> = emptyList(),
    val hasMirrorAudio: Boolean = false,
    val usedAzure: Boolean = false,
)

data class StrokeCharacterSpec(
    val char: String,
    val reading: String,
    val meaning: String,
    val level: String,
    val radicals: List<String>,
    val strokesSvg: List<String>,
)

data class LiveNewsItem(
    val id: String,
    val lang: Lang,
    val source: String,
    val level: String,
    val pubDate: String,
    val title: String,
    val summaryLines: List<String>,
    val link: String,
    val audioUrl: String? = null,
    val fetchedEpochMs: Long = 0L,
)

data class CheckpointSummary(
    val level: String,
    val bestScorePct: Int,
    val passed: Boolean,
    val attempts: Int,
    val lastEpochMs: Long,
)
