#!/usr/bin/env python3
"""
Builds compact offline stroke-order + radical JSON (`app/src/main/assets/stroke_data.json`)
for all 92 Stage-0 Kana and 2,230 JLPT Kanji bundled in `spark_content.sqlite`.

Source: KanjiVG release r20260714 (CC BY-SA 3.0).
"""
import gzip
import json
import os
import sqlite3
import urllib.request
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DB_PATH = os.path.join(ROOT, "app", "src", "main", "assets", "spark_content.sqlite")
CACHE_GZ = os.path.join(ROOT, "build", "kanjivg.xml.gz")
OUT_JSON = os.path.join(ROOT, "app", "src", "main", "assets", "stroke_data.json")
KANJIVG_URL = "https://github.com/KanjiVG/kanjivg/releases/download/r20260714/kanjivg-20260714.xml.gz"

KVG_NS = "{http://kanjivg.tagaini.net}"

RADICAL_GLOSS = {
    "一": "one",
    "｜": "line",
    "丶": "dot",
    "ノ": "slash",
    "乙": "twist",
    "亅": "hook",
    "二": "two",
    "亠": "lid",
    "人": "person",
    "亻": "person",
    "儿": "legs",
    "入": "enter",
    "八": "eight",
    "冂": "border",
    "冖": "cover",
    "冫": "ice",
    "几": "table",
    "凵": "box",
    "刀": "sword",
    "刂": "sword",
    "力": "power",
    "勹": "wrap",
    "匕": "spoon",
    "匚": "chest",
    "十": "ten",
    "卜": "oracle",
    "卩": "seal",
    "厂": "cliff",
    "厶": "self",
    "又": "again",
    "口": "mouth",
    "囗": "enclosure",
    "土": "earth",
    "士": "scholar",
    "夂": "go",
    "夕": "evening",
    "大": "big",
    "女": "woman",
    "子": "child",
    "宀": "roof",
    "寸": "inch",
    "小": "small",
    "尢": "lame",
    "尸": "body",
    "山": "mountain",
    "川": "river",
    "巛": "river",
    "工": "craft",
    "己": "self",
    "巾": "cloth",
    "干": "dry",
    "幺": "thread",
    "广": "shelter",
    "廴": "stride",
    "廾": "hands",
    "弋": "arrow",
    "弓": "bow",
    "彑": "snout",
    "彡": "rays",
    "彳": "step",
    "心": "heart",
    "忄": "heart",
    "戈": "halberd",
    "戸": "door",
    "手": "hand",
    "扌": "hand",
    "支": "branch",
    "攵": "strike",
    "文": "writing",
    "斗": "dipper",
    "斤": "axe",
    "方": "direction",
    "日": "sun/day",
    "曰": "say",
    "月": "moon",
    "木": "tree",
    "欠": "lack",
    "止": "stop",
    "歹": "death",
    "母": "mother",
    "比": "compare",
    "毛": "hair",
    "氏": "clan",
    "水": "water",
    "氵": "water",
    "火": "fire",
    "灬": "fire",
    "父": "father",
    "牛": "cow",
    "犬": "dog",
    "犭": "beast",
    "玉": "jewel",
    "王": "king",
    "田": "field",
    "白": "white",
    "皮": "skin",
    "皿": "dish",
    "目": "eye",
    "矢": "arrow",
    "石": "stone",
    "示": "spirit",
    "礻": "altar",
    "禾": "grain",
    "穴": "hole",
    "立": "stand",
    "竹": "bamboo",
    "米": "rice",
    "糸": "thread",
    "羊": "sheep",
    "羽": "feather",
    "耳": "ear",
    "肉": "meat",
    "自": "self",
    "至": "arrive",
    "舌": "tongue",
    "舟": "boat",
    "艹": "plant",
    "虫": "insect",
    "血": "blood",
    "行": "go",
    "衣": "clothes",
    "衤": "clothes",
    "見": "see",
    "言": "words",
    "訁": "words",
    "貝": "money",
    "赤": "red",
    "走": "run",
    "足": "foot",
    "車": "car",
    "辛": "bitter",
    "辶": "road",
    "阝": "mound/town",
    "金": "metal",
    "長": "long",
    "門": "gate",
    "雨": "rain",
    "青": "blue/green",
    "音": "sound",
    "頁": "head",
    "風": "wind",
    "飛": "fly",
    "食": "food",
    "飠": "food",
    "馬": "horse",
    "高": "tall",
    "魚": "fish",
    "鳥": "bird",
    "黒": "black",
}


def download_if_needed() -> None:
    os.makedirs(os.path.dirname(CACHE_GZ), exist_ok=True)
    if os.path.exists(CACHE_GZ) and os.path.getsize(CACHE_GZ) > 500_000:
        print(f"Using cached {CACHE_GZ} ({os.path.getsize(CACHE_GZ)} bytes)")
        return
    print(f"Downloading {KANJIVG_URL} ...")
    req = urllib.request.Request(KANJIVG_URL, headers={"User-Agent": "Mozilla/5.0 SparkLang/1.0"})
    with urllib.request.urlopen(req, timeout=60) as resp:
        data = resp.read()
    tmp = CACHE_GZ + ".tmp"
    with open(tmp, "wb") as f:
        f.write(data)
    os.replace(tmp, CACHE_GZ)
    print(f"Downloaded {len(data)} bytes -> {CACHE_GZ}")


def collect_target_chars() -> set[str]:
    targets: set[str] = set()
    con = sqlite3.connect(f"file:{DB_PATH}?mode=ro", uri=True)
    try:
        for (k,) in con.execute("SELECT k FROM kanji"):
            if k:
                for ch in k:
                    targets.add(ch)
        for (s,) in con.execute("SELECT ch FROM kana"):
            if s:
                for ch in s:
                    if ch.strip():
                        targets.add(ch)
    finally:
        con.close()
    return targets


def format_radical(el: str) -> str:
    gloss = RADICAL_GLOSS.get(el)
    return f"{el} ({gloss})" if gloss else el


def build_stroke_json() -> None:
    download_if_needed()
    targets = collect_target_chars()
    wanted_ids = {f"kvg:kanji_{ord(ch):05x}": ch for ch in targets}
    print(f"Collected {len(targets)} unique target characters from spark_content.sqlite")

    chars_out: dict[str, dict] = {}
    with gzip.open(CACHE_GZ, "rb") as gz:
        for event, elem in ET.iterparse(gz, events=("end",)):
            if elem.tag != "kanji":
                continue
            kid = elem.attrib.get("id", "")
            ch = wanted_ids.get(kid)
            if ch is not None:
                strokes: list[str] = []
                radicals: list[str] = []
                seen_r: set[str] = set()
                for child in elem.iter():
                    if child.tag == "path":
                        d = (child.attrib.get("d") or "").strip()
                        if d:
                            strokes.append(d)
                    elif child.tag == "g":
                        el = child.attrib.get(f"{KVG_NS}element") or child.attrib.get("element")
                        if el and el != ch and el not in seen_r:
                            seen_r.add(el)
                            radicals.append(format_radical(el))
                            if len(radicals) >= 4:
                                pass
                if strokes:
                    chars_out[ch] = {
                        "s": strokes,
                        "r": radicals[:4],
                    }
            elem.clear()

    os.makedirs(os.path.dirname(OUT_JSON), exist_ok=True)
    payload = {"chars": chars_out}
    with open(OUT_JSON, "w", encoding="utf-8") as f:
        json.dump(payload, f, ensure_ascii=False, separators=(",", ":"))

    size = os.path.getsize(OUT_JSON)
    print(f"Wrote {OUT_JSON}: {len(chars_out)} characters, {size} bytes ({size / (1024 * 1024):.2f} MiB)")
    assert len(chars_out) > 2200, f"Expected > 2200 chars, got {len(chars_out)}"
    assert size < 5_000_000, f"Expected < 5,000,000 bytes, got {size}"


if __name__ == "__main__":
    build_stroke_json()
