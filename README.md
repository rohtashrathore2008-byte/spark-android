# SPARK Languages (`app.spark.lang`)

Offline-first French (`DELF A1–B2`) and Japanese (`JLPT N5–N2`) practice app for Android, built with Kotlin, Jetpack Compose, Hilt, Room, DataStore, and an FSRS-4.5 spaced repetition scheduler.

## Bundled Offline Content

Packaged in [`app/src/main/assets/spark_content.sqlite`](app/src/main/assets/spark_content.sqlite) (`49.29 MiB`, unpacked atomically into `noBackupFilesDir/spark_content_v3.sqlite` on first launch):

- `446,020` graded sentences (`279,557` French `A1–B2` + `166,463` Japanese `N5–N2`)
- `16,131` vocab entries (`FR A1–B2` + `JP N5–N1`)
- `2,230` JLPT Kanji (`N5–N1`) with ON/KUN readings, meanings, and stroke counts
- `92` Stage 0 Kana (Hiragana + Katakana) & `10` French phonics rules
- `75` French verb conjugation tables (`15` verbs × `5` tenses)
- `68` zero-assumption 5-step **Guided Lessons** (`34 FR` Stage 0 + `DELF A1–B2` · `34 JP` Stage 0 + `JLPT N5–N2`) with build-time validation
- `40` **Language Transfer French** audio tracks with offline caching, floating mini-player, Now Playing sheet, timestamp resume, and linked construction drills
- `2,322` **KanjiVG Stroke Order & Radical Specs** (`app/src/main/assets/stroke_data.json`) for interactive Hiragana, Katakana, and JLPT N5–N1 handwriting practice
- **Voice Speaking Coach** (`SpeechRecognizer` + optional Azure F0 REST phoneme scoring), **Live RFI & NHK News Reader** (with JP Furigana toggle), **15-min Level Checkpoints**, and **JSON Progress Backup/Restore**
- `32` graded passages & 2-speaker dialogues, `8` DELF/JLPT syllabus specs, and `100` ordered learning path steps

## Project Structure

- **`:core:domain`** — Pure Kotlin/JVM domain models, FSRS-4.5 scheduler, FR/JP answer normalization, unbiased option shuffling, and comprehension scoring.
- **`:app`** — Single-activity Jetpack Compose app (`Today`, `Practice`, `Read`, `Progress`), Room persistence (`UserDatabase`), DataStore preferences (`AppPrefsRepository`), Tatoeba MP3 + `0.75×` playback + Android TTS (`SpeechPlayer`), OLED & Book Paper themes, and Lawnchair home widget (`SparkWidgetProvider`).
- **`scripts/prepare_mobile_db.py`** — Offline SQLite asset builder.
- **`docs/`** — Architecture notes and UI sketches.

## Build & Install

Make sure `sdk.dir` is set in `local.properties` (or `ANDROID_HOME` is configured) and run with JDK 21:

```bash
./gradlew :core:domain:test testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On Windows, you can also run `install-spark.cmd` after building to install `app-debug.apk` and whitelist `app.spark.lang` from Doze.
