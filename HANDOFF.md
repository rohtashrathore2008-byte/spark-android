# SPARK Languages (`spark-android`) — Handoff

> **Package:** `app.spark.lang` · **Target Device:** Pixel 4a (`sunfish`, LineageOS 24.0 / Android 17)
> **Source Data (Read-Only):** `C:\Users\rohta\.gemini\antigravity\scratch\spark\`

---

## Milestone 1 (Implemented)

### Architecture
- **`:core:domain`** — Pure Kotlin/JVM domain logic (`Models.kt`, `FsrsScheduler` FSRS-4.5 engine, `AnswerNormalizer` with FR/JP normalization + unbiased option shuffling + LingQ-style comprehension `%`).
- **`:app`** — Single-activity Jetpack Compose app (`MainActivity`, Hilt DI, DataStore `AppPrefsRepository`, Room `UserDatabase` with `fsrs_cards` + `daily_activity` + `completed_steps`, read-only unpacked `ContentDatabase` from `assets/spark_content.sqlite`, `SpeechPlayer` using Tatoeba MP3 cache + `0.75×` playback + Android TTS fallback, and `SparkWidgetProvider` for Lawnchair).

### Offline Content Asset (`scripts/prepare_mobile_db.py`)
Bundled into `app/src/main/assets/spark_content.sqlite` (`49.29 MiB` raw, DEFLATE-compressed inside the APK by `aapt2`, unpacked atomically on first launch into `noBackupFilesDir/spark_content_v3.sqlite`):
- `446,020` graded sentences (`279,557` French `A1–B2` + `166,463` Japanese `N5–N2`)
- `16,131` vocab entries (`FR A1–B2` + `JP N5–N1`)
- `2,230` JLPT Kanji (`N5–N1`) enriched from `kanjidic2.xml.gz` (ON/KUN readings, meanings, stroke counts)
- `92` Stage 0 Kana (Hiragana + Katakana) & `10` French Phonics rules
- `75` French verb conjugation tables (`15` verbs × `5` tenses)
- `68` zero-assumption **Guided Lessons** (`34 FR` Stage 0 + `A1–B2` · `34 JP` Stage 0 + `N5–N2`), `40` **Language Transfer** tracks, `32` graded passages & 2-speaker dialogues, `8` DELF/JLPT syllabus specs, and `100` ordered learning path steps

### UI ("More Air" v2 Editorial Design)
- **Themes:** Dark (`OLED #000000` + `#ECE8E1` paper ink) and Light (`Book Paper #F5F1E8` + `#181715` sumi ink), plus Follow Phone.
- **Typography:** `Literata` for French/Japanese text; `Atkinson Hyperlegible Next` for UI chrome.
- **4 Tabs:** `Today` (readiness %, 28-day momentum strip, FSRS due count, 1-tap 10-item sprint) · `Practice` (all levels unlocked, unlimited 10-item sets) · `Read` (live `% known`, tap-to-lookup glossary + `+ Review`, comprehension check, `0.75×` slow audio) · `Progress` (FSRS breakdown, DELF/JLPT Can-Do syllabus, ordered path, theme switcher).

### ADB Install Helper
Run `install-spark.cmd` with your Pixel 4a plugged in to install `app-debug.apk` and whitelist `app.spark.lang` from Doze.

---

## Milestone 2A (Implemented)
- **32 Zero-Assumption Guided Lessons (`16 FR` Stage 0 + DELF A1 · `16 JP` Stage 0 + JLPT N5):**
  - 5-step lesson loop (`Bricks Sheet` with fast-track *"Got these → Build"* -> `Concept Blueprint` -> `Word-Tiles / Typed Active Build` -> `2-Play/1-Play Dialogue Ear Check` -> `Production Check-Out`), validated at build time so zero untaught words ever appear before being taught.
  - Japanese follows strict **Sound Before Kanji** ordering and retires Romaji from `jp-n5-1` onward.
- **Strict Known-Word Gate (`PoolScope.STRICT_UNLOCKED`):** Free practice and `Today` mix strictly from your unlocked bricks + FSRS cards + verified `i+1` Tatoeba sentences (`<= 1` unknown), with tap-to-peek inline word glosses and `Hard / Good / Easy` FSRS ratings. Optional **Baseline Level Unlock** marks prior-level vocab familiar when jumping directly to `A2+` / `N4+`.
- **Language Transfer French (All 40 Official Tracks):** Integrated player with offline caching, seek (`-10s`/`+15s`), playback speed (`0.85×–1.15×`), position resume in Room (`UserDatabase` v2), and linked active sentence-building drills per track.

## Milestone 2B (Implemented)
- **Full Upper-Level Ladder (`68` Guided Lessons):** Completed `DELF A2–B2` (`18` FR units) and `JLPT N4–N2` (`18` JP units) with build-time zero-assumption token/character validation across `scripts/curriculum_upper.py` and `scripts/curriculum_m2.py`.
- **Mobbin-Inspired UI De-Clutter Pass:**
  - `Today`: Clean level-scoped Hero `"Up Next"` card (`Start Lesson →`), single contextual secondary card (`Review due` or `Quick 10-card practice`), compact plain-English progress card (`Words learned`, `Time practiced`, 28-day strip).
  - `GuidedLessonScreen`: Minimal `×` + `1 / 5` header, paged 3-brick cards, `Hint & Glossary` `ModalBottomSheet` (replacing inline `Peek:` chips), and 1 dialogue comprehension question at a time.
  - `LanguageTransferScreen` + Floating Mini-Player: Spacious 40-track list, dedicated Now Playing `ModalBottomSheet`, and persistent dismissible Mini-Player docked above `SparkBottomBar`.
  - `Practice` & `Read`: Direct level-filtered Guided Lessons, `2×2` Practice drill grid, and 2-segment French `Read` toggle (`Stories & Dialogues` | `Language Transfer · 40`).

## Milestone 3 (Implemented)
- **Speak-to-Answer & Optional Phoneme Coaching (`VoiceCoach`):** Zero-key `SpeechRecognizer` (`fr-FR` / `ja-JP`) integrated into `SessionScreen`, `GuidedLessonScreen` (`Build` & `Final Check`), and dedicated `Speaking 🎤` Practice drills, with optional Azure AI Speech `F0` REST phoneme assessment (`0–100` word/phoneme chips + articulatory tips) and 16kHz WAV mirror comparison.
- **Finger-Draw Kana & Kanji Stroke Studio (`StrokeStudioScreen` + `StrokeEvaluator` + `stroke_data.json`):** Offline KanjiVG (`2,322` Hiragana, Katakana, and JLPT N5–N1 Kanji characters + radical glosses) with live canvas stroke-order & direction validation, guide/blind toggle, and FSRS scheduling.
- **Live News Reader & Furigana (`LiveNewsRepository` + Room v3):** `Live RFI` (FR, including RFI Français Facile podcast audio playback) & `Live NHK` (JP) cached offline in `UserDatabase` v3 (`cached_news`), live `% known` badges, tap-to-lookup glossary, and toggleable offline Furigana annotation.
- **15-Min Level Checkpoints & JSON Progress Backup (`ProgressBackupManager`):** Mixed 20-item `DELF` / `JLPT` level checkpoints saved in `checkpoint_results` plus 1-tap JSON export/import of `spark_user.db` progress.
