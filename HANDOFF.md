# SPARK Languages (`spark-android`) — Handoff

> **Package:** `app.spark.lang` · **Target Device:** Pixel 4a (`sunfish`, LineageOS 24.0 / Android 17)
> **Source Data (Read-Only):** `C:\Users\rohta\.gemini\antigravity\scratch\spark\`

---

## Milestone 1 (Implemented)

### Architecture
- **`:core:domain`** — Pure Kotlin/JVM domain logic (`Models.kt`, `FsrsScheduler` FSRS-4.5 engine, `AnswerNormalizer` with FR/JP normalization + unbiased option shuffling + LingQ-style comprehension `%`).
- **`:app`** — Single-activity Jetpack Compose app (`MainActivity`, Hilt DI, DataStore `AppPrefsRepository`, Room `UserDatabase` with `fsrs_cards` + `daily_activity` + `completed_steps`, read-only unpacked `ContentDatabase` from `assets/spark_content.sqlite`, `SpeechPlayer` using Tatoeba MP3 cache + `0.75×` playback + Android TTS fallback, and `SparkWidgetProvider` for Lawnchair).

### Offline Content Asset (`scripts/prepare_mobile_db.py`)
Bundled into `app/src/main/assets/spark_content.sqlite` (`48.67 MB` raw, DEFLATE-compressed inside the APK by `aapt2`, unpacked atomically on first launch into `noBackupFilesDir`):
- `446,020` graded sentences (`279,557` French `A1–B2` + `166,463` Japanese `N5–N2`)
- `16,131` vocab entries (`FR A1–B2` + `JP N5–N1`)
- `2,230` JLPT Kanji (`N5–N1`) enriched from `kanjidic2.xml.gz` (ON/KUN readings, meanings, stroke counts)
- `92` Stage 0 Kana (Hiragana + Katakana) & `10` French Phonics rules
- `75` French verb conjugation tables (`15` verbs × `5` tenses)
- `32` graded passages & 2-speaker dialogues + `8` DELF/JLPT syllabus specs + `64` ordered learning path steps

### UI ("More Air" v2 Editorial Design)
- **Themes:** Dark (`OLED #000000` + `#ECE8E1` paper ink) and Light (`Book Paper #F5F1E8` + `#181715` sumi ink), plus Follow Phone.
- **Typography:** `Literata` for French/Japanese text; `Atkinson Hyperlegible Next` for UI chrome.
- **4 Tabs:** `Today` (readiness %, 28-day momentum strip, FSRS due count, 1-tap 10-item sprint) · `Practice` (all levels unlocked, unlimited 10-item sets) · `Read` (live `% known`, tap-to-lookup glossary + `+ Review`, comprehension check, `0.75×` slow audio) · `Progress` (FSRS breakdown, DELF/JLPT Can-Do syllabus, ordered path, theme switcher).

### ADB Install Helper
Run `install-spark.cmd` with your Pixel 4a plugged in to install `app-debug.apk` and whitelist `app.spark.lang` from Doze.

---

## Roadmap
- **Milestone 2:** Language Transfer French audio track companion + **Azure AI Speech (`centralindia` F0) live phoneme coaching** + **Finger-Draw Kana & Kanji Stroke Studio** (`KanjiVG` paths + stroke order).
- **Milestone 3:** Live **RFI / NHK Easy RSS** inside `Read` + on-demand **Gemini** level-locked roleplay over Wi-Fi + full timed **DELF / JLPT** mock exams.
