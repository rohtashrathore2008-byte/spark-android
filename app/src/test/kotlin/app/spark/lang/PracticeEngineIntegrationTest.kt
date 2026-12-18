package app.spark.lang

import android.content.Context
import androidx.room.Room
import org.robolectric.RuntimeEnvironment
import app.spark.lang.core.domain.Lang
import app.spark.lang.core.domain.PracticeKind
import app.spark.lang.core.domain.PromptStyle
import app.spark.lang.data.content.ContentDatabase
import app.spark.lang.data.user.UserDatabase
import app.spark.lang.domain.PracticeEngine
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class PracticeEngineIntegrationTest {

    private lateinit var context: Context
    private lateinit var userDb: UserDatabase
    private lateinit var contentDb: ContentDatabase
    private lateinit var engine: PracticeEngine

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        userDb = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val assetFile = listOf(
            java.io.File("src/main/assets/spark_content.sqlite"),
            java.io.File("app/src/main/assets/spark_content.sqlite"),
        ).first { it.exists() }
        contentDb = ContentDatabase(context) { assetFile.inputStream() }
        engine = PracticeEngine(
            contentDb = contentDb,
            fsrsDao = userDb.fsrsDao(),
            activityDao = userDb.activityDao(),
            stepDao = userDb.stepDao(),
        )
    }

    @After
    fun tearDown() {
        userDb.close()
    }

    @Test
    fun `unpacks mobile db and generates valid drills across FR and JP levels`() = runTest {
        val frA1Counts = contentDb.getLevelCounts(Lang.FR, "A1")
        assertTrue("FR A1 sentences > 50k", frA1Counts.sentenceCount > 50_000)

        val jpN5Counts = contentDb.getLevelCounts(Lang.JP, "N5")
        assertTrue("JP N5 sentences > 10k", jpN5Counts.sentenceCount > 10_000)
        assertEquals(103, jpN5Counts.kanjiCount)

        assertEquals(16, contentDb.getPassages(Lang.FR).size)
        assertEquals(16, contentDb.getPassages(Lang.JP).size)
        assertEquals(92, contentDb.getAllKana().size)

        val checks = listOf(
            Triple(Lang.FR, "A1", PracticeKind.TODAY_MIX),
            Triple(Lang.FR, "B2", PracticeKind.GRAMMAR_CLOZE),
            Triple(Lang.FR, "B1", PracticeKind.VERBS_OR_KANJI),
            Triple(Lang.FR, "A2", PracticeKind.VOCAB),
            Triple(Lang.JP, "N5", PracticeKind.TODAY_MIX),
            Triple(Lang.JP, "N3", PracticeKind.GRAMMAR_CLOZE),
            Triple(Lang.JP, "N2", PracticeKind.VERBS_OR_KANJI),
            Triple(Lang.JP, "N5", PracticeKind.STAGE0),
        )
        val rng = Random(123)
        for ((lang, lvl, kind) in checks) {
            val cards = engine.buildSprint(lang, lvl, kind, count = 10, random = rng)
            assertEquals("Expected 10 cards for $lang $lvl $kind", 10, cards.size)
            for (c in cards) {
                assertTrue("Headline non-blank for ${c.id}", c.headline.isNotBlank())
                when (val st = c.style) {
                    is PromptStyle.Choice -> assertTrue("Choice options >= 2 for ${c.id}", st.options.size >= 2)
                    is PromptStyle.TextInput -> assertTrue("Accepted answers non-empty for ${c.id}", st.acceptedAnswers.isNotEmpty())
                }
            }
        }

        // Verify recording an outcome persists FSRS card + daily activity
        val sampleCards = engine.buildSprint(Lang.FR, "A1", PracticeKind.GRAMMAR_CLOZE, count = 1, random = rng)
        engine.recordCardOutcome(sampleCards.first(), wasCorrect = true, secondsSpent = 12)
        val stored = userDb.fsrsDao().getAllForLang("fr")
        assertTrue("FSRS entry saved", stored.isNotEmpty())
    }
}
