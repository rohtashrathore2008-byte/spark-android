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
