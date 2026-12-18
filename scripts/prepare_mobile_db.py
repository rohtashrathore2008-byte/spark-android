#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Read-only builder: extracts and enriches SPARK content from
C:\\Users\\rohta\\.gemini\\antigravity\\scratch\\spark\\ into
app/src/main/assets/spark_content.sqlite
Never modifies any source files in scratch/spark.
"""
import json
import os
import re
import shutil
import sqlite3
import sys

SPARK_DIR = r"C:\Users\rohta\.gemini\antigravity\scratch\spark"
PROJECT_DIR = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TMP_DB = os.path.join(PROJECT_DIR, "build", "spark_content.sqlite")
OUT_DB = os.path.join(PROJECT_DIR, "app", "src", "main", "assets", "spark_content.sqlite")

sys.path.insert(0, SPARK_DIR)
import stage0  # noqa: E402
import generators  # noqa: E402
import path as spark_path  # noqa: E402


def parse_kanjidic():
    gz_path = os.path.join(SPARK_DIR, "data", "raw", "kanjidic2.xml.gz")
    meta = {}
    if not os.path.exists(gz_path):
        return meta
    with gzip.open(gz_path, "rt", encoding="utf-8") as f:
        xml = f.read()
    for ch in re.finditer(r"<character>(.*?)</character>", xml, re.S):
        body = ch.group(1)
        lit = re.search(r"<literal>(.)</literal>", body)
        if not lit:
            continue
        k = lit.group(1)
        ons = re.findall(r'<reading r_type="ja_on">([^<]+)</reading>', body)[:3]
        kuns = re.findall(r'<reading r_type="ja_kun">([^<]+)</reading>', body)[:3]
        # Only English meanings (elements without m_lang attribute)
        means = re.findall(r"<meaning>([^<]+)</meaning>", body)[:4]
        sc_m = re.search(r"<stroke_count>(\d+)</stroke_count>", body)
        strokes = int(sc_m.group(1)) if sc_m else 0
        meta[k] = (
            " · ".join(ons),
            " · ".join(kuns),
            ", ".join(means),
            strokes,
        )
    return meta


def main():
    os.makedirs(os.path.dirname(TMP_DB), exist_ok=True)
    os.makedirs(os.path.dirname(OUT_GZ), exist_ok=True)
    if os.path.exists(TMP_DB):
        os.remove(TMP_DB)

    src_db = os.path.join(SPARK_DIR, "data", "bank.sqlite")
    src = sqlite3.connect(f"file:{src_db}?mode=ro", uri=True)
    dst = sqlite3.connect(TMP_DB)

    dst.executescript(
        """
        PRAGMA journal_mode=DELETE;
        CREATE TABLE sentences(
            id INTEGER PRIMARY KEY,
            lang TEXT NOT NULL,
            text TEXT NOT NULL,
            eng TEXT NOT NULL,
            level TEXT NOT NULL,
            n_units INTEGER,
            audio_id INTEGER
        );
        CREATE TABLE vocab(
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            lang TEXT NOT NULL,
            level TEXT NOT NULL,
            word TEXT NOT NULL,
            reading TEXT NOT NULL,
            meaning TEXT NOT NULL,
            rank INTEGER NOT NULL
        );
        CREATE TABLE kanji(
            k TEXT PRIMARY KEY,
            level TEXT NOT NULL,
            on_readings TEXT NOT NULL,
            kun_readings TEXT NOT NULL,
            meanings TEXT NOT NULL,
            stroke_count INTEGER NOT NULL
        );
        CREATE TABLE kana(
            id TEXT PRIMARY KEY,
            set_id TEXT NOT NULL,
            script TEXT NOT NULL,
            set_title TEXT NOT NULL,
            ord INTEGER NOT NULL,
            ch TEXT NOT NULL,
            romaji TEXT NOT NULL,
            mnemonic TEXT NOT NULL,
            words_json TEXT NOT NULL
        );
        CREATE TABLE phonics(
            id TEXT PRIMARY KEY,
            set_id TEXT NOT NULL,
            set_title TEXT NOT NULL,
            ord INTEGER NOT NULL,
            pattern TEXT NOT NULL,
            sound_guide TEXT NOT NULL,
            examples TEXT NOT NULL
        );
        CREATE TABLE fr_verbs(
            infinitive TEXT NOT NULL,
            eng TEXT NOT NULL,
            tense TEXT NOT NULL,
            forms_json TEXT NOT NULL,
            PRIMARY KEY(infinitive, tense)
        );
        CREATE TABLE passages(
            id TEXT PRIMARY KEY,
            lang TEXT NOT NULL,
            mode TEXT NOT NULL,
            level TEXT NOT NULL,
            kind TEXT NOT NULL,
            title TEXT NOT NULL,
            lines_json TEXT NOT NULL,
            glossary_json TEXT NOT NULL,
            translation TEXT NOT NULL,
            questions_json TEXT NOT NULL
        );
        CREATE TABLE syllabus_levels(
            lang TEXT NOT NULL,
            level TEXT NOT NULL,
            exam TEXT NOT NULL,
            guided_hours TEXT NOT NULL,
            can_do_json TEXT NOT NULL,
            grammar_json TEXT NOT NULL,
            PRIMARY KEY(lang, level)
        );
        CREATE TABLE path_steps(
            lang TEXT NOT NULL,
            step_num INTEGER NOT NULL,
            step_id TEXT NOT NULL,
            chapter TEXT NOT NULL,
            kind TEXT NOT NULL,
            title TEXT NOT NULL,
            why TEXT NOT NULL,
            est_min INTEGER NOT NULL,
            tag TEXT NOT NULL,
            PRIMARY KEY(lang, step_num)
        );
        """
    )

    # 1. Sentences (446,020 rows)
    sent_rows = src.execute(
        "SELECT id, lang, text, eng, level, n_units, audio_id FROM sentences"
    ).fetchall()
    dst.executemany(
        "INSERT INTO sentences(id, lang, text, eng, level, n_units, audio_id) VALUES(?,?,?,?,?,?,?)",
        [(r[0], r[1], r[2], r[3] or "", r[4], r[5] or 0, r[6]) for r in sent_rows],
    )

    # 2. Vocab (16,131 rows)
    vocab_rows = src.execute(
        "SELECT lang, level, word, reading, meaning, rank FROM vocab"
    ).fetchall()
    dst.executemany(
        "INSERT INTO vocab(lang, level, word, reading, meaning, rank) VALUES(?,?,?,?,?,?)",
        [(r[0], r[1], r[2] or "", r[3] or "", r[4] or "", r[5] if r[5] is not None else 0) for r in vocab_rows],
    )

    # 3. Kanji enriched with KANJIDIC2 (2,230 rows)
    kmeta = parse_kanjidic()
    kanji_rows = src.execute("SELECT k, level FROM kanji").fetchall()
    dst.executemany(
        "INSERT INTO kanji(k, level, on_readings, kun_readings, meanings, stroke_count) VALUES(?,?,?,?,?,?)",
        [(k, lvl, *kmeta.get(k, ("", "", "", 0))) for k, lvl in kanji_rows],
    )

    # 4. Stage 0 Kana (92 chars across 20 sets)
    kana_rows = []
    ord_i = 0
    for s in stage0.KANA_SETS:
        words_j = json.dumps(s.get("words", []), ensure_ascii=False)
        for idx, (ch, romaji, mnemonic) in enumerate(s["chars"]):
            ord_i += 1
            kana_rows.append((
                f"{s['id']}-{idx}",
                s["id"],
                s["script"],
                s["title"],
                ord_i,
                ch,
                romaji,
                mnemonic,
                words_j,
            ))
    dst.executemany(
        "INSERT INTO kana(id, set_id, script, set_title, ord, ch, romaji, mnemonic, words_json) VALUES(?,?,?,?,?,?,?,?,?)",
        kana_rows,
    )

    # 5. Stage 0 French Phonics
    ph_rows = []
    ph_ord = 0
    for pset in stage0.FR_PHONICS:
        for idx, rule in enumerate(pset["rules"]):
            ph_ord += 1
            ph_rows.append((
                f"{pset['id']}-{idx}",
                pset["id"],
                pset["title"],
                ph_ord,
                rule[0],
                rule[1],
                rule[2],
            ))
    dst.executemany(
        "INSERT INTO phonics(id, set_id, set_title, ord, pattern, sound_guide, examples) VALUES(?,?,?,?,?,?,?)",
        ph_rows,
    )

    # 6. French Verbs
    verb_rows = []
    for inf, data in generators._FR_VERBS.items():
        eng = data.get("en", "")
        for tense, forms in data.items():
            if tense == "en":
                continue
            verb_rows.append((inf, eng, tense, json.dumps(forms, ensure_ascii=False)))
    dst.executemany(
        "INSERT INTO fr_verbs(infinitive, eng, tense, forms_json) VALUES(?,?,?,?)",
        verb_rows,
    )

    # 7. Passages (32 read & listen items)
    with open(os.path.join(SPARK_DIR, "passages.json"), encoding="utf-8") as f:
        pdata = json.load(f)
    p_rows = []
    for lang in ("fr", "jp"):
        for mode in ("read", "listen"):
            for item in pdata[lang][mode]:
                if mode == "read":
                    lines = item.get("lines", [])
                    kind = item.get("kind", "Reading")
                    glossary = item.get("glossary", {})
                else:
                    turns = item.get("turns", [])
                    lines = [f"{t['speaker']}: {t['text']}" for t in turns]
                    plays = item.get("plays", 1)
                    kind = f"2-Speaker Dialogue ({plays}-play)"
                    glossary = {}
                p_rows.append((
                    item["id"],
                    lang,
                    mode,
                    item.get("level", ""),
                    kind,
                    item.get("title", ""),
                    json.dumps(lines, ensure_ascii=False),
                    json.dumps(glossary, ensure_ascii=False),
                    item.get("translation", ""),
                    json.dumps(item.get("questions", []), ensure_ascii=False),
                ))
    dst.executemany(
        "INSERT INTO passages(id, lang, mode, level, kind, title, lines_json, glossary_json, translation, questions_json) VALUES(?,?,?,?,?,?,?,?,?,?)",
        p_rows,
    )

    # 8. Syllabus Levels
    with open(os.path.join(SPARK_DIR, "syllabus.json"), encoding="utf-8") as f:
        sdata = json.load(f)
    syl_rows = []
    for lang in ("fr", "jp"):
        for lvl in sdata[lang]["levels"]:
            syl_rows.append((
                lang,
                lvl["id"],
                lvl["exam"],
                lvl["guided_hours"],
                json.dumps(lvl.get("can_do", []), ensure_ascii=False),
                json.dumps(lvl.get("grammar", []), ensure_ascii=False),
            ))
    dst.executemany(
        "INSERT INTO syllabus_levels(lang, level, exam, guided_hours, can_do_json, grammar_json) VALUES(?,?,?,?,?,?)",
        syl_rows,
    )

    # 9. Path Steps
    empty_state = {"progress": {}, "kana_done": [], "phonics_done": [], "comp_done": []}
    step_rows = []
    for lang in ("fr", "jp"):
        for st in spark_path.build_track_path(empty_state, lang):
            step_rows.append((
                lang,
                st["step"],
                st["id"],
                st["chapter"],
                st["kind"],
                st["title"],
                st["why"],
                st["est_min"],
                st["tag"],
            ))
    dst.executemany(
        "INSERT INTO path_steps(lang, step_num, step_id, chapter, kind, title, why, est_min, tag) VALUES(?,?,?,?,?,?,?,?,?)",
        step_rows,
    )

    # Indexes
    dst.executescript(
        """
        CREATE INDEX ix_sent_lang_level ON sentences(lang, level);
        CREATE INDEX ix_vocab_lang_level ON vocab(lang, level);
        CREATE INDEX ix_vocab_lang_word ON vocab(lang, word);
        CREATE INDEX ix_kanji_level ON kanji(level);
        """
    )
    dst.commit()
    dst.execute("VACUUM")
    dst.close()
    src.close()

    os.makedirs(os.path.dirname(OUT_DB), exist_ok=True)
    shutil.copyfile(TMP_DB, OUT_DB)

    # Print verification summary
    chk = sqlite3.connect(TMP_DB)
    counts = {
        t: chk.execute(f"SELECT COUNT(*) FROM {t}").fetchone()[0]
        for t in ["sentences", "vocab", "kanji", "kana", "phonics", "fr_verbs", "passages", "syllabus_levels", "path_steps"]
    }
    chk.close()
    raw_mb = os.path.getsize(OUT_DB) / (1024 * 1024)
    print(f"Built {TMP_DB} -> {OUT_DB} ({raw_mb:.2f} MB)")
    for k, v in counts.items():
        print(f"  {k:<18} : {v}")


if __name__ == "__main__":
    main()
