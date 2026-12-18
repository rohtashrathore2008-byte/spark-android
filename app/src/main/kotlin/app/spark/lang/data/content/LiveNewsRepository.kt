package app.spark.lang.data.content

import app.spark.lang.core.domain.AnswerNormalizer
import app.spark.lang.core.domain.Lang
import app.spark.lang.core.domain.LiveNewsItem
import app.spark.lang.core.domain.PassageItem
import app.spark.lang.core.domain.PassageQuestion
import app.spark.lang.data.user.CachedNewsEntity
import app.spark.lang.data.user.NewsDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import javax.xml.parsers.DocumentBuilderFactory

@Singleton
class LiveNewsRepository @Inject constructor(
    private val newsDao: NewsDao,
    private val contentDb: ContentDatabase,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private data class FeedSpec(val source: String, val url: String, val level: String, val maxItems: Int)

    private val frFeeds = listOf(
        FeedSpec(
            source = "RFI Français Facile",
            url = "https://francaisfacile.rfi.fr/fr/podcasts/journal-en-fran%C3%A7ais-facile/podcast",
            level = "B1",
            maxItems = 8,
        ),
        FeedSpec(
            source = "RFI Actualités",
            url = "https://www.rfi.fr/fr/rss",
            level = "B2",
            maxItems = 10,
        ),
    )

    private val jpFeeds = listOf(
        FeedSpec(
            source = "NHK ニュース",
            url = "https://www3.nhk.or.jp/rss/news/cat0.xml",
            level = "N3",
            maxItems = 10,
        ),
        FeedSpec(
            source = "NHK 社会",
            url = "https://www3.nhk.or.jp/rss/news/cat1.xml",
            level = "N3",
            maxItems = 8,
        ),
    )

    fun observeCached(lang: Lang): Flow<List<LiveNewsItem>> =
        newsDao.observeForLang(lang.code).map { rows ->
            rows.map { r ->
                val lines = runCatching { json.decodeFromString<List<String>>(r.linesJson) }
                    .getOrDefault(emptyList())
                LiveNewsItem(
                    id = r.id,
                    lang = Lang.fromCode(r.lang),
                    source = r.source,
                    level = r.level,
                    pubDate = r.pubDate,
                    title = r.title,
                    summaryLines = lines,
                    link = r.link,
                    audioUrl = r.audioUrl,
                    fetchedEpochMs = r.fetchedEpochMs,
                )
            }
        }

    suspend fun refresh(lang: Lang): Result<Int> = withContext(Dispatchers.IO) {
        val feeds = if (lang == Lang.FR) frFeeds else jpFeeds
        val collected = mutableListOf<LiveNewsItem>()
        var lastError: Throwable? = null
        val now = System.currentTimeMillis()
        for ((idx, spec) in feeds.withIndex()) {
            runCatching {
                val req = Request.Builder()
                    .url(spec.url)
                    .header("User-Agent", "Mozilla/5.0 SparkLang/1.0")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val body = resp.body.string()
                    parseRssXml(body, lang, spec.source, spec.level, now - idx)
                        .take(spec.maxItems)
                }
            }.onSuccess { list ->
                collected.addAll(list)
            }.onFailure { err ->
                lastError = err
            }
        }
        if (collected.isEmpty()) {
            return@withContext Result.failure(lastError ?: IllegalStateException("No news items returned"))
        }
        val entities = collected.distinctBy { it.id }.map { item ->
            CachedNewsEntity(
                id = item.id,
                lang = item.lang.code,
                source = item.source,
                level = item.level,
                pubDate = item.pubDate,
                title = item.title,
                linesJson = json.encodeToString(item.summaryLines),
                link = item.link,
                audioUrl = item.audioUrl,
                fetchedEpochMs = item.fetchedEpochMs,
            )
        }
        newsDao.upsertAll(entities)
        newsDao.pruneOld(lang.code)
        Result.success(entities.size)
    }

    suspend fun toPassageItem(item: LiveNewsItem): PassageItem {
        val rawText = (listOf(item.title) + item.summaryLines).joinToString(" ")
        val glossary = linkedMapOf<String, String>()
        if (item.lang == Lang.FR) {
            val words = AnswerNormalizer.tokenizeFrenchWords(rawText)
                .filter { it.length >= 4 }
                .distinct()
                .take(24)
            for (w in words) {
                if (glossary.size >= 10) break
                val g = contentDb.lookupWordGloss(Lang.FR, w)
                if (g != null) glossary[w] = g
            }
        } else {
            val kanjiHits = Regex("[\\u4e00-\\u9fff]{1,4}").findAll(rawText)
                .map { it.value }
                .distinct()
                .take(24)
                .toList()
            for (k in kanjiHits) {
                if (glossary.size >= 10) break
                val g = contentDb.lookupWordGloss(Lang.JP, k)
                if (g != null) glossary[k] = g
            }
        }
        return PassageItem(
            id = item.id,
            lang = item.lang,
            mode = "read",
            level = item.level,
            kind = item.source,
            title = item.title,
            lines = item.summaryLines.ifEmpty { listOf(item.title) },
            glossary = glossary,
            translation = if (item.link.isNotBlank()) "Source: ${item.link}" else "",
            questions = listOf(
                PassageQuestion(
                    type = "gist",
                    prompt = "What is the main topic of this ${item.source} dispatch?",
                    options = listOf(
                        item.title.take(80),
                        "A grammar exercise on irregular conjugations",
                        "A weather alert from last year's archive",
                    ),
                    correctIndex = 0,
                    hint = "Look at the headline and first sentence.",
                    solution = item.title,
                )
            ),
        )
    }

    internal fun parseRssXml(
        xml: String,
        lang: Lang,
        source: String,
        defaultLevel: String,
        baseEpochMs: Long = System.currentTimeMillis(),
    ): List<LiveNewsItem> {
        val dbf = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        }
        val doc = dbf.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        val nodes = doc.getElementsByTagName("item")
        val out = mutableListOf<LiveNewsItem>()
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as? Element ?: continue
            val title = cleanHtml(childText(el, "title"))
            val rawDesc = childText(el, "description").ifBlank { childText(el, "content:encoded") }
            val desc = cleanHtml(rawDesc)
            val link = childText(el, "link").trim()
            val pub = childText(el, "pubDate").trim().take(22)
            var audioUrl: String? = null
            val enclosures = el.getElementsByTagName("enclosure")
            if (enclosures.length > 0) {
                val enc = enclosures.item(0) as? Element
                val u = enc?.getAttribute("url")?.trim().orEmpty()
                if (u.startsWith("http")) audioUrl = u
            }
            if (title.isBlank()) continue
            val lines = splitReadableLines(desc).ifEmpty { listOf(title) }
            val id = "news_${lang.code}_${sha8(link.ifBlank { title })}"
            out.add(
                LiveNewsItem(
                    id = id,
                    lang = lang,
                    source = source,
                    level = defaultLevel,
                    pubDate = pub,
                    title = title,
                    summaryLines = lines,
                    link = link,
                    audioUrl = audioUrl,
                    fetchedEpochMs = baseEpochMs - (i * 10L),
                )
            )
        }
        return out
    }

    private fun childText(parent: Element, tagName: String): String {
        val list = parent.getElementsByTagName(tagName)
        return if (list.length > 0) list.item(0).textContent?.trim().orEmpty() else ""
    }

    private fun cleanHtml(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("\u00A0", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&rsquo;", "'")
            .replace("&lsquo;", "'")
            .replace("&laquo;", "«")
            .replace("&raquo;", "»")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("[ \\t]+"), " ")
            .trim()
    }

    private fun splitReadableLines(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return text.split('\n')
            .flatMap { para ->
                val p = para.trim()
                if (p.length <= 160) listOf(p)
                else p.split(Regex("(?<=[。.!?])\\s*")).filter { it.isNotBlank() }
            }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(12)
    }

    private fun sha8(s: String): String {
        val bytes = MessageDigest.getInstance("SHA-1").digest(s.toByteArray(Charsets.UTF_8))
        return bytes.take(4).joinToString("") { "%02x".format(it) }
    }
}
