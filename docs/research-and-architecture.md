# SPARK Languages (Android) — UX, Pedagogy & Architecture Research

> **Goal:** Design a non-commercial, best-in-class French (`DELF A1–B2`) & Japanese (`JLPT N5–N2`) Android app for the Pixel 4a — combining what *actually* builds adult fluency across the world's best specialist apps, with zero dark patterns or paywalls.

---

## 1. What the World's Best Specialist Apps Actually Get Right (And Why Commercial Apps Don't Combine Them)

Commercial apps split these into 5 separate \$10–\$15/mo subscriptions — or, like Duolingo, optimize for *tapping buttons to protect streaks* rather than real fluency:

| Specialist App | The Single Thing It Nails | What We Take From It |
| :--- | :--- | :--- |
| **Anki + FSRS** | **FSRS** (Free Spaced Repetition Scheduler) models real human memory decay — **20–30% fewer reviews** for the same retention vs. legacy SM-2. | Use **FSRS** as our single underlying memory engine across vocab, kanji, grammar, and spoken phrases. |
| **LingQ** | **Known-Word Tracking + Comprehensible Input:** Tracks every word you know across real reading/listening so you see *"84% readable for you"* and tap unknown words mid-story without breaking flow. | Unified word-knowledge table linked to our `446,020`-sentence `bank.sqlite` + graded/literary/news reader. |
| **WaniKani** | **Radical-Logic Kanji + Pacing:** Teaches Kanji via logical visual building blocks (`亻 person + 木 tree = 休 rest`) and caps new items per day to prevent adult burnout. | Finger-draw Kana/Kanji studio powered by KanjiVG stroke order + radical breakdowns (`N5 → N1`). |
| **Bunpro** | **Active Grammar Production:** Forces you to *produce* the particle or verb conjugation inside a real sentence rather than passive multiple choice. | Contextual cloze & conjugation production drills backed by FSRS (`A1–B2` tenses, `N5–N2` particles). |
| **Language Transfer & Natulang** | **Active Speaking & Deduction:** Breaks the "adult speaking freeze" by teaching you to *construct* sentences out loud via logical bridges before memorizing, with voice verification. | Real Language Transfer French audio companion + **Speak & Build** guided audio sessions graded live by **Azure AI Speech Phoneme Assessment**. |

**Why our non-commercial advantage is huge:** Because we don't have to lock features behind tiers or stretch out a linear path to keep a monthly subscription alive, **all 5 pillars share ONE unified database (`bank.sqlite`) and ONE FSRS knowledge graph.**

---

## 2. The Technical Secret Sauce: Live `i+1` Sentence Mining

Most apps show static hand-written examples. Because we already have **446,020 graded sentences** (`279,557 FR` + `166,463 JP`) and **16,131 ranked vocab words** locally in SQLite:
- Every time you learn or mark a word/kanji/grammar rule, its FSRS state updates in one table (`knowledge_state`).
- Whenever you practice, the app queries `bank.sqlite` for **`i+1` sentences**: real sentences where you already know *every other word* except the **1 target word or grammar point** you're drilling.
- Reading passages automatically highlight only *your* unknown words (soft teal underline) and calculate a live **Comprehension %** (e.g., *"You know 82% of this Maupassant story"*).

---

## 3. What Makes an App Genuinely *Sticky* Without Dark Patterns (For Tired Adults After Work)

| Duolingo Dark Pattern (Avoid) | What Actually Works for Adults (Build) |
| :--- | :--- |
| Fragile 1-miss-resets-to-0 streak + guilt notifications | **Consistency Heatmap** (GitHub/Oura style) + **3 flex rest days/month** — missing Tuesday never punishes you. |
| Scary "340 overdue reviews!" wall (causes quit spirals) | **Bounded 10-item Sprints (~4 min):** Never dumps a giant queue. Always ends with a calm completion card + **"Do 10 more →"** so you can practice as much as you want when in the zone, or stop proudly after 4 minutes when exhausted. |
| Fake XP, Gems, Hearts & Leaderboards | **Real Competence Proof:** Live `DELF A1–B2` & `JLPT N5–N2` readiness bars driven by actual known vocab, mastered grammar, listening hours, and timed mock-exam scores. |
| Passive multiple-choice tapping | **Progressive Active Recall:** Starts with helpful scaffolding (first letter / word bank / radical hint) and automatically graduates to **spoken production, typing, or finger-drawing** as FSRS stability rises. |
| One rigid mode regardless of energy level | **4 Clean Modes** (zero gimmicky naming): **Learn / Review** · **Listen & Speak** · **Read** · **Practice (Any Level / Any Skill)**. |

---

## 4. Clean Information Architecture (4 Tabs, Calm Editorial UX)

1. **Today** — Clean daily home: FR/JP toggle, **1 primary "Start Session (10 items)" card** (mixes due FSRS + next syllabus unit), subtle heatmap, and live **Exam Readiness** (`DELF A1` / `JLPT N5`).
2. **Practice** — Unlimited self-directed practice across **all levels (`A1–B2`, `N5–N1`)**: pick any skill (**Vocabulary**, **Grammar / Particles**, **Verb Conjugation**, **Listening**, **Speaking / Pronunciation**, **Kana & Kanji Writing**, **Mock Exam**) and do as many 10-item sets as you want.
3. **Read & Listen** — LingQ-style interactive reader + audio player: **Language Transfer French tracks** (with linked post-track drills), **32 graded dialogues**, **6 Literary Spotlights**, and **live RFI / NHK news** — every card shows *"X% known for you"*, synced audio highlight, `0.75×` slow toggle, and 1-tap lookup → FSRS.
4. **Progress** — Exam syllabus map (`Stage 0 → B2 / N2`), known-word counter, weak-phoneme report (from Azure), listening/speaking time logged, and mock exam history.
