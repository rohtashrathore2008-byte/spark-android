package app.spark.lang.data.user

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.spark.lang.core.domain.Lang
import app.spark.lang.core.domain.PoolScope
import app.spark.lang.core.domain.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "spark_prefs")

data class UserPrefs(
    val activeLang: Lang = Lang.FR,
    val frLevel: String = "A1",
    val jpLevel: String = "N5",
    val themeMode: ThemeMode = ThemeMode.DARK,
    val poolScope: PoolScope = PoolScope.STRICT_UNLOCKED,
    val azureSpeechKey: String = "",
    val azureSpeechRegion: String = "centralindia",
    val showJpFurigana: Boolean = true,
) {
    fun levelFor(lang: Lang): String = if (lang == Lang.FR) frLevel else jpLevel
}

@Singleton
class AppPrefsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val keyLang = stringPreferencesKey("active_lang")
    private val keyFrLevel = stringPreferencesKey("fr_level")
    private val keyJpLevel = stringPreferencesKey("jp_level")
    private val keyTheme = stringPreferencesKey("theme_mode")
    private val keyPoolScope = stringPreferencesKey("pool_scope")
    private val keyAzureKey = stringPreferencesKey("azure_speech_key")
    private val keyAzureRegion = stringPreferencesKey("azure_speech_region")
    private val keyJpFurigana = booleanPreferencesKey("show_jp_furigana")

    val prefs: Flow<UserPrefs> = context.dataStore.data.map { p ->
        UserPrefs(
            activeLang = Lang.fromCode(p[keyLang] ?: Lang.FR.code),
            frLevel = p[keyFrLevel] ?: "A1",
            jpLevel = p[keyJpLevel] ?: "N5",
            themeMode = runCatching { ThemeMode.valueOf(p[keyTheme] ?: ThemeMode.DARK.name) }
                .getOrDefault(ThemeMode.DARK),
            poolScope = runCatching { PoolScope.valueOf(p[keyPoolScope] ?: PoolScope.STRICT_UNLOCKED.name) }
                .getOrDefault(PoolScope.STRICT_UNLOCKED),
            azureSpeechKey = p[keyAzureKey] ?: "",
            azureSpeechRegion = (p[keyAzureRegion] ?: "centralindia").ifBlank { "centralindia" },
            showJpFurigana = p[keyJpFurigana] ?: true,
        )
    }

    suspend fun setActiveLang(lang: Lang) {
        context.dataStore.edit { it[keyLang] = lang.code }
    }

    suspend fun setLevel(lang: Lang, level: String) {
        context.dataStore.edit {
            if (lang == Lang.FR) it[keyFrLevel] = level else it[keyJpLevel] = level
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[keyTheme] = mode.name }
    }

    suspend fun setPoolScope(scope: PoolScope) {
        context.dataStore.edit { it[keyPoolScope] = scope.name }
    }

    suspend fun setAzureSpeechConfig(key: String, region: String) {
        context.dataStore.edit {
            it[keyAzureKey] = key.trim()
            it[keyAzureRegion] = region.trim().ifBlank { "centralindia" }
        }
    }

    suspend fun setShowJpFurigana(show: Boolean) {
        context.dataStore.edit { it[keyJpFurigana] = show }
    }
}
