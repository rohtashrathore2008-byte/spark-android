package app.spark.lang

import android.content.Context
import androidx.room.Room
import org.robolectric.RuntimeEnvironment
import app.spark.lang.core.domain.Lang
import app.spark.lang.core.domain.PoolScope
import app.spark.lang.core.domain.PracticeKind
import app.spark.lang.core.domain.PromptStyle
import app.spark.lang.data.content.ContentDatabase
import app.spark.lang.data.content.LiveNewsRepository
import app.spark.lang.data.content.StrokeRepository
import app.spark.lang.data.user.AppPrefsRepository
import app.spark.lang.data.user.ProgressBackupManager
import app.spark.lang.data.user.UserDatabase
import app.spark.lang.domain.PracticeEngine
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
            val scope = if (kind == PracticeKind.TODAY_MIX) PoolScope.STRICT_UNLOCKED else PoolScope.OPEN_SANDBOX
            val cards = engine.buildSprint(lang, lvl, kind, count = 10, scope = scope, random = rng)
            assertEquals("Expected 10 cards for $lang $lvl $kind", 10, cards.size)
            for (c in cards) {
                assertTrue("Headline non-blank for ${c.id}", c.headline.isNotBlank())
                when (val st = c.style) {
                    is PromptStyle.Choice -> assertTrue("Choice options >= 2 for ${c.id}", st.options.size >= 2)
                    is PromptStyle.TextInput -> assertTrue("Accepted answers non-empty for ${c.id}", st.acceptedAnswers.isNotEmpty())
                    is PromptStyle.WordTiles -> assertTrue("WordTiles tokens non-empty for ${c.id}", st.correctTokens.isNotEmpty())
                }
            }
        }

        // Verify Milestone 2B content: 34 FR + 34 JP guided units (Stage0 -> B2 / N2) & 40 LT tracks
        val frUnits = contentDb.getGuidedUnits(Lang.FR)
        val jpUnits = contentDb.getGuidedUnits(Lang.JP)
        val ltTracks = contentDb.getLtTracks()
        assertEquals(34, frUnits.size)
        assertEquals(34, jpUnits.size)
        assertEquals(40, ltTracks.size)
        assertEquals(listOf("Stage0", "A1", "A2", "B1", "B2"), frUnits.map { it.level }.distinct())
        assertEquals(listOf("Stage0", "N5", "N4", "N3", "N2"), jpUnits.map { it.level }.distinct())
        assertTrue("FR B2 capstone unit loaded", contentDb.getGuidedUnit("fr-b2-6")?.bricks?.isNotEmpty() == true)
        assertTrue("JP N2 capstone unit loaded", contentDb.getGuidedUnit("jp-n2-6")?.bricks?.isNotEmpty() == true)
        assertTrue("LT track 1 has valid 64-char CAS object", ltTracks.first().lqObject.length == 64)

        // Day-1 STRICT_UNLOCKED TODAY_MIX must contain ZERO random Tatoeba ambushes
        val frDay1 = engine.buildSprint(Lang.FR, "A1", PracticeKind.TODAY_MIX, count = 10, scope = PoolScope.STRICT_UNLOCKED, random = rng)
        val jpDay1 = engine.buildSprint(Lang.JP, "N5", PracticeKind.TODAY_MIX, count = 10, scope = PoolScope.STRICT_UNLOCKED, random = rng)
        assertFalse("Day-1 FR strict pool has no raw sent_ ambush", frDay1.any { it.itemKey.contains(":sent_") })
        assertFalse("Day-1 JP strict pool has no raw sent_ ambush", jpDay1.any { it.itemKey.contains(":sent_") })

        // Completing Unit 1 unlocks bricks & path step, and builds LT drills
        engine.completeGuidedUnit(frUnits.first(), secondsSpent = 300)
        assertTrue("fr-s0-1 marked done", "fr-s0-1" in userDb.stepDao().getCompletedIds("fr"))
        assertTrue("Unit 1 bricks saved in FSRS", userDb.fsrsDao().getAllForLang("fr").isNotEmpty())
        val ltCards = engine.buildLtTrackSprint(ltTracks.first(), random = rng)
        assertTrue("LT track sprint non-empty", ltCards.isNotEmpty())

        // Baseline unlock adds assumed vocab without creating due reviews
        val dueBefore = userDb.fsrsDao().getDue("fr", System.currentTimeMillis(), 100).size
        val unlockedCount = engine.unlockBaselineForLevel(Lang.FR, "A2")
        assertTrue("Baseline A1 vocab inserted", unlockedCount > 100)
        val dueAfter = userDb.fsrsDao().getDue("fr", System.currentTimeMillis(), 100).size
        assertEquals("Baseline unlock must not flood FSRS due queue", dueBefore, dueAfter)

        // Milestone 3: StrokeRepository loads KanjiVG strokes cleanly for Hiragana, Katakana, N5 Kanji
        val strokeFile = listOf(
            java.io.File("src/main/assets/stroke_data.json"),
            java.io.File("app/src/main/assets/stroke_data.json"),
        ).first { it.exists() }
        val strokeRepo = StrokeRepository(context, contentDb) { strokeFile.inputStream() }
        val hiraDeck = strokeRepo.getDeck("Hiragana", limit = 20)
        val kataDeck = strokeRepo.getDeck("Katakana", limit = 20)
        val n5Deck = strokeRepo.getDeck("N5", limit = 40)
        assertTrue("Hiragana stroke deck non-empty", hiraDeck.isNotEmpty())
        assertTrue("Katakana stroke deck non-empty", kataDeck.isNotEmpty())
        val restKanji = n5Deck.firstOrNull { it.char == "休" }
        assertEquals("休 has 6 strokes in KanjiVG", 6, restKanji?.strokesSvg?.size)

        // Milestone 3: Furigana annotation + Speaking + Checkpoint drills + RSS parser
        val annotated = contentDb.annotateJapaneseFurigana(listOf("今日は学校へ行きます。"))
        assertTrue("Furigana inserts reading parentheses", annotated.first().contains("("))

        val speakingCards = engine.buildSprint(Lang.FR, "A1", PracticeKind.SPEAKING, count = 10, scope = PoolScope.STRICT_UNLOCKED, random = rng)
        assertEquals(10, speakingCards.size)
        val cpCards = engine.buildSprint(Lang.JP, "N4", PracticeKind.CHECKPOINT, count = 20, scope = PoolScope.OPEN_SANDBOX, random = rng)
        assertEquals(20, cpCards.size)

        val newsRepo = LiveNewsRepository(userDb.newsDao(), contentDb)
        val sampleRss = """
            <rss version="2.0"><channel><item>
              <title>Un test RFI facile</title>
              <description>&lt;p&gt;Le journal en français facile du soir.&lt;/p&gt;</description>
              <link>https://francaisfacile.rfi.fr/test</link>
              <pubDate>Fri, 18 Dec 2026</pubDate>
              <enclosure url="https://example.com/audio.mp3" type="audio/mpeg"/>
            </item></channel></rss>
        """.trimIndent()
        val parsedNews = newsRepo.parseRssXml(sampleRss, Lang.FR, "RFI Français Facile", "B1")
        assertEquals(1, parsedNews.size)
        assertEquals("https://example.com/audio.mp3", parsedNews.first().audioUrl)
        val newsPassage = newsRepo.toPassageItem(parsedNews.first())
        assertEquals("Un test RFI facile", newsPassage.title)

        // Milestone 3: JSON Progress Backup export -> import into fresh DB
        val prefsRepo = AppPrefsRepository(context)
        val exporter = ProgressBackupManager(
            prefsRepo, userDb.fsrsDao(), userDb.activityDao(),
            userDb.stepDao(), userDb.ltProgressDao(), userDb.checkpointDao(),
        )
        val exportedJson = exporter.exportJson()
        val freshDb = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java).allowMainThreadQueries().build()
        try {
            val importer = ProgressBackupManager(
                prefsRepo, freshDb.fsrsDao(), freshDb.activityDao(),
                freshDb.stepDao(), freshDb.ltProgressDao(), freshDb.checkpointDao(),
            )
            val restored = importer.importJson(exportedJson).getOrThrow()
            assertTrue("Backup restored records", restored > 0)
            assertEquals(userDb.fsrsDao().getAllForLang("fr").size, freshDb.fsrsDao().getAllForLang("fr").size)
        } finally {
            freshDb.close()
        }
    }
}
