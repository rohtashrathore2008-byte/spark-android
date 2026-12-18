# -*- coding: utf-8 -*-
"""
Milestone 2A Zero-Assumption Curriculum for SPARK Languages Android.

Guarantees:
1. Every word/token in every Build, Dialogue turn, and Checkout prompt of unit N
   is strictly taught in unit N's Bricks sheet or an earlier unit (ord < N).
2. `validate_zero_assumptions()` fails the build with an exact unit + token error
   if any untaught word leaks into any lesson or drill.
3. Maps all 40 official Language Transfer French tracks (from lt_french_manifest.json)
   to core deductions, linked guided units, and active construction drills.
"""
import json
import os
import re
import unicodedata

PUNCT_RE = re.compile(r"^[.,!?;:«»\"'()\[\]—–\-、。！？「」『』・…\s]+|[.,!?;:«»\"'()\[\]—–\-、。！？「」『』・…\s]+$")


def norm_token(tok: str) -> str:
    s = (tok or "").strip().replace("’", "'").replace("‘", "'")
    s = PUNCT_RE.sub("", s).strip().lower()
    return s


def brk(display, reading, meaning, literal="", audio="", category="vocab", extra_tokens=None):
    tokens = []
    # Include both the main display and any space-separated parts or extra inflections explicitly listed
    raw_candidates = [display]
    if extra_tokens:
        raw_candidates.extend(extra_tokens)
    for cand in raw_candidates:
        n = norm_token(cand)
        if n and n not in tokens:
            tokens.append(n)
    return {
        "display": display,
        "reading": reading,
        "meaning": meaning,
        "literal": literal,
        "audioText": audio or display,
        "category": category,
        "tokens": tokens,
    }


def bld(kind, prompt_en, target, tokens, distractors=None, accepted=None, hint="", explanation="", gloss=None):
    return {
        "kind": kind,  # "tiles" or "text"
        "promptEn": prompt_en,
        "target": target,
        "tokens": list(tokens),
        "distractors": list(distractors or []),
        "accepted": list(accepted or [target]),
        "hint": hint,
        "explanation": explanation,
        "gloss": dict(gloss or {}),
    }


def turn(speaker, text, tokens, eng):
    return {
        "speaker": speaker,
        "text": text,
        "tokens": list(tokens),
        "eng": eng,
    }


def qst(prompt, options, correct_idx, explanation):
    return {
        "prompt": prompt,
        "options": list(options),
        "correctIndex": correct_idx,
        "explanation": explanation,
    }


# ==============================================================================
# 16 FRENCH GUIDED UNITS (Stage 0 + Complete DELF A1)
# ==============================================================================

FR_UNITS = [
    {
        "id": "fr-s0-1",
        "lang": "fr",
        "level": "Stage0",
        "ord": 1,
        "chapter": "Stage 0 · Sound & Cognate Decoder",
        "title": "Silent Endings & Instant Cognates",
        "subtitle": "Stop guessing silent final letters and unlock 150+ English-French cognates immediately.",
        "estMin": 6,
        "ltTracks": [1, 2],
        "bricks": [
            brk("Paris", "pah-ree", "Paris", "final -s silent", "Paris", "vocab"),
            brk("petit", "puh-tee / puh-teet", "small (m/f)", "final -t silent in petit, spoken in petite", "petit", "vocab", ["petit", "petite"]),
            brk("grand", "grahn", "big / tall (masc.)", "final -d silent", "grand", "vocab"),
            brk("table", "tah-bluh", "table", "spoken ending is the consonant before -e", "table", "vocab"),
            brk("important", "an-por-tahn", "important", "-t silent; -an- nasal", "important", "vocab"),
            brk("possible", "po-see-bluh", "possible", "identical spelling & meaning", "possible", "vocab"),
            brk("normal", "nor-mal", "normal", "C-R-F-L CareFul: final -l IS pronounced!", "normal", "vocab"),
            brk("attention", "ah-tahn-syon", "attention / careful", "-tion -> 'syon' (never '-shun')", "attention", "vocab"),
            brk("c'est", "seh", "it is / that is", "ce + est", "c'est", "grammar", ["c'est", "est"]),
            brk("à", "ah", "in / at / to", "à Paris", "à Paris", "grammar"),
            brk("très", "treh", "very", "final -s silent", "très", "vocab"),
        ],
        "blueprint": {
            "headline": "Language Transfer Rule #1 & #2: Silence & Shared DNA",
            "bullets": [
                "At the end of a French word, -s, -t, -d, -x, -p, -z, and -e are usually SILENT (petit -> puh-tee, grand -> grahn).",
                "CaReFuL Exception: final C, R, F, L are usually PRONOUNCED (normal -> nor-mal, hôtel -> oh-tel).",
                "Cognate Goldmine (LT Track 1–2): English words ending in -tion, -able, -ible, -al are almost all French words too — just drop the English '-shun' for '-syon' (attention) and keep silent endings off the mic.",
            ],
            "contrasts": [
                {"left": "petit", "right": "petite", "note": "Adding -e makes the silent -t wake up: puh-tee vs puh-teet", "audioText": "petit, petite"},
                {"left": "grand", "right": "normal", "note": "Final -d is silent (grand); final -l is CaReFuL (normal)", "audioText": "grand, normal"},
            ],
        },
        "builds": [
            bld("tiles", "It's very small.", "C'est très petit", ["C'est", "très", "petit"], ["grand", "normal"], ["C'est très petit"], "final -t in petit is silent", "C'est (it is) + très (very) + petit (small).", {"C'est": "seh · it is", "très": "treh · very", "petit": "puh-tee · small"}),
            bld("tiles", "It's possible.", "C'est possible", ["C'est", "possible"], ["petit", "table"], ["C'est possible"], "cognate -ible works directly", "C'est possible uses the exact English cognate with French pronunciation.", {"C'est": "seh · it is", "possible": "po-see-bluh · possible"}),
            bld("tiles", "It's very important.", "C'est très important", ["C'est", "très", "important"], ["normal", "petit"], ["C'est très important"], "keep final -t silent on important", "C'est très important — nasal 'in/im' + 'an' + silent 't'.", {"C'est": "seh · it is", "très": "treh · very", "important": "an-por-tahn · important"}),
            bld("text", "Type in French: 'It's normal'", "C'est normal", ["C'est", "normal"], [], ["C'est normal", "c est normal"], "CaReFuL: final -l is spoken", "C'est normal — final -l is one of C-R-F-L.", {"C'est": "seh · it is", "normal": "nor-mal · normal"}),
            bld("text", "Type in French: 'Paris is big'", "Paris est grand", ["Paris", "est", "grand"], [], ["Paris est grand"], "Paris + est + grand (final -d silent)", "Paris est grand (pah-ree eh grahn).", {"Paris": "pah-ree · Paris", "est": "eh · is", "grand": "grahn · big"}),
        ],
        "dialogue": {
            "title": "First Sound Check in Paris",
            "plays": 2,
            "turns": [
                turn("Marc", "Attention, table très petite.", ["Attention", "table", "très", "petit"], "Careful, very small table."),
                turn("Claire", "C'est normal à Paris ! C'est très grand ?", ["C'est", "normal", "à", "Paris", "C'est", "très", "grand"], "That's normal in Paris! Is it very big?"),
                turn("Marc", "C'est possible.", ["C'est", "possible"], "It's possible."),
            ],
            "questions": [
                qst("Why does Claire say 'C'est normal à Paris'?", ["Because the table is small", "Because Paris is very expensive", "Because the train is late"], 0, "Marc says the table is small ('petite'), and Claire replies it's normal in Paris."),
                qst("Does Marc think it is still possible?", ["No, it's impossible", "Yes, 'c'est possible'", "He doesn't answer"], 1, "Marc finishes with 'c'est possible'."),
            ],
        },
        "checkout": {
            "scenario": "Sound out and build a quick remark about a Parisian cafe table.",
            "promptEn": "Say: 'It's small, it's normal in Paris.'",
            "tokens": ["C'est", "petit", "c'est", "normal", "Paris"],
            "distractors": ["grand", "attention"],
            "accepted": ["C'est petit, c'est normal à Paris", "C'est petit c'est normal Paris", "C'est petit, c'est normal Paris"],
            "sample": "C'est petit, c'est normal Paris",
            "hint": "Combine C'est + petit + c'est + normal + Paris",
            "gloss": {"C'est": "seh · it is", "petit": "puh-tee · small", "normal": "nor-mal · normal", "Paris": "pah-ree · Paris"},
        },
    },
    {
        "id": "fr-s0-2",
        "lang": "fr",
        "level": "Stage0",
        "ord": 2,
        "chapter": "Stage 0 · Sound & Cognate Decoder",
        "title": "Vowel Combos & Nasal Sounds",
        "subtitle": "Hear eau, ou, oi, u, and nasal vowels clearly — then unlock polite greetings.",
        "estMin": 6,
        "ltTracks": [3, 4],
        "bricks": [
            brk("bonjour", "bon-zhoor", "hello / good day", "bon (good) + jour (day); -ou- = 'oo'", "bonjour", "vocab"),
            brk("bonsoir", "bon-swar", "good evening", "oi = 'wa', final -r spoken (CaReFuL)", "bonsoir", "vocab"),
            brk("merci", "mehr-see", "thank you", "spoken clearly with c = 's'", "merci", "vocab"),
            brk("beaucoup", "boh-koo", "a lot / very much", "eau = 'oh', ou = 'oo', final -p silent!", "beaucoup", "vocab"),
            brk("l'eau", "loh", "water (the water)", "eau = 'oh'", "l'eau", "vocab", ["l'eau", "eau"]),
            brk("chaud", "shoh", "hot / warm", "ch = 'sh', au = 'oh', -d silent", "chaud", "vocab"),
            brk("oui", "wee", "yes", "ou + i glides into 'wee'", "oui", "vocab"),
            brk("non", "nohn", "no", "nasal 'on' (air through nose, no hard n)", "non", "vocab"),
            brk("bon", "bohn", "good (masc.)", "nasal 'on'", "bon", "vocab"),
            brk("au revoir", "oh ruh-vwar", "goodbye", "au = 'oh', oi = 'wa'", "au revoir", "vocab"),
        ],
        "blueprint": {
            "headline": "5 Spelling Rules That Decode 80% of Written French",
            "bullets": [
                "eau / au ALWAYS sounds like 'OH' (l'eau = loh, chaud = shoh, beaucoup = boh-koo).",
                "ou ALWAYS sounds like 'OO' with tight lips (bonjour = bon-zhoor), while oi ALWAYS sounds like 'WA' (bonsoir = bon-swar, au revoir = oh ruh-vwar).",
                "Vowels before -n / -m at syllable end (bon, non) become nasal: drop the tongue tip so the air hums through your nose instead of tapping 'n'.",
            ],
            "contrasts": [
                {"left": "bonjour", "right": "bonsoir", "note": "ou ('oo') in jour vs oi ('wa') in soir", "audioText": "bonjour, bonsoir"},
                {"left": "beau", "right": "beaucoup", "note": "eau = 'oh'; final -p in beaucoup stays silent", "audioText": "beau, beaucoup"},
            ],
        },
        "builds": [
            bld("tiles", "Hello, thank you very much.", "Bonjour, merci beaucoup", ["Bonjour", "merci", "beaucoup"], ["non", "chaud"], ["Bonjour merci beaucoup", "Bonjour, merci beaucoup"], "merci + beaucoup", "Beaucoup = boh-koo ('eau' = oh, 'ou' = oo, silent 'p').", {"Bonjour": "bon-zhoor · hello", "merci": "mehr-see · thank you", "beaucoup": "boh-koo · very much"}),
            bld("tiles", "Yes, the water is hot.", "Oui, l'eau est chaud", ["Oui", "l'eau", "est", "chaud"], ["non", "bon"], ["Oui l'eau est chaud", "Oui, l'eau est chaud"], "use bricks l'eau + est + chaud", "l'eau ('oh') + est + chaud ('shoh').", {"Oui": "wee · yes", "l'eau": "loh · the water", "est": "eh · is", "chaud": "shoh · hot"}),
            bld("tiles", "Good evening, it is very good.", "Bonsoir, c'est très bon", ["Bonsoir", "c'est", "très", "bon"], ["non", "petit"], ["Bonsoir bon c'est très bon", "Bonsoir, c'est très bon"], "bonsoir ends in 'swar'", "Bonsoir (good evening) + c'est très bon (it is very good).", {"Bonsoir": "bon-swar · good evening", "c'est": "seh · it is", "très": "treh · very", "bon": "bohn · good"}),
            bld("text", "Type in French: 'Thank you, goodbye'", "Merci, au revoir", ["Merci", "au revoir"], [], ["Merci au revoir", "Merci, au revoir"], "au = oh, oi = wa", "Merci, au revoir!", {"Merci": "mehr-see · thanks", "au revoir": "oh ruh-vwar · goodbye"}),
            bld("text", "Type in French: 'No, thank you'", "Non, merci", ["Non", "merci"], [], ["Non merci", "Non, merci"], "nasal 'on' in non", "Non, merci.", {"Non": "nohn · no", "merci": "mehr-see · thanks"}),
        ],
        "dialogue": {
            "title": "Evening Greeting",
            "plays": 2,
            "turns": [
                turn("Serveur", "Bonsoir ! L'eau est très chaud ?", ["Bonsoir", "L'eau", "est", "très", "chaud"], "Good evening! Is the water very hot?"),
                turn("Vous", "Oui, c'est très bon. Merci beaucoup, au revoir !", ["Oui", "c'est", "très", "bon", "Merci", "beaucoup", "au revoir"], "Yes, it's very good. Thank you very much, goodbye!"),
            ],
            "questions": [
                qst("What does 'L'eau est très chaud' ask about?", ["The water temperature", "The price of coffee", "The table size"], 0, "l'eau = water, chaud = hot."),
                qst("How does the guest feel about it?", ["Says no thanks", "Says it's very good and thanks them", "Says it's too small"], 1, "'Oui, c'est très bon. Merci beaucoup.'"),
            ],
        },
        "checkout": {
            "scenario": "Greet politely in the evening and thank someone warmly.",
            "promptEn": "Say: 'Good evening, thank you very much, goodbye.'",
            "tokens": ["Bonsoir", "merci", "beaucoup", "au revoir"],
            "distractors": ["non", "chaud"],
            "accepted": ["Bonsoir, merci beaucoup, au revoir", "Bonsoir merci beaucoup au revoir"],
            "sample": "Bonsoir, merci beaucoup, au revoir",
            "hint": "Bonsoir + merci + beaucoup + au revoir",
            "gloss": {"Bonsoir": "bon-swar · good evening", "merci": "mehr-see · thanks", "beaucoup": "boh-koo · very much", "au revoir": "oh ruh-vwar · goodbye"},
        },
    },
    {
        "id": "fr-a1-1",
        "lang": "fr",
        "level": "A1",
        "ord": 3,
        "chapter": "Chapter 1 · First Café & Articles",
        "title": "Polite Requests (`Je voudrais`) & `un / une`",
        "subtitle": "Order anything politely at a French café with zero memorization overload.",
        "estMin": 7,
        "ltTracks": [5, 6],
        "bricks": [
            brk("je", "zhuh", "I", "pronoun", "je", "grammar"),
            brk("voudrais", "voo-dreh", "would like", "je voudrais = I would like", "je voudrais", "grammar"),
            brk("s'il vous plaît", "seel voo pleh", "please (polite)", "lit. 'if it pleases you'", "s'il vous plaît", "vocab"),
            brk("un", "uhn", "a / one (masculine)", "e.g. un café", "un café", "grammar"),
            brk("une", "ewn", "a / one (feminine)", "rounded -u-, spoken -n-", "une table", "grammar"),
            brk("café", "ka-feh", "coffee (masc.)", "un café", "un café", "vocab"),
            brk("thé", "teh", "tea (masc.)", "un thé", "un thé", "vocab"),
            brk("croissant", "krwa-sahn", "croissant (masc.)", "oi = 'wa', final -t silent", "un croissant", "vocab"),
            brk("et", "eh", "and", "final -t ALWAYS silent in et!", "et", "grammar"),
            brk("ou", "oo", "or", "sounds identical to où (where)", "ou", "grammar"),
        ],
        "blueprint": {
            "headline": "Why Every French Noun Carries `un` or `une`",
            "bullets": [
                "In French, nouns are either masculine (un) or feminine (une). Learn the article WITH the noun as one package: `un café`, `une table`.",
                "`Je voudrais...` ('I would like...') is the #1 DELF A1 survival frame — add `s'il vous plaît` at the end and you immediately sound polite and natural.",
                "Never pronounce the `-t` in `et` (and) — it sounds like `'eh'`, never `'et'`.",
            ],
            "contrasts": [
                {"left": "un café", "right": "une table", "note": "nasal 'uhn' (masc.) vs crisp rounded 'ewn' (fem.)", "audioText": "un café, une table"},
                {"left": "un thé", "right": "et un croissant", "note": "'et' sounds like 'eh' — silent t!", "audioText": "un thé et un croissant"},
            ],
        },
        "builds": [
            bld("tiles", "I would like a coffee, please.", "Je voudrais un café, s'il vous plaît", ["Je", "voudrais", "un", "café", "s'il vous plaît"], ["une", "thé"], ["Je voudrais un café, s'il vous plaît", "Je voudrais un café s'il vous plaît"], "café is masculine -> un café", "Je voudrais un café, s'il vous plaît.", {"Je": "zhuh · I", "voudrais": "voo-dreh · would like", "un": "uhn · a (m)", "café": "ka-feh · coffee", "s'il vous plaît": "seel voo pleh · please"}),
            bld("tiles", "I would like a small table, please.", "Je voudrais une petite table, s'il vous plaît", ["Je", "voudrais", "une", "petit", "table", "s'il vous plaît"], ["un", "café"], ["Je voudrais une petit table s'il vous plaît", "Je voudrais une petite table s'il vous plaît", "Je voudrais une petit table, s'il vous plaît"], "table is feminine -> une", "une (fem.) + table.", {"une": "ewn · a (f)", "table": "tah-bluh · table"}),
            bld("tiles", "A tea and a croissant, please.", "Un thé et un croissant, s'il vous plaît", ["un", "thé", "et", "un", "croissant", "s'il vous plaît"], ["ou", "une"], ["Un thé et un croissant s'il vous plaît", "Un thé et un croissant, s'il vous plaît"], "et = and (silent t)", "un thé et un croissant, s'il vous plaît.", {"thé": "teh · tea", "et": "eh · and", "croissant": "krwa-sahn · croissant"}),
            bld("text", "Type in French: 'A coffee or a tea?'", "Un café ou un thé ?", ["un", "café", "ou", "un", "thé"], [], ["Un café ou un thé", "Un café ou un thé ?"], "ou = or", "Un café ou un thé ?", {"ou": "oo · or"}),
            bld("text", "Type in French: 'Yes, thank you. A croissant, please.'", "Oui, merci. Un croissant, s'il vous plaît", ["Oui", "merci", "un", "croissant", "s'il vous plaît"], [], ["Oui merci un croissant s'il vous plaît", "Oui, merci. Un croissant, s'il vous plaît"], "Use Oui + merci + un croissant + s'il vous plaît", "Polite affirmative café order.", {}),
        ],
        "dialogue": {
            "title": "Morning Counter",
            "plays": 2,
            "turns": [
                turn("Serveur", "Bonjour ! Un café ou un thé ?", ["Bonjour", "un", "café", "ou", "un", "thé"], "Hello! A coffee or a tea?"),
                turn("Client", "Bonjour ! Je voudrais un thé et un croissant, s'il vous plaît.", ["Bonjour", "Je", "voudrais", "un", "thé", "et", "un", "croissant", "s'il vous plaît"], "Hello! I'd like a tea and a croissant, please."),
                turn("Serveur", "Oui, merci !", ["Oui", "merci"], "Yes, thank you!"),
            ],
            "questions": [
                qst("What does the customer order?", ["Only a coffee", "A tea and a croissant", "Tea and hot water"], 1, "Client says: 'Je voudrais un thé et un croissant, s'il vous plaît.'"),
                qst("Did the customer say 'please' politely?", ["Yes, s'il vous plaît", "No", "They asked for the bill"], 0, "Ended with 's'il vous plaît'."),
            ],
        },
        "checkout": {
            "scenario": "You walk up to a Parisian café counter in the morning.",
            "promptEn": "Greet them and order a coffee and a croissant politely.",
            "tokens": ["Bonjour", "Je", "voudrais", "un", "café", "et", "un", "croissant", "s'il vous plaît"],
            "distractors": ["thé", "ou"],
            "accepted": ["Bonjour je voudrais un café et un croissant s'il vous plaît", "Bonjour, je voudrais un café et un croissant, s'il vous plaît"],
            "sample": "Bonjour, je voudrais un café et un croissant, s'il vous plaît.",
            "hint": "Bonjour, je voudrais + un café + et + un croissant + s'il vous plaît",
            "gloss": {"Je": "I", "voudrais": "would like", "croissant": "croissant", "s'il vous plaît": "please"},
        },
    },
    {
        "id": "fr-a1-2",
        "lang": "fr",
        "level": "A1",
        "ord": 4,
        "chapter": "Chapter 1 · First Café & Articles",
        "title": "Definite Articles (`le, la, les`) & Everyday Things",
        "subtitle": "Talk about 'the' specific thing vs 'a' thing, and make nouns plural.",
        "estMin": 7,
        "ltTracks": [7, 8],
        "bricks": [
            brk("le", "luh", "the (masculine)", "le café", "le", "grammar"),
            brk("la", "lah", "the (feminine)", "la table", "la", "grammar"),
            brk("les", "leh", "the (plural, m/f)", "final -s silent before consonants!", "les", "grammar"),
            brk("des", "deh", "some / plural 'a'", "plural of un / une", "des", "grammar"),
            brk("pain", "pan", "bread (masc.)", "le pain", "le pain", "vocab"),
            brk("addition", "ah-dee-syon", "the check / bill (fem.)", "l'addition (-tion -> syon)", "l'addition", "vocab", ["addition", "l'addition"]),
            brk("livre", "lee-vruh", "book (masc.)", "le livre", "le livre", "vocab"),
            brk("menu", "muh-new", "menu (masc.)", "le menu", "le menu", "vocab"),
            brk("gare", "gar", "train station (fem.)", "la gare", "la gare", "vocab"),
            brk("croissants", "krwa-sahn", "croissants (plural)", "same sound as singular!", "les croissants", "vocab"),
        ],
        "blueprint": {
            "headline": "`un / une / des` (Any) vs `le / la / l' / les` (The Specific One)",
            "bullets": [
                "`le` (masc.), `la` (fem.), `l'` (before a vowel/h like `l'eau`, `l'addition`), and `les` (all plurals).",
                "`des` is the plural of `un / une` — English drops it ('I want croissants'), French NEVER skips it (`Je voudrais des croissants`).",
                "Listening secret: `les croissants` has a silent `-s`, so you hear `les` (`leh`) vs `le` (`luh`) to know if something is plural!",
            ],
            "contrasts": [
                {"left": "le croissant", "right": "les croissants", "note": "'croissant' sounds identical; listen for 'le' (luh) vs 'les' (leh)!", "audioText": "le croissant, les croissants"},
                {"left": "un pain", "right": "l'addition", "note": "la addition contracts -> l'addition", "audioText": "un pain, l'addition"},
            ],
        },
        "builds": [
            bld("tiles", "The bill, please.", "L'addition, s'il vous plaît", ["l'addition", "s'il vous plaît"], ["le", "menu"], ["L'addition, s'il vous plaît", "L'addition s'il vous plaît"], "la + addition -> l'addition", "L'addition, s'il vous plaît!", {"l'addition": "lah-dee-syon · the bill"}),
            bld("tiles", "I would like the menu, please.", "Je voudrais le menu, s'il vous plaît", ["Je", "voudrais", "le", "menu", "s'il vous plaît"], ["la", "les"], ["Je voudrais le menu s'il vous plaît", "Je voudrais le menu, s'il vous plaît"], "menu is masculine -> le menu", "Je voudrais le menu, s'il vous plaît.", {"menu": "muh-new · menu"}),
            bld("tiles", "The bread and the croissants, please.", "Des croissants et le pain, s'il vous plaît", ["des", "croissants", "et", "le", "pain", "s'il vous plaît"], ["les", "un"], ["Des croissants et le pain s'il vous plaît", "Des croissants et le pain, s'il vous plaît"], "des = plural some", "des croissants (some croissants).", {"des": "deh · some (plural)", "pain": "pan · bread"}),
            bld("text", "Type in French: 'The train station is normal'", "La gare est normal", ["la", "gare", "est", "normal"], [], ["La gare est normal", "La gare est normale"], "gare is feminine -> la gare", "La gare est normale.", {"gare": "gar · train station"}),
            bld("text", "Type in French: 'The book is very small'", "Le livre est très petit", ["le", "livre", "est", "très", "petit"], [], ["Le livre est très petit"], "livre is masculine -> le livre", "Le livre est très petit.", {"livre": "lee-vruh · book"}),
        ],
        "dialogue": {
            "title": "At the Bakery Counter",
            "plays": 2,
            "turns": [
                turn("Boulanger", "Bonjour ! Le menu ou le pain ?", ["Bonjour", "le", "menu", "ou", "le", "pain"], "Hello! The menu or the bread?"),
                turn("Client", "Je voudrais des croissants et le pain, s'il vous plaît. Et l'addition.", ["Je", "voudrais", "des", "croissants", "et", "le", "pain", "s'il vous plaît", "Et", "l'addition"], "I would like some croissants and the bread, please. And the bill."),
            ],
            "questions": [
                qst("What did the customer ask for besides croissants?", ["Tea and coffee", "Bread and the bill", "A book"], 1, "le pain (bread) and l'addition (the bill)."),
                qst("Which article means plural 'some' here?", ["le", "des", "la"], 1, "des croissants = some croissants."),
            ],
        },
        "checkout": {
            "scenario": "Ask a waiter for the menu and the bill.",
            "promptEn": "Say: 'I would like the menu and the bill, please.'",
            "tokens": ["Je", "voudrais", "le", "menu", "et", "l'addition", "s'il vous plaît"],
            "distractors": ["la", "gare"],
            "accepted": ["Je voudrais le menu et l'addition s'il vous plaît", "Je voudrais le menu et l'addition, s'il vous plaît"],
            "sample": "Je voudrais le menu et l'addition, s'il vous plaît.",
            "hint": "Je voudrais + le menu + et + l'addition + s'il vous plaît",
            "gloss": {"menu": "menu", "l'addition": "the bill"},
        },
    },
    {
        "id": "fr-a1-3",
        "lang": "fr",
        "level": "A1",
        "ord": 5,
        "chapter": "Chapter 1 · First Café & Articles",
        "title": "Numbers 1–20, Euros & `C'est combien ?`",
        "subtitle": "Ask how much things cost and decode prices at shops and stations.",
        "estMin": 7,
        "ltTracks": [9, 10],
        "bricks": [
            brk("combien", "kohn-byan", "how much / how many", "C'est combien ?", "combien", "vocab"),
            brk("ça coûte", "sah koot", "it costs / that costs", "ça (that) + coûte (costs)", "ça coûte", "vocab", ["ça", "coûte", "ça coûte"]),
            brk("euro", "uh-roh", "euro", "silent -s on euros", "euro", "vocab", ["euro", "euros"]),
            brk("deux", "duh", "two", "eu rounded, silent x", "deux", "vocab"),
            brk("trois", "trwa", "three", "oi = wa, silent s", "trois", "vocab"),
            brk("quatre", "ka-truh", "four", "qu = k", "quatre", "vocab"),
            brk("cinq", "sank", "five", "final -q pronounced!", "cinq", "vocab"),
            brk("dix", "dees", "ten", "dix euros (deez uh-roh)", "dix", "vocab"),
            brk("vingt", "van", "twenty", "silent -gt!", "vingt", "vocab"),
            brk("par carte", "par kart", "by card", "paying by card", "par carte", "vocab", ["par", "carte", "par carte"]),
            brk("en espèces", "ahn es-pes", "in cash", "coins/notes", "en espèces", "vocab"),
        ],
        "blueprint": {
            "headline": "DELF A1 Listening Bread & Butter: Prices",
            "bullets": [
                "`C'est combien ?` literally means `'It is how much?'` — works in any shop, café, or ticket counter.",
                "Liaison in prices: `deux euros` sounds like `duhz-uh-roh`; `dix euros` sounds like `deez-uh-roh`.",
                "`vingt` (20) ends in `-gt`, BOTH letters silent (`van`).",
            ],
            "contrasts": [
                {"left": "deux", "right": "deux euros", "note": "Silent -x wakes up as 'z' before a vowel (liaison)", "audioText": "deux, deux euros"},
                {"left": "par carte", "right": "en espèces", "note": "card vs cash at checkout", "audioText": "par carte, en espèces"},
            ],
        },
        "builds": [
            bld("tiles", "How much is the coffee?", "Le café, c'est combien ?", ["le", "café", "c'est", "combien"], ["ça coûte", "euros"], ["Le café c'est combien", "Le café, c'est combien ?", "C'est combien le café"], "c'est combien = how much is it", "Le café, c'est combien ?", {"combien": "kohn-byan · how much"}),
            bld("tiles", "It costs three euros.", "Ça coûte trois euros", ["ça", "coûte", "trois", "euros"], ["deux", "dix"], ["Ça coûte trois euros"], "ça coûte + number + euros", "Ça coûte trois euros.", {"ça": "that", "coûte": "costs", "trois": "trwa · 3", "euros": "uh-roh · euros"}),
            bld("tiles", "I would like two croissants and one tea.", "Je voudrais deux croissants et un thé", ["Je", "voudrais", "deux", "croissants", "et", "un", "thé"], ["trois", "une"], ["Je voudrais deux croissants et un thé"], "deux + plural croissants", "Je voudrais deux croissants et un thé.", {"deux": "duh · 2"}),
            bld("text", "Type in French: 'It's ten euros, by card please'", "C'est dix euros, par carte s'il vous plaît", ["C'est", "dix", "euros", "par carte", "s'il vous plaît"], [], ["C'est dix euros par carte s'il vous plaît", "C'est dix euros, par carte, s'il vous plaît"], "dix euros + par carte", "C'est dix euros, par carte s'il vous plaît.", {"dix": "dees · 10", "par carte": "by card"}),
            bld("text", "Type in French: 'Five or twenty euros?'", "Cinq ou vingt euros ?", ["cinq", "ou", "vingt", "euros"], [], ["Cinq ou vingt euros", "Cinq ou vingt euros ?"], "5 = cinq, 20 = vingt", "Cinq ou vingt euros ?", {"cinq": "5", "vingt": "20"}),
        ],
        "dialogue": {
            "title": "Bakery Total",
            "plays": 2,
            "turns": [
                turn("Client", "Bonjour ! Les deux croissants, c'est combien ?", ["Bonjour", "les", "deux", "croissants", "c'est", "combien"], "Hello! How much are the two croissants?"),
                turn("Boulanger", "Ça coûte quatre euros. Par carte ou en espèces ?", ["ça", "coûte", "quatre", "euros", "par carte", "ou", "en espèces"], "That costs four euros. By card or cash?"),
                turn("Client", "Par carte, s'il vous plaît. Merci beaucoup !", ["par carte", "s'il vous plaît", "Merci", "beaucoup"], "By card, please. Thank you very much!"),
            ],
            "questions": [
                qst("How much do the two croissants cost?", ["3 euros", "4 euros", "10 euros"], 1, "Boulanger says: 'Ça coûte quatre euros.'"),
                qst("How does the customer pay?", ["By card (par carte)", "In cash (en espèces)", "They don't pay"], 0, "Client replies: 'Par carte, s'il vous plaît.'"),
            ],
        },
        "checkout": {
            "scenario": "Check the price of the menu and ask to pay in cash.",
            "promptEn": "Say: 'How much is the menu? Five euros? In cash, please.'",
            "tokens": ["le", "menu", "c'est", "combien", "cinq", "euros", "en espèces", "s'il vous plaît"],
            "distractors": ["par carte", "vingt"],
            "accepted": ["Le menu c'est combien Cinq euros En espèces s'il vous plaît", "Le menu, c'est combien ? Cinq euros ? En espèces, s'il vous plaît"],
            "sample": "Le menu, c'est combien ? Cinq euros ? En espèces, s'il vous plaît.",
            "hint": "le menu c'est combien + cinq euros + en espèces s'il vous plaît",
            "gloss": {"en espèces": "in cash", "cinq": "5"},
        },
    },
    {
        "id": "fr-a1-4",
        "lang": "fr",
        "level": "A1",
        "ord": 6,
        "chapter": "Chapter 2 · Core Verbs & Self-Introduction",
        "title": "Identity & `être` (to be)",
        "subtitle": "Introduce yourself, your nationality, and where you are using French's #1 verb.",
        "estMin": 8,
        "ltTracks": [11, 13],
        "bricks": [
            brk("tu", "tew", "you (singular informal)", "rounded u!", "tu", "grammar"),
            brk("il", "eel", "he / it", "masc. singular", "il", "grammar"),
            brk("elle", "el", "she / it", "fem. singular", "elle", "grammar"),
            brk("nous", "noo", "we", "silent -s", "nous", "grammar"),
            brk("vous", "voo", "you (formal / plural)", "silent -s", "vous", "grammar"),
            brk("suis", "swee", "am (je suis)", "être", "je suis", "grammar"),
            brk("es", "eh", "are (tu es)", "être", "tu es", "grammar"),
            brk("sommes", "som", "are (nous sommes)", "être", "nous sommes", "grammar"),
            brk("êtes", "et", "are (vous êtes)", "être", "vous êtes", "grammar"),
            brk("sont", "sohn", "are (ils / elles sont)", "être", "ils sont", "grammar"),
            brk("indien", "an-dyan", "Indian (m/f)", "indien / indienne", "indien", "vocab", ["indien", "indienne"]),
            brk("français", "frahn-seh", "French (m/f)", "français / française", "français", "vocab", ["français", "française"]),
            brk("à", "ah", "in / at / to", "before cities: à Paris", "à Paris", "grammar"),
            brk("ici", "ee-see", "here", "right here", "ici", "vocab"),
        ],
        "blueprint": {
            "headline": "Language Transfer View of `être` (to be)",
            "bullets": [
                "`je suis` (I am), `tu es` (you are), `il / elle est` (he/she is) — notice `tu es` and `il est` sound 100% identical (`eh`)!",
                "`nous sommes` (we are), `vous êtes` (you formal/plural are — liaison `vooz-et`), `ils / elles sont` (they are).",
                "Cities ALWAYS take `à`: `à Paris`. No `'in'`/`'at'` split!",
            ],
            "contrasts": [
                {"left": "je suis indien", "right": "je suis indienne", "note": "Adjective matches your gender", "audioText": "je suis indien, je suis indienne"},
                {"left": "vous êtes", "right": "ils sont", "note": "vous-z-êtes liaison vs nasal ils sont", "audioText": "vous êtes, ils sont"},
            ],
        },
        "builds": [
            bld("tiles", "I am Indian and I am in Paris.", "Je suis indien et je suis à Paris", ["Je", "suis", "indien", "et", "Je", "suis", "à", "Paris"], ["tu", "est"], ["Je suis indien et je suis à Paris"], "à + city", "Je suis indien et je suis à Paris.", {"suis": "swee · am", "à": "ah · in/at"}),
            bld("tiles", "She is French, she is at the station.", "Elle est française, elle est à la gare", ["elle", "est", "française", "elle", "est", "à", "la", "gare"], ["il", "suis"], ["Elle est française elle est à la gare", "Elle est française, elle est à la gare"], "fem. agreement on française", "Elle est française, elle est à la gare.", {"elle": "she", "française": "French (f)"}),
            bld("tiles", "Are you here? (formal)", "Vous êtes ici ?", ["vous", "êtes", "ici"], ["sommes", "sont"], ["Vous êtes ici", "Vous êtes ici ?"], "just raise your voice at the end!", "Vous êtes ici ? uses intonation.", {"vous": "you (formal)", "êtes": "are", "ici": "here"}),
            bld("text", "Type in French: 'We are at the hotel' (use 'à' + 'le'? wait: 'ici')", "Nous sommes ici", ["nous", "sommes", "ici"], [], ["Nous sommes ici"], "nous sommes = we are", "Nous sommes ici.", {"sommes": "are (we)"}),
            bld("text", "Type in French: 'He is French and very nice/good'", "Il est français et très bon", ["il", "est", "français", "et", "très", "bon"], [], ["Il est français et très bon"], "il est + français", "Il est français et très bon.", {}),
        ],
        "dialogue": {
            "title": "Meeting at a Paris Café",
            "plays": 2,
            "turns": [
                turn("Sophie", "Bonjour ! Vous êtes français ?", ["Bonjour", "vous", "êtes", "français"], "Hello! Are you French?"),
                turn("Rohtash", "Non, je suis indien, et je suis à Paris ici ! Et vous ?", ["Non", "Je", "suis", "indien", "et", "Je", "suis", "à", "Paris", "ici", "Et", "vous"], "No, I'm Indian, and I'm in Paris here! And you?"),
                turn("Sophie", "Je suis française, et c'est très bon ici !", ["Je", "suis", "française", "et", "c'est", "très", "bon", "ici"], "I am French, and it's very good here!"),
            ],
            "questions": [
                qst("Where is Rohtash right now?", ["In India", "In Paris", "At the station"], 1, "'je suis à Paris'."),
                qst("What nationality is Sophie?", ["Indian", "French", "Not stated"], 1, "'Je suis française.'"),
            ],
        },
        "checkout": {
            "scenario": "Introduce yourself at a DELF A1 interview.",
            "promptEn": "Say: 'Hello, I am Indian and I am in Paris.'",
            "tokens": ["Bonjour", "Je", "suis", "indien", "et", "Je", "suis", "à", "Paris"],
            "distractors": ["vous", "êtes"],
            "accepted": ["Bonjour je suis indien et je suis à Paris", "Bonjour, je suis indien et je suis à Paris", "Bonjour je suis indienne et je suis à Paris"],
            "sample": "Bonjour, je suis indien et je suis à Paris.",
            "hint": "Bonjour, je suis indien + et + je suis à Paris",
            "gloss": {},
        },
    },
    {
        "id": "fr-a1-5",
        "lang": "fr",
        "level": "A1",
        "ord": 7,
        "chapter": "Chapter 2 · Core Verbs & Self-Introduction",
        "title": "Possession (`avoir`) & `Il y a` (There is)",
        "subtitle": "Say what you have, what exists around you, and master French's vowel elision `j'ai`.",
        "estMin": 7,
        "ltTracks": [14, 16],
        "bricks": [
            brk("j'ai", "zheh", "I have", "je + ai merges into j'ai", "j'ai", "grammar", ["j'ai", "ai"]),
            brk("as", "ah", "have (tu as)", "tu as", "tu as", "grammar"),
            brk("a", "ah", "has (il / elle a)", "il a / elle a", "il a", "grammar"),
            brk("avons", "ah-vohn", "have (nous avons)", "nous avons", "nous avons", "grammar"),
            brk("avez", "ah-veh", "have (vous avez)", "vous avez", "vous avez", "grammar"),
            brk("ont", "ohn", "have (ils / elles ont)", "compare sont vs ont!", "ils ont", "grammar"),
            brk("il y a", "eel yah", "there is / there are", "lit. 'it there has'", "il y a", "grammar"),
            brk("billet", "bee-yeh", "ticket (masc.)", "-ll- after i sounds like 'y'!", "un billet", "vocab"),
            brk("temps", "tahn", "time (masc.)", "silent -ps!", "le temps", "vocab"),
            brk("problème", "pro-blem", "problem (masc.)", "cognate!", "un problème", "vocab"),
            brk("question", "kes-tyon", "question (fem.)", "-stion keeps 't' -> 'tyon'", "une question", "vocab"),
            brk("sac", "sak", "bag (masc.)", "c pronounced (CaReFuL)", "un sac", "vocab"),
        ],
        "blueprint": {
            "headline": "`avoir` + `il y a` (There is / There are)",
            "bullets": [
                "`je + ai -> j'ai` (I have). French hates two vowel sounds colliding (`zhuh eh`), so `je` clips to `j'`.",
                "`il y a` handles BOTH singular and plural: `il y a un problème` (there is a problem) AND `il y a deux croissants` (there are two croissants).",
                "Notice `ils sont` ('they ARE', S sound) vs `ils ont` ('they HAVE', Z liaison: eelz-ohn)!",
            ],
            "contrasts": [
                {"left": "ils sont", "right": "ils ont", "note": "eel sohn (they are) vs eel-zohn (they have)", "audioText": "ils sont, ils ont"},
                {"left": "un billet", "right": "une question", "note": "double-l in billet = 'y' (bee-yeh); stion keeps 't'", "audioText": "un billet, une question"},
            ],
        },
        "builds": [
            bld("tiles", "I have a ticket and a bag.", "J'ai un billet et un sac", ["j'ai", "un", "billet", "et", "un", "sac"], ["avez", "il y a"], ["J'ai un billet et un sac"], "j'ai + un billet + et + un sac", "J'ai un billet et un sac.", {"j'ai": "I have", "billet": "ticket", "sac": "bag"}),
            bld("tiles", "Do you have a question? (formal)", "Vous avez une question ?", ["vous", "avez", "une", "question"], ["êtes", "j'ai"], ["Vous avez une question", "Vous avez une question ?"], "vous avez = you have", "Vous avez une question ?", {"avez": "ah-veh · have", "question": "question"}),
            bld("tiles", "There is a problem at the station.", "Il y a un problème à la gare", ["il y a", "un", "problème", "à", "la", "gare"], ["c'est", "est"], ["Il y a un problème à la gare"], "il y a = there is", "Il y a un problème à la gare.", {"il y a": "eel yah · there is"}),
            bld("text", "Type in French: 'We have the time'", "Nous avons le temps", ["nous", "avons", "le", "temps"], [], ["Nous avons le temps"], "le temps (silent -ps)", "Nous avons le temps.", {"avons": "ah-vohn · have", "temps": "tahn · time"}),
            bld("text", "Type in French: 'There are two tables here'", "Il y a deux table ici", ["il y a", "deux", "table", "ici"], [], ["Il y a deux table ici", "Il y a deux tables ici"], "il y a works for plural too!", "Il y a deux tables ici.", {}),
        ],
        "dialogue": {
            "title": "At the Ticket Window",
            "plays": 2,
            "turns": [
                turn("Agent", "Bonjour ! Vous avez un billet ?", ["Bonjour", "vous", "avez", "un", "billet"], "Hello! Do you have a ticket?"),
                turn("Voyageur", "Oui, j'ai un billet, et j'ai une question. Il y a un problème ?", ["Oui", "j'ai", "un", "billet", "j'ai", "une", "question", "il y a", "un", "problème"], "Yes, I have a ticket, and I have a question. Is there a problem?"),
                turn("Agent", "Non, nous avons le temps.", ["Non", "nous", "avons", "le", "temps"], "No, we have time."),
            ],
            "questions": [
                qst("Does the traveler have a ticket?", ["Yes ('j'ai un billet')", "No", "Only cash"], 0, "'Oui, j'ai un billet.'"),
                qst("Is there a problem?", ["Yes, a big problem", "No, they have time", "The station is closed"], 1, "Agent says: 'Non, nous avons le temps.'"),
            ],
        },
        "checkout": {
            "scenario": "Ask an agent a quick question when you have a problem.",
            "promptEn": "Say: 'Excuse me / Hello, I have a question. Is there a problem?'",
            "tokens": ["Bonjour", "j'ai", "une", "question", "il y a", "un", "problème"],
            "distractors": ["nous", "sommes"],
            "accepted": ["Bonjour j'ai une question il y a un problème", "Bonjour, j'ai une question. Il y a un problème ?"],
            "sample": "Bonjour, j'ai une question. Il y a un problème ?",
            "hint": "Bonjour, j'ai une question + il y a un problème",
            "gloss": {},
        },
    },
    {
        "id": "fr-a1-6",
        "lang": "fr",
        "level": "A1",
        "ord": 8,
        "chapter": "Chapter 2 · Core Verbs & Self-Introduction",
        "title": "The `-er` Verb Sound Secret (`parler, habiter, travailler, aimer`)",
        "subtitle": "90% of French verbs follow ONE pattern where 4 spoken forms sound identical.",
        "estMin": 8,
        "ltTracks": [17, 19],
        "bricks": [
            brk("parle", "parl", "speak(s) (je/tu/il/elle/ils)", "parler stem = parl-", "je parle", "grammar", ["parle", "parles", "parlons", "parlez", "parlent"]),
            brk("habite", "ah-beet", "live(s) (j'habite)", "silent h -> j'habite", "j'habite", "grammar", ["j'habite", "j'", "habite", "habites", "habitons", "habitez", "habitent"]),
            brk("travaille", "tra-vai", "work(s)", "travailler (-ill- = y)", "je travaille", "grammar", ["travaille", "travailles", "travaillons", "travaillez", "travaillent"]),
            brk("aime", "em", "like(s) / love(s)", "j'aime (elision!)", "j'aime", "grammar", ["aime", "aimes", "aimons", "aimez", "aiment"]),
            brk("ils", "eel", "they (masc. / mixed)", "silent -s", "ils", "grammar"),
            brk("elles", "el", "they (all feminine)", "silent -s", "elles", "grammar"),
            brk("bien", "byan", "well", "très bien = very well", "très bien", "vocab"),
            brk("un peu", "uhn puh", "a little", "parle un peu = speaks a little", "un peu", "vocab"),
            brk("en France", "ahn frahns", "in France", "countries ending in -e use 'en'", "en France", "vocab", ["en", "France", "en France"]),
            brk("français (lang)", "frahn-seh", "French (language)", "le français", "le français", "vocab"),
        ],
        "blueprint": {
            "headline": "The Shoe-Shape Secret (4 Out of 6 Forms Sound Identical!)",
            "bullets": [
                "Take `parler` (to speak), chop off `-er` -> stem `parl-`. Now listen:",
                "`je parle`, `tu parles`, `il/elle parle`, `ils/elles parlent` -> ALL FOUR are pronounced **`parl`** (`-e, -es, -ent` are 100% silent endings!).",
                "Only `nous parlons` (`-ons`) and `vous parlez` (`-ez`) sound different!",
            ],
            "contrasts": [
                {"left": "je parle", "right": "ils parlent", "note": "Both pronounced 'parl' — -ent on verbs is ALWAYS silent!", "audioText": "je parle, ils parlent"},
                {"left": "nous parlons", "right": "vous parlez", "note": "The ONLY two spoken endings: '-ohn' and '-eh'", "audioText": "nous parlons, vous parlez"},
            ],
        },
        "builds": [
            bld("tiles", "I speak a little French.", "Je parle un peu français", ["Je", "parle", "un peu", "français"], ["parlez", "en France"], ["Je parle un peu français"], "je + parle (sound: parl)", "Je parle un peu français.", {"parle": "speak", "un peu": "uhn puh · a little"}),
            bld("tiles", "I live in Paris and I work here.", "J'habite à Paris et je travaille ici", ["j'habite", "à", "Paris", "et", "Je", "travaille", "ici"], ["en", "France"], ["J'habite à Paris et je travaille ici"], "je + habite contracts to j'habite", "J'habite à Paris et je travaille ici.", {"j'habite": "zha-beet · I live", "travaille": "work"}),
            bld("tiles", "Do you speak French well? (formal)", "Vous parlez bien français ?", ["vous", "parlez", "bien", "français"], ["parle", "parlons"], ["Vous parlez bien français", "Vous parlez bien français ?"], "vous -> -ez ending", "Vous parlez bien français ?", {"parlez": "speak (you formal)", "bien": "well"}),
            bld("text", "Type in French: 'We like Paris a lot'", "Nous aimons beaucoup Paris", ["nous", "aimons", "beaucoup", "Paris"], [], ["Nous aimons beaucoup Paris"], "nous -> -ons ending (aimons)", "Nous aimons beaucoup Paris.", {"aimons": "love/like (we)"}),
            bld("text", "Type in French: 'They (m.) work in France'", "Ils travaillent en France", ["ils", "travaillent", "en France"], [], ["Ils travaillent en France"], "they -> -ent (silent!)", "Ils travaillent en France.", {"travaillent": "tra-vai · work (they)"}),
        ],
        "dialogue": {
            "title": "Coffee Break",
            "plays": 2,
            "turns": [
                turn("Paul", "Vous habitez en France ?", ["vous", "habitez", "en France"], "Do you live in France?"),
                turn("Ananya", "Oui, j'habite à Paris et je travaille ici. Je parle un peu français.", ["Oui", "j'habite", "à", "Paris", "et", "Je", "travaille", "ici", "Je", "parle", "un peu", "français"], "Yes, I live in Paris and work here. I speak a little French."),
                turn("Paul", "Vous parlez très bien ! Nous aimons beaucoup Paris.", ["vous", "parlez", "très", "bien", "nous", "aimons", "beaucoup", "Paris"], "You speak very well! We really like Paris."),
            ],
            "questions": [
                qst("Where does Ananya work?", ["In Paris ('ici')", "At a hotel in Nice", "She doesn't work"], 0, "She lives in Paris and works here ('je travaille ici')."),
                qst("How does Paul rate Ananya's French?", ["Very well ('très bien')", "Very little", "Difficult"], 0, "Paul compliments: 'Vous parlez très bien !'"),
            ],
        },
        "checkout": {
            "scenario": "Tell a new coworker where you live, work, and what you speak.",
            "promptEn": "Say: 'I live in France, I work in Paris, and I speak a little French.'",
            "tokens": ["j'habite", "en France", "Je", "travaille", "à", "Paris", "et", "Je", "parle", "un peu", "français"],
            "distractors": ["vous", "aimons"],
            "accepted": ["J'habite en France, je travaille à Paris et je parle un peu français", "J'habite en France je travaille à Paris et je parle un peu français", "habite en France je travaille à Paris et je parle un peu français"],
            "sample": "J'habite en France, je travaille à Paris et je parle un peu français.",
            "hint": "J'habite en France, je travaille à Paris et je parle un peu français",
            "gloss": {},
        },
    },
    {
        "id": "fr-a1-7",
        "lang": "fr",
        "level": "A1",
        "ord": 9,
        "chapter": "Chapter 2 · Core Verbs & Self-Introduction",
        "title": "Negation (`ne ... pas`) & Spoken Shortcuts",
        "subtitle": "Say what you don't know, don't understand, or don't have — plus what French people actually say out loud.",
        "estMin": 7,
        "ltTracks": [20, 22],
        "bricks": [
            brk("ne", "nuh", "not (part 1, before verb)", "ne ... pas sandwich", "ne", "grammar"),
            brk("n'", "n", "not (before vowel/h)", "je n'ai pas", "je n'ai pas", "grammar"),
            brk("pas", "pah", "not (part 2, after verb)", "silent -s", "pas", "grammar"),
            brk("pas de", "pah duh", "no / not any", "replaces un / une / des in negatives!", "pas de", "grammar"),
            brk("sais", "seh", "know (je sais / tu sais)", "savoir = know fact", "je ne sais pas", "grammar", ["sais", "sait"]),
            brk("comprends", "kohn-prahn", "understand (je/tu)", "comprendre", "je ne comprends pas", "grammar", ["comprends", "comprend"]),
            brk("mais", "meh", "but", "silent -s", "mais", "vocab"),
            brk("parce que", "pars-kuh", "because", "parce que", "parce que", "vocab"),
            brk("désolé", "deh-zoh-leh", "sorry", "masc. désolé / fem. désolée", "désolé", "vocab", ["désolé", "désolée"]),
        ],
        "blueprint": {
            "headline": "The `ne ... pas` Sandwich + The Spoken `ne`-Drop",
            "bullets": [
                "Written / DELF grammar wraps the conjugated verb: `Je NE sais PAS`, `Je N'ai PAS`.",
                "Important `un/une/des -> de` rule: `J'ai un billet` -> `Je n'ai PAS DE billet` (never `pas un`).",
                "Real Ear Alert: In everyday spoken French, people drop `ne` (`Je sais pas` / `J'comprends pas`) — listen for `PAS`!",
            ],
            "contrasts": [
                {"left": "Je ne sais pas", "right": "Je sais pas", "note": "Formal written (ne...pas) vs everyday fast speech", "audioText": "Je ne sais pas. Je sais pas."},
                {"left": "J'ai un problème", "right": "Je n'ai pas de problème", "note": "un turns into de after pas!", "audioText": "J'ai un problème. Je n'ai pas de problème."},
            ],
        },
        "builds": [
            bld("tiles", "I don't know.", "Je ne sais pas", ["Je", "ne", "sais", "pas"], ["n'", "comprends"], ["Je ne sais pas", "Je sais pas"], "ne + verb + pas", "Je ne sais pas.", {"ne": "not (1)", "sais": "know", "pas": "not (2)"}),
            bld("tiles", "Sorry, I don't understand.", "Désolé, je ne comprends pas", ["désolé", "Je", "ne", "comprends", "pas"], ["sais", "mais"], ["Désolé je ne comprends pas", "Désolé, je ne comprends pas", "Désolé je comprends pas"], "comprends goes inside ne...pas", "Désolé, je ne comprends pas.", {"comprends": "understand"}),
            bld("tiles", "I don't have a ticket (not any ticket).", "Je n'ai pas de billet", ["Je", "n'", "ai", "pas de", "billet"], ["ne", "un"], ["Je n'ai pas de billet"], "ai starts with vowel -> n'ai + pas de", "After pas, un/une becomes de: Je n'ai pas de billet.", {"ai": "have"}),
            bld("text", "Type in French: 'She does not work here'", "Elle ne travaille pas ici", ["elle", "ne", "travaille", "pas", "ici"], [], ["Elle ne travaille pas ici"], "ne travaille pas", "Elle ne travaille pas ici.", {}),
            bld("text", "Type in French: 'There is no problem'", "Il n'y a pas de problème", ["il y a", "n'", "pas de", "problème"], [], ["Il n'y a pas de problème"], "il n'y a pas de + noun", "Il n'y a pas de problème.", {}),
        ],
        "dialogue": {
            "title": "Quick Phone Message",
            "plays": 2,
            "turns": [
                turn("Luc", "Désolé, je ne travaille pas ici !", ["désolé", "Je", "ne", "travaille", "pas", "ici"], "Sorry, I don't work here!"),
                turn("Client", "Désolé ! Je ne comprends pas très bien, je parle un peu français. Il y a un menu ?", ["désolé", "Je", "ne", "comprends", "pas", "très", "bien", "Je", "parle", "un peu", "français", "il y a", "un", "menu"], "Sorry! I don't understand very well, I speak a little French. Is there a menu?"),
                turn("Luc", "Je ne sais pas ! Mais pas de problème.", ["Je", "ne", "sais", "pas", "mais", "pas de", "problème"], "I don't know! But no problem."),
            ],
            "questions": [
                qst("Why does the customer say 'je ne comprends pas très bien'?", ["They only speak a little French", "The café is noisy", "They have no ticket"], 0, "They explain: 'je parle un peu français.'"),
                qst("Does Luc know if there is a menu?", ["Yes, 10 euros", "No ('Je ne sais pas')", "Yes, inside"], 1, "Luc says 'Je ne sais pas !'"),
            ],
        },
        "checkout": {
            "scenario": "Someone speaks fast French to you at a shop.",
            "promptEn": "Say: 'Sorry, I don't understand. I don't speak French well.'",
            "tokens": ["désolé", "Je", "ne", "comprends", "pas", "Je", "ne", "parle", "pas", "bien", "français"],
            "distractors": ["sais", "suis"],
            "accepted": ["Désolé je ne comprends pas je ne parle pas bien français", "Désolé, je ne comprends pas. Je ne parle pas bien français"],
            "sample": "Désolé, je ne comprends pas. Je ne parle pas bien français.",
            "hint": "Désolé, je ne comprends pas. Je ne parle pas bien français.",
            "gloss": {},
        },
    },
    {
        "id": "fr-a1-8",
        "lang": "fr",
        "level": "A1",
        "ord": 10,
        "chapter": "Chapter 3 · Questions, Power Verbs & Daily Life",
        "title": "Asking Questions (`Est-ce que`, `Où`, `Quand`, `À quelle heure`)",
        "subtitle": "Turn any statement into a question in 1 second — and ask for directions & train times.",
        "estMin": 8,
        "ltTracks": [23, 25],
        "bricks": [
            brk("est-ce que", "es-kuh", "is it that... (question marker)", "put before ANY statement!", "est-ce que", "grammar", ["est-ce que", "est-ce qu'"]),
            brk("où", "oo", "where", "sounds like 'ou' (or)", "où", "vocab"),
            brk("quand", "kahn", "when", "silent -d", "quand", "vocab"),
            brk("pourquoi", "poor-kwa", "why", "pour + quoi", "pourquoi", "vocab"),
            brk("à quelle heure", "ah kel uhr", "at what time?", "DELF A1 staple!", "à quelle heure", "vocab", ["à quelle heure", "heure"]),
            brk("hôtel", "oh-tel", "hotel (masc.)", "silent h, final l spoken (CaReFuL)", "l'hôtel", "vocab", ["hôtel", "l'hôtel"]),
            brk("métro", "meh-troh", "metro / subway (masc.)", "le métro", "le métro", "vocab"),
            brk("train", "tran", "train (masc.)", "nasal -ain", "le train", "vocab"),
            brk("rue", "rew", "street (fem.)", "la rue", "la rue", "vocab"),
            brk("part", "par", "leaves / departs", "le train part", "le train part", "grammar"),
            brk("arrive", "ah-reev", "arrives", "il arrive", "il arrive", "grammar"),
        ],
        "blueprint": {
            "headline": "Language Transfer's One-Key Question Switch: `Est-ce que`",
            "bullets": [
                "No verb flipping required! Stick `Est-ce que` in front of ANY statement: `Vous parlez français` -> `Est-ce que vous parlez français ?` (before vowels: `Est-ce qu'il...`).",
                "For info questions, drop the question word at the front OR at the very end in casual French: `Où est la gare ?` OR `La gare est où ?`",
                "`À quelle heure... ?` = `'At what time... ?'` (train, dinner, opening).",
            ],
            "contrasts": [
                {"left": "Où est la gare ?", "right": "La gare est où ?", "note": "Both are 100% natural — casual speech often puts où at the end!", "audioText": "Où est la gare ? La gare est où ?"},
                {"left": "Le train part", "right": "À quelle heure part le train ?", "note": "or 'Le train part à quelle heure ?'", "audioText": "Le train part à quelle heure ?"},
            ],
        },
        "builds": [
            bld("tiles", "Where is the train station, please?", "Où est la gare, s'il vous plaît ?", ["où", "est", "la", "gare", "s'il vous plaît"], ["quand", "le"], ["Où est la gare s'il vous plaît", "Où est la gare, s'il vous plaît ?"], "où est + la gare", "Où est la gare, s'il vous plaît ?", {"où": "where", "gare": "train station"}),
            bld("tiles", "What time does the train leave?", "Le train part à quelle heure ?", ["le", "train", "part", "à quelle heure"], ["arrive", "métro"], ["Le train part à quelle heure", "Le train part à quelle heure ?", "À quelle heure part le train"], "le train part + à quelle heure", "Le train part à quelle heure ?", {"train": "train", "part": "leaves", "à quelle heure": "at what time"}),
            bld("tiles", "Do you have a ticket? (with Est-ce que)", "Est-ce que vous avez un billet ?", ["est-ce que", "vous", "avez", "un", "billet"], ["pourquoi", "êtes"], ["Est-ce que vous avez un billet", "Est-ce que vous avez un billet ?"], "Est-ce que + statement", "Est-ce que vous avez un billet ?", {"est-ce que": "question opener"}),
            bld("text", "Type in French: 'When does the train arrive?'", "Quand est-ce que le train arrive ?", ["quand", "est-ce que", "le", "train", "arrive"], [], ["Quand est-ce que le train arrive", "Quand est-ce que le train arrive ?", "Le train arrive quand", "Le train arrive quand ?"], "quand + est-ce que + le train arrive", "Quand est-ce que le train arrive ?", {"quand": "when", "arrive": "arrives"}),
            bld("text", "Type in French: 'Where is the hotel?'", "Où est l'hôtel ?", ["où", "est", "l'hôtel"], [], ["Où est l'hôtel", "Où est l'hôtel ?", "Où est l'hotel"], "l'hôtel (silent h)", "Où est l'hôtel ?", {"l'hôtel": "the hotel"}),
        ],
        "dialogue": {
            "title": "Finding Platform & Hotel",
            "plays": 2,
            "turns": [
                turn("Touriste", "Bonjour ! Est-ce que le train à Paris part ici ?", ["Bonjour", "est-ce que", "le", "train", "à", "Paris", "part", "ici"], "Hello! Does the train in Paris leave here?"),
                turn("Agent", "Oui, il part !", ["Oui", "il", "part"], "Yes, it leaves here!"),
                turn("Touriste", "Et où est l'hôtel, s'il vous plaît ?", ["et", "où", "est", "l'hôtel", "s'il vous plaît"], "And where is the hotel, please?"),
            ],
            "questions": [
                qst("What is the tourist asking in the first line?", ["Does the Paris train leave here?", "Where is the bathroom?", "How much is the metro?"], 0, "Est-ce que le train ... part ici ?"),
                qst("What else do they ask for?", ["A croissant", "Where the hotel is", "When the café opens"], 1, "'Et où est l'hôtel, s'il vous plaît ?'"),
            ],
        },
        "checkout": {
            "scenario": "Ask a station clerk when your train leaves and where the metro is.",
            "promptEn": "Say: 'Excuse me / Hello, at what time does the train leave? And where is the metro?'",
            "tokens": ["Bonjour", "le", "train", "part", "à quelle heure", "et", "où", "est", "le", "métro"],
            "distractors": ["pourquoi", "arrive"],
            "accepted": ["Bonjour le train part à quelle heure et où est le métro", "Bonjour, le train part à quelle heure ? Et où est le métro ?"],
            "sample": "Bonjour, le train part à quelle heure ? Et où est le métro ?",
            "hint": "le train part à quelle heure + et où est le métro",
            "gloss": {},
        },
    },
    {
        "id": "fr-a1-9",
        "lang": "fr",
        "level": "A1",
        "ord": 11,
        "chapter": "Chapter 3 · Questions, Power Verbs & Daily Life",
        "title": "Power Verbs: `vouloir, pouvoir, devoir` + Infinitive",
        "subtitle": "Master 3 verbs + ANY infinitive to express wants, ability, permission, and obligation.",
        "estMin": 8,
        "ltTracks": [26, 28],
        "bricks": [
            brk("veux", "vuh", "want (je veux / tu veux)", "vouloir -> veux", "je veux", "grammar", ["veux", "veut"]),
            brk("peux", "puh", "can / may (je peux / tu peux)", "pouvoir -> peux", "je peux", "grammar", ["peux", "peut", "pouvons", "pouvez"]),
            brk("dois", "dwa", "must / have to (je/tu dois)", "devoir -> dois", "je dois", "grammar", ["dois", "doit"]),
            brk("parler", "par-leh", "to speak", "infinitive ends in -er -> 'eh'", "parler", "vocab"),
            brk("prendre", "prahn-druh", "to take / have (food/train)", "prendre le train / un café", "prendre", "vocab"),
            brk("payer", "peh-yeh", "to pay", "payer par carte", "payer", "vocab"),
            brk("venir", "vuh-neer", "to come", "caReFuL: final -r spoken!", "venir", "vocab"),
            brk("manger", "mahn-zheh", "to eat", "-er = 'eh'", "manger", "vocab"),
            brk("voir", "vwar", "to see", "oi = wa, final -r spoken", "voir", "vocab"),
            brk("demain", "duh-man", "tomorrow", "nasal -ain", "demain", "vocab"),
        ],
        "blueprint": {
            "headline": "Language Transfer Leverage: 1 Conjugated Verb + Unchanged Infinitive",
            "bullets": [
                "You NEVER conjugate two verbs in a row! Conjugate only the power verb (`je peux`, `je veux`, `je dois`), then attach the raw dictionary verb (`payer`, `prendre`, `venir`).",
                "`Est-ce que je peux payer par carte ?` = `'Can I pay by card?'` (direct checkout lifesaver).",
                "`Je dois + infinitive` = `'I have to...'` (`Je dois partir` / `Je dois travailler demain`).",
            ],
            "contrasts": [
                {"left": "je veux", "right": "je peux", "note": "want (vuh) vs can (puh) — rhyming pair!", "audioText": "je veux, je peux"},
                {"left": "je parle", "right": "je peux parler", "note": "Same sound 'parl' vs 'par-leh' (-er infinitive)!", "audioText": "je parle, je peux parler"},
            ],
        },
        "builds": [
            bld("tiles", "Can I pay by card?", "Est-ce que je peux payer par carte ?", ["est-ce que", "Je", "peux", "payer", "par carte"], ["veux", "dois"], ["Est-ce que je peux payer par carte", "Est-ce que je peux payer par carte ?", "Je peux payer par carte"], "peux + infinitive payer", "Est-ce que je peux payer par carte ?", {"peux": "can", "payer": "to pay"}),
            bld("tiles", "I want to take the train tomorrow.", "Je veux prendre le train demain", ["Je", "veux", "prendre", "le", "train", "demain"], ["peux", "voir"], ["Je veux prendre le train demain"], "veux + infinitive prendre", "Je veux prendre le train demain.", {"veux": "want", "prendre": "to take", "demain": "tomorrow"}),
            bld("tiles", "I have to speak French.", "Je dois parler français", ["Je", "dois", "parler", "français"], ["manger", "venir"], ["Je dois parler français"], "dois + infinitive parler", "Je dois parler français.", {"dois": "dwa · must", "parler": "to speak"}),
            bld("text", "Type in French: 'Can you speak a little?' (formal)", "Vous pouvez parler un peu ?", ["vous", "pouvez", "parler", "un peu"], [], ["Vous pouvez parler un peu", "Vous pouvez parler un peu ?", "Est-ce que vous pouvez parler un peu ?"], "pouvez + parler", "Vous pouvez parler un peu ?", {"pouvez": "can (you formal)", "parler": "to speak"}),
            bld("text", "Type in French: 'I cannot come tomorrow'", "Je ne peux pas venir demain", ["Je", "ne", "peux", "pas", "venir", "demain"], [], ["Je ne peux pas venir demain"], "ne peux pas + infinitive venir", "Je ne peux pas venir demain.", {"venir": "to come"}),
        ],
        "dialogue": {
            "title": "Dinner Plan & Checkout",
            "plays": 2,
            "turns": [
                turn("Marc", "Est-ce que tu peux venir manger demain ?", ["est-ce que", "tu", "peux", "venir", "manger", "demain"], "Can you come eat tomorrow?"),
                turn("Claire", "Désolée, je ne peux pas venir demain. Je dois prendre le train.", ["désolée", "Je", "ne", "peux", "pas", "venir", "demain", "Je", "dois", "prendre", "le", "train"], "Sorry, I can't come tomorrow. I have to take the train."),
            ],
            "questions": [
                qst("What does Marc invite Claire to do tomorrow?", ["Take a train", "Come eat", "Go to a hotel"], 1, "'venir manger demain' = come eat tomorrow."),
                qst("Why can't Claire come?", ["She doesn't want to", "She has to take the train", "She lost her ticket"], 1, "'je dois prendre le train'."),
            ],
        },
        "checkout": {
            "scenario": "Ask politely at a restaurant if you can pay by card.",
            "promptEn": "Say: 'The bill, please. Can I pay by card?'",
            "tokens": ["l'addition", "s'il vous plaît", "est-ce que", "Je", "peux", "payer", "par carte"],
            "distractors": ["en espèces", "dois"],
            "accepted": ["L'addition s'il vous plaît est-ce que je peux payer par carte", "L'addition, s'il vous plaît. Est-ce que je peux payer par carte ?"],
            "sample": "L'addition, s'il vous plaît. Est-ce que je peux payer par carte ?",
            "hint": "l'addition, s'il vous plaît + est-ce que je peux payer par carte",
            "gloss": {},
        },
    },
    {
        "id": "fr-a1-10",
        "lang": "fr",
        "level": "A1",
        "ord": 12,
        "chapter": "Chapter 3 · Questions, Power Verbs & Daily Life",
        "title": "Food, Drinks & Partitives (`du, de la, de l'`) with `prendre`",
        "subtitle": "Order uncountable things like water, cheese, milk, or wine like a native.",
        "estMin": 7,
        "ltTracks": [29, 31],
        "bricks": [
            brk("prends", "prahn", "take / have (je/tu prends)", "very common for ordering food!", "je prends", "grammar", ["prends", "prend", "prenons", "prenez"]),
            brk("du", "dew", "some (masculine)", "de + le -> du (ALWAYS!)", "du café", "grammar"),
            brk("de la", "duh lah", "some (feminine)", "e.g. de la salade", "de la", "grammar"),
            brk("de l'", "duh l", "some (before vowel)", "de l'eau", "de l'eau", "grammar"),
            brk("fromage", "fro-mahzh", "cheese (masc.)", "du fromage", "du fromage", "vocab"),
            brk("vin", "van", "wine (masc.)", "du vin (nasal)", "du vin", "vocab"),
            brk("lait", "leh", "milk (masc.)", "du lait (silent -t)", "du lait", "vocab"),
            brk("jus", "zhew", "juice (masc.)", "du jus (silent -s)", "du jus", "vocab"),
            brk("salade", "sah-lad", "salad (fem.)", "de la salade", "la salade", "vocab"),
            brk("pour", "poor", "for", "pour moi / pour Paris", "pour", "grammar"),
            brk("avec", "ah-vek", "with", "c spoken!", "avec", "grammar"),
        ],
        "blueprint": {
            "headline": "Why French Uses `du / de la / de l'` Before Uncountable Things",
            "bullets": [
                "You can count `un croissant` (1), `deux croissants` (2). You CANNOT count water or cheese, so French says `'some water'` (`de l'eau`), `'some cheese'` (`du fromage`).",
                "Crucial fusion: `de + le` NEVER exists in French — it ALWAYS fuses into **`du`** (`du pain`, `du fromage`, `du vin`).",
                "`Je prends...` ('I'm having...') is even more idiomatic at a French table than `Je veux`.",
            ],
            "contrasts": [
                {"left": "un café", "right": "du café", "note": "one cup (un) vs coffee in general/some coffee (du)", "audioText": "un café, du café"},
                {"left": "du pain", "right": "pas de pain", "note": "partitive du/de la drops back to bare 'de' after pas!", "audioText": "du pain, pas de pain"},
            ],
        },
        "builds": [
            bld("tiles", "I'm having some water and a salad.", "Je prends de l'eau et une salade", ["Je", "prends", "de l'", "eau", "et", "une", "salade"], ["du", "de la"], ["Je prends de l'eau et une salade"], "eau starts with vowel -> de l'eau", "Je prends de l'eau et une salade.", {"prends": "am having", "de l'": "some (vowel)", "salade": "salad"}),
            bld("tiles", "Coffee with milk, please.", "Un café avec du lait, s'il vous plaît", ["un", "café", "avec", "du", "lait", "s'il vous plaît"], ["de la", "pour"], ["Un café avec du lait s'il vous plaît", "Un café avec du lait, s'il vous plaît"], "lait is masculine -> du lait", "Un café avec du lait, s'il vous plaît.", {"avec": "with", "du": "some (m)", "lait": "milk"}),
            bld("tiles", "We are having some cheese and some wine.", "Nous prenons du fromage et du vin", ["nous", "prenons", "du", "fromage", "et", "du", "vin"], ["de la", "prenez"], ["Nous prenons du fromage et du vin"], "fromage & vin are both masculine -> du", "Nous prenons du fromage et du vin.", {"prenons": "we have/take", "fromage": "cheese", "vin": "wine"}),
            bld("text", "Type in French: 'I'm having a juice and bread (some bread)'", "Je prends un jus et du pain", ["Je", "prends", "un", "jus", "et", "du", "pain"], [], ["Je prends un jus et du pain"], "un jus + du pain", "Je prends un jus et du pain.", {"jus": "juice"}),
            bld("text", "Type in French: 'I don't take milk (no milk)'", "Je ne prends pas de lait", ["Je", "ne", "prends", "pas de", "lait"], [], ["Je ne prends pas de lait"], "du lait -> pas de lait", "Je ne prends pas de lait.", {}),
        ],
        "dialogue": {
            "title": "Lunch Order",
            "plays": 2,
            "turns": [
                turn("Serveur", "Bonjour ! Vous prenez le menu ?", ["Bonjour", "vous", "prenez", "le", "menu"], "Hello! Are you having the set menu?"),
                turn("Client", "Oui, je prends de la salade, du fromage et de l'eau, s'il vous plaît.", ["Oui", "Je", "prends", "de la", "salade", "du", "fromage", "et", "de l'", "eau", "s'il vous plaît"], "Yes, I'll have some salad, cheese, and water, please."),
                turn("Serveur", "Et un café avec du lait ?", ["et", "un", "café", "avec", "du", "lait"], "And a coffee with milk?"),
                turn("Client", "Non merci, pas de café !", ["Non", "merci", "pas de", "café"], "No thanks, no coffee!"),
            ],
            "questions": [
                qst("What food did the customer order?", ["Bread and juice", "Salad and cheese", "Croissants and wine"], 1, "de la salade et du fromage."),
                qst("Did they take the coffee with milk?", ["Yes", "No ('pas de café')", "Only milk"], 1, "Non merci, pas de café !"),
            ],
        },
        "checkout": {
            "scenario": "Order food and a drink at a bistro.",
            "promptEn": "Say: 'I'm having some cheese, some bread, and some water, please.'",
            "tokens": ["Je", "prends", "du", "fromage", "du", "pain", "et", "de l'", "eau", "s'il vous plaît"],
            "distractors": ["de la", "avec"],
            "accepted": ["Je prends du fromage du pain et de l'eau s'il vous plaît", "Je prends du fromage, du pain et de l'eau, s'il vous plaît"],
            "sample": "Je prends du fromage, du pain et de l'eau, s'il vous plaît.",
            "hint": "Je prends + du fromage + du pain + et de l'eau + s'il vous plaît",
            "gloss": {},
        },
    },
    {
        "id": "fr-a1-11",
        "lang": "fr",
        "level": "A1",
        "ord": 13,
        "chapter": "Chapter 3 · Questions, Power Verbs & Daily Life",
        "title": "Near Future & Places — `aller` (`Je vais + Infinitive`)",
        "subtitle": "Talk effortlessly about what you're going to do tonight or tomorrow.",
        "estMin": 8,
        "ltTracks": [32, 34],
        "bricks": [
            brk("vais", "veh", "go / am going (je vais)", "aller", "je vais", "grammar"),
            brk("vas", "vah", "go (tu vas)", "tu vas ?", "tu vas", "grammar"),
            brk("va", "vah", "goes / is going (il/elle va)", "ça va = it goes / I'm fine", "il va", "grammar"),
            brk("allons", "ah-lohn", "go (nous allons)", "nous allons", "nous allons", "grammar"),
            brk("allez", "ah-leh", "go (vous allez)", "comment allez-vous ?", "vous allez", "grammar"),
            brk("vont", "vohn", "go (ils/elles vont)", "ils vont", "ils vont", "grammar"),
            brk("au", "oh", "to the / at the (à + le)", "au restaurant, au cinéma", "au", "grammar"),
            brk("chez", "sheh", "at / to someone's home", "chez moi / chez Paul", "chez", "grammar"),
            brk("ce soir", "suh swar", "tonight / this evening", "ce + soir", "ce soir", "vocab", ["ce", "soir", "ce soir"]),
            brk("cinéma", "see-neh-mah", "cinema", "au cinéma", "le cinéma", "vocab"),
            brk("restaurant", "res-toh-rahn", "restaurant", "au restaurant (silent -t)", "le restaurant", "vocab"),
            brk("travailler", "tra-vai-yeh", "to work", "infinitive!", "travailler", "vocab"),
            brk("visiter", "vee-zee-teh", "to visit (a place)", "visiter un musée / Paris", "visiter", "vocab"),
            brk("moi", "mwa", "me (tonic pronoun)", "chez moi / pour moi", "moi", "grammar"),
        ],
        "blueprint": {
            "headline": "Instant Future Tense Without Learning Future Endings!",
            "bullets": [
                "Just like English `'I am going to + verb'`, French uses **`Je vais + infinitive`**: `Je vais travailler` (I'm going to work), `Nous allons manger` (We're going to eat).",
                "Second mandatory fusion: `à + le` NEVER exists — it ALWAYS fuses into **`au`** (`au restaurant`, `au cinéma`). Feminine stays `à la` (`à la gare`).",
                "`chez` + person = at their home (`chez moi` = at my place).",
            ],
            "contrasts": [
                {"left": "à la gare", "right": "au restaurant", "note": "fem. à la vs masc. au (à + le)", "audioText": "à la gare, au restaurant"},
                {"left": "je vais bien", "right": "je vais manger", "note": "aller used for how you're doing OR future plans!", "audioText": "je vais bien, je vais manger"},
            ],
        },
        "builds": [
            bld("tiles", "I'm going to work tomorrow.", "Je vais travailler demain", ["Je", "vais", "travailler", "demain"], ["va", "manger"], ["Je vais travailler demain"], "vais + infinitive", "Je vais travailler demain.", {"vais": "am going to", "travailler": "to work"}),
            bld("tiles", "Tonight we are going to eat at the restaurant.", "Ce soir, nous allons manger au restaurant", ["ce soir", "nous", "allons", "manger", "au", "restaurant"], ["à", "le"], ["Ce soir nous allons manger au restaurant", "Ce soir, nous allons manger au restaurant"], "à + le -> au", "au restaurant!", {"au": "to/at the (m)"}),
            bld("tiles", "Are you going to the cinema tonight? (informal)", "Tu vas au cinéma ce soir ?", ["tu", "vas", "au", "cinéma", "ce soir"], ["vais", "allez"], ["Tu vas au cinéma ce soir", "Tu vas au cinéma ce soir ?"], "tu vas", "Tu vas au cinéma ce soir ?", {}),
            bld("text", "Type in French: 'She is going to visit Paris'", "Elle va visiter Paris", ["elle", "va", "visiter", "Paris"], [], ["Elle va visiter Paris"], "elle va + visiter", "Elle va visiter Paris.", {"visiter": "to visit"}),
            bld("text", "Type in French: 'I'm going to eat at my place tonight'", "Je vais manger chez moi ce soir", ["Je", "vais", "manger", "chez", "moi", "ce soir"], [], ["Je vais manger chez moi ce soir"], "chez moi = at my place", "Je vais manger chez moi ce soir.", {"chez": "at home of", "moi": "me"}),
        ],
        "dialogue": {
            "title": "Evening Plans",
            "plays": 2,
            "turns": [
                turn("Marc", "Bonjour ! Tu vas travailler ce soir ?", ["tu", "vas", "travailler", "ce soir"], "Hello! Are you going to work tonight?"),
                turn("Claire", "Non, ce soir je vais manger au restaurant.", ["Non", "ce soir", "Je", "vais", "manger", "au", "restaurant"], "No, tonight I'm going to eat at the restaurant."),
                turn("Marc", "Moi, je vais au cinéma !", ["moi", "Je", "vais", "au", "cinéma"], "Me, I'm going to the cinema!"),
            ],
            "questions": [
                qst("Where is Claire eating tonight?", ["At home (chez moi)", "At the restaurant", "At the station"], 1, "'je vais manger au restaurant'."),
                qst("Where is Marc going?", ["To work", "To the cinema", "To Paris"], 1, "'je vais au cinéma'."),
            ],
        },
        "checkout": {
            "scenario": "Tell a friend your plans for tonight and tomorrow.",
            "promptEn": "Say: 'Tonight I'm going to eat at the restaurant, and tomorrow I'm going to work.'",
            "tokens": ["ce soir", "Je", "vais", "manger", "au", "restaurant", "et", "demain", "Je", "vais", "travailler"],
            "distractors": ["chez", "cinéma"],
            "accepted": ["Ce soir je vais manger au restaurant et demain je vais travailler", "Ce soir, je vais manger au restaurant et demain je vais travailler"],
            "sample": "Ce soir, je vais manger au restaurant et demain je vais travailler.",
            "hint": "Ce soir je vais manger au restaurant + et demain je vais travailler",
            "gloss": {},
        },
    },
    {
        "id": "fr-a1-12",
        "lang": "fr",
        "level": "A1",
        "ord": 14,
        "chapter": "Chapter 4 · Routine, Family & First Past",
        "title": "Days, Weather & `faire` (to do / make)",
        "subtitle": "Handle dates, schedules, and French weather expressions (`Il fait beau / chaud`).",
        "estMin": 7,
        "ltTracks": [35, 36],
        "bricks": [
            brk("fais", "feh", "do / make (je/tu fais)", "faire", "je fais", "grammar", ["fais", "fait", "faisons", "faites", "font"]),
            brk("aujourd'hui", "oh-zhoor-dwee", "today", "compound word", "aujourd'hui", "vocab"),
            brk("matin", "mah-tan", "morning", "le matin / ce matin", "le matin", "vocab"),
            brk("lundi", "luhn-dee", "Monday", "days aren't capitalized in French!", "lundi", "vocab"),
            brk("samedi", "sam-dee", "Saturday", "le samedi = on Saturdays", "samedi", "vocab"),
            brk("dimanche", "dee-mahnsh", "Sunday", "no preposition needed for days!", "dimanche", "vocab"),
            brk("froid", "frwa", "cold", "il fait froid (weather); j'ai froid (person!)", "il fait froid", "vocab"),
            brk("beau", "boh", "nice / beautiful (weather)", "il fait beau", "il fait beau", "vocab"),
            brk("quoi", "kwa", "what", "qu'est-ce que tu fais ?", "quoi", "vocab"),
            brk("sport", "spor", "sports / exercise", "faire du sport", "du sport", "vocab"),
        ],
        "blueprint": {
            "headline": "`faire` Runs Routines AND Weather (`Il fait...`)",
            "bullets": [
                "No 'on' before French days: `'On Saturday'` is simply `samedi` (not `en samedi`). Saying `le samedi` means `'every Saturday'`.",
                "Weather uses `il fait + adjective` (`il fait beau` = it's nice out, `il fait chaud` = it's hot, `il fait froid` = it's cold).",
                "Watch out: for people, French uses `avoir` (`J'ai froid` = I feel cold), NOT `être`!",
            ],
            "contrasts": [
                {"left": "il fait froid", "right": "j'ai froid", "note": "The weather makes cold (il fait) vs I feel cold (j'ai)", "audioText": "il fait froid, j'ai froid"},
                {"left": "samedi", "right": "le samedi", "note": "this Saturday vs every Saturday", "audioText": "samedi, le samedi"},
            ],
        },
        "builds": [
            bld("tiles", "Today it is nice and hot.", "Aujourd'hui il fait beau et chaud", ["aujourd'hui", "il", "fait", "beau", "et", "chaud"], ["froid", "est"], ["Aujourd'hui il fait beau et chaud", "Aujourd'hui, il fait beau et chaud"], "il fait + weather adjective", "Aujourd'hui il fait beau et chaud.", {"aujourd'hui": "today", "fait": "makes/is (weather)", "beau": "nice"}),
            bld("tiles", "I'm working Monday, not Saturday.", "Je travaille lundi, pas samedi", ["Je", "travaille", "lundi", "pas", "samedi"], ["dimanche", "ne"], ["Je travaille lundi pas samedi", "Je travaille lundi, pas samedi"], "no preposition before days!", "Je travaille lundi, pas samedi.", {}),
            bld("tiles", "What are you doing Sunday morning? (informal)", "Tu fais quoi dimanche matin ?", ["tu", "fais", "quoi", "dimanche", "matin"], ["faites", "lundi"], ["Tu fais quoi dimanche matin", "Tu fais quoi dimanche matin ?"], "tu fais quoi = what are you doing?", "Tu fais quoi dimanche matin ?", {"quoi": "what", "matin": "morning"}),
            bld("text", "Type in French: 'We do sports on Saturdays (le samedi)'", "Nous faisons du sport le samedi", ["nous", "faisons", "du", "sport", "le", "samedi"], [], ["Nous faisons du sport le samedi"], "faire du sport", "Nous faisons du sport le samedi.", {"faisons": "fuh-zohn · do (we)"}),
            bld("text", "Type in French: 'I am cold! (feeling cold)'", "J'ai froid", ["j'ai", "froid"], [], ["J'ai froid"], "people use avoir: j'ai froid!", "J'ai froid (never je suis froid!).", {}),
        ],
        "dialogue": {
            "title": "Weekend Weather Chat",
            "plays": 2,
            "turns": [
                turn("Paul", "Aujourd'hui il fait très beau ! Tu fais quoi samedi ?", ["aujourd'hui", "il", "fait", "très", "beau", "tu", "fais", "quoi", "samedi"], "Today it's really nice out! What are you doing Saturday?"),
                turn("Ananya", "Samedi matin, je fais du sport, et dimanche je vais manger au restaurant.", ["samedi", "matin", "Je", "fais", "du", "sport", "et", "dimanche", "Je", "vais", "manger", "au", "restaurant"], "Saturday morning I do sports, and Sunday I'm going to eat at the restaurant."),
            ],
            "questions": [
                qst("What is the weather like today?", ["Cold", "Nice ('très beau')", "Rainy"], 1, "'Aujourd'hui il fait très beau !'"),
                qst("What does Ananya do Saturday morning?", ["Works", "Does sports", "Takes a train"], 1, "'Samedi matin, je fais du sport.'"),
            ],
        },
        "checkout": {
            "scenario": "Reply to a friend about Saturday weather and your schedule.",
            "promptEn": "Say: 'Saturday it's cold, I'm not doing sports, I'm going to the cinema.'",
            "tokens": ["samedi", "il", "fait", "froid", "Je", "ne", "fais", "pas de", "sport", "Je", "vais", "au", "cinéma"],
            "distractors": ["beau", "j'ai"],
            "accepted": ["Samedi il fait froid je ne fais pas de sport je vais au cinéma", "Samedi, il fait froid, je ne fais pas de sport, je vais au cinéma"],
            "sample": "Samedi, il fait froid, je ne fais pas de sport, je vais au cinéma.",
            "hint": "samedi il fait froid, je ne fais pas de sport, je vais au cinéma",
            "gloss": {},
        },
    },
    {
        "id": "fr-a1-13",
        "lang": "fr",
        "level": "A1",
        "ord": 15,
        "chapter": "Chapter 4 · Routine, Family & First Past",
        "title": "Family, Possessives (`mon / ma / mes`) & Descriptions",
        "subtitle": "Agree possessives and adjectives with gender (even the surprise `mon amie` rule!).",
        "estMin": 8,
        "ltTracks": [37, 38],
        "bricks": [
            brk("mon", "mohn", "my (masc. OR fem. starting w/ vowel)", "mon frère, mon amie!", "mon", "grammar"),
            brk("ma", "mah", "my (feminine + consonant)", "ma sœur, ma maison", "ma", "grammar"),
            brk("mes", "meh", "my (all plurals)", "mes amis", "mes", "grammar"),
            brk("ton / ta", "tohn / tah", "your (tu)", "ton frère / ta sœur", "ton", "grammar", ["ton", "ta", "tes"]),
            brk("famille", "fa-mee", "family (fem.)", "double-l = y!", "ma famille", "vocab"),
            brk("frère", "frehr", "brother (masc.)", "mon frère", "mon frère", "vocab"),
            brk("sœur", "suhr", "sister (fem.)", "ma sœur", "ma sœur", "vocab"),
            brk("ami", "ah-mee", "friend (masc. ami / fem. amie)", "ami / amie / amis", "mon ami", "vocab", ["ami", "amie", "amis"]),
            brk("maison", "meh-zohn", "house (fem.)", "s between vowels = 'z'", "ma maison", "vocab"),
            brk("petite", "puh-teet", "small (fem.)", "petite / grande", "petite", "vocab", ["petite", "grande"]),
            brk("sympa", "san-pah", "nice / friendly", "doesn't change for m/f!", "très sympa", "vocab"),
        ],
        "blueprint": {
            "headline": "Possessives Match the OBJECT, Not the Owner",
            "bullets": [
                "Whether you are male or female, `'my brother'` is `mon frère` (masc.) and `'my sister'` is `ma sœur` (fem.). `mes` covers all plurals (`mes amis`).",
                "Sound smoothing exception: before a feminine word starting with a vowel (`amie`), French refuses `ma amie` and uses **`mon amie`** (`mohn-ah-mee`)!",
                "Most adjectives add `-e` for feminine (`grand -> grande`, `petit -> petite`), waking up the silent final consonant.",
            ],
            "contrasts": [
                {"left": "mon frère", "right": "ma sœur", "note": "mon (m) vs ma (f)", "audioText": "mon frère, ma sœur"},
                {"left": "ma maison", "right": "mon amie", "note": "vowel clash forces mon before feminine amie!", "audioText": "ma maison, mon amie"},
            ],
        },
        "builds": [
            bld("tiles", "My family is big and my house is small.", "Ma famille est grande et ma maison est petite", ["ma", "famille", "est", "grande", "et", "ma", "maison", "est", "petite"], ["mon", "petit"], ["Ma famille est grande et ma maison est petite"], "famille & maison are feminine -> grande / petite", "Ma famille est grande et ma maison est petite.", {"famille": "family", "grande": "big (f)"}),
            bld("tiles", "My brother works in Paris and he is very nice.", "Mon frère travaille à Paris et il est très sympa", ["mon", "frère", "travaille", "à", "Paris", "et", "il", "est", "très", "sympa"], ["ma", "sœur"], ["Mon frère travaille à Paris et il est très sympa"], "frère is masc. -> mon", "Mon frère travaille à Paris et il est très sympa.", {"sympa": "nice / friendly"}),
            bld("tiles", "My friend (f.) speaks French well.", "Mon amie parle bien français", ["mon", "amie", "parle", "bien", "français"], ["ma", "parlez"], ["Mon amie parle bien français"], "amie starts with vowel -> mon amie!", "Mon amie parle bien français.", {"amie": "friend (f)"}),
            bld("text", "Type in French: 'Do you have my tickets?' (my = mes? no use singular: 'my ticket' / 'my friends')", "Mes amis sont ici", ["mes", "amis", "sont", "ici"], [], ["Mes amis sont ici"], "mes + amis + sont", "Mes amis sont ici.", {"mes": "my (plural)"}),
            bld("text", "Type in French: 'Your sister is very nice'", "Ta sœur est très sympa", ["ta", "sœur", "est", "très", "sympa"], [], ["Ta sœur est très sympa", "Ta soeur est très sympa"], "sœur is fem. -> ta", "Ta sœur est très sympa.", {}),
        ],
        "dialogue": {
            "title": "Showing a Photo",
            "plays": 2,
            "turns": [
                turn("Sophie", "C'est ta famille ?", ["c'est", "ta", "famille"], "Is this your family?"),
                turn("Marc", "Oui ! Mon frère travaille à Paris, et ma sœur habite en France avec mon amie.", ["Oui", "mon", "frère", "travaille", "à", "Paris", "et", "ma", "sœur", "habite", "en France", "avec", "mon", "amie"], "Yes! My brother works in Paris, and my sister lives in France with my friend."),
                turn("Sophie", "Tes amis et ta famille sont très sympa !", ["tes", "amis", "et", "ta", "famille", "sont", "très", "sympa"], "Your friends and family are very nice!"),
            ],
            "questions": [
                qst("Who works in Paris?", ["Marc's sister", "Marc's brother", "Sophie"], 1, "'Mon frère travaille à Paris.'"),
                qst("Why did Marc say 'mon amie' instead of 'ma amie'?", ["Amie is masculine", "Amie starts with a vowel", "Plural agreement"], 1, "Feminine nouns starting with a vowel take mon to avoid 'ma amie'."),
            ],
        },
        "checkout": {
            "scenario": "Describe two family members for DELF A1 Speaking Part 1.",
            "promptEn": "Say: 'My sister is French and my brother is very nice. They are in Paris.'",
            "tokens": ["ma", "sœur", "est", "française", "et", "mon", "frère", "est", "très", "sympa", "ils", "sont", "à", "Paris"],
            "distractors": ["ta", "avez"],
            "accepted": ["Ma sœur est française et mon frère est très sympa ils sont à Paris", "Ma sœur est française et mon frère est très sympa. Ils sont à Paris"],
            "sample": "Ma sœur est française et mon frère est très sympa. Ils sont à Paris.",
            "hint": "ma sœur est française et mon frère est très sympa + ils sont à Paris",
            "gloss": {},
        },
    },
    {
        "id": "fr-a1-14",
        "lang": "fr",
        "level": "A1",
        "ord": 16,
        "chapter": "Chapter 4 · Routine, Family & First Past",
        "title": "Past Tense (`Passé Composé`) & DELF A1 Postcard Capstone",
        "subtitle": "Say what you did yesterday (`J'ai mangé / travaillé`) and write a complete DELF A1 message.",
        "estMin": 9,
        "ltTracks": [39, 40],
        "bricks": [
            brk("hier", "yehr", "yesterday", "past marker", "hier", "vocab"),
            brk("week-end", "wee-kend", "weekend", "le week-end", "le week-end", "vocab"),
            brk("mangé", "mahn-zheh", "ate / eaten", "manger -> mangé (j'ai mangé)", "j'ai mangé", "grammar"),
            brk("travaillé", "tra-vai-yeh", "worked", "travailler -> travaillé", "j'ai travaillé", "grammar"),
            brk("visité", "vee-zee-teh", "visited", "visiter -> visité", "j'ai visité", "grammar"),
            brk("parlé", "par-leh", "spoke / talked", "parler -> parlé", "j'ai parlé", "grammar"),
            brk("bu", "bew", "drank", "boire -> bu (j'ai bu)", "j'ai bu", "grammar"),
            brk("vu", "vew", "saw", "voir -> vu (j'ai vu)", "j'ai vu", "grammar"),
            brk("pris", "pree", "took / had", "prendre -> pris (j'ai pris)", "j'ai pris", "grammar"),
            brk("allé", "ah-leh", "went (uses être!)", "je suis allé(e) à Paris", "je suis allé", "grammar", ["allé", "allée"]),
            brk("c'était", "seh-teh", "it was", "c'est -> c'était", "c'était", "vocab"),
            brk("super", "sew-pehr", "great / awesome", "c'était super !", "super", "vocab"),
        ],
        "blueprint": {
            "headline": "The 2-Piece Past Formula: `[avoir / être] + Past Participle`",
            "bullets": [
                "Almost every French verb builds the past with `avoir`: `j'ai mangé` (I ate), `tu as travaillé` (you worked), `nous avons visité` (we visited). Notice `-er` -> `-é` (`eh` sound!).",
                "Movement verbs like `aller` use `être`: `je suis allé(e) à Paris` (I went to Paris).",
                "`C'était super !` ('It was great!') — the #1 closing sentence for every DELF A1 postcard or SMS.",
            ],
            "contrasts": [
                {"left": "je mange", "right": "j'ai mangé", "note": "present (I eat) vs 2-piece past (I ate)", "audioText": "je mange, j'ai mangé"},
                {"left": "j'ai pris", "right": "je suis allé", "note": "most verbs use j'ai; movement aller uses je suis", "audioText": "j'ai pris, je suis allé"},
            ],
        },
        "builds": [
            bld("tiles", "Yesterday I visited Paris and it was great!", "Hier, j'ai visité Paris et c'était super", ["hier", "j'ai", "visité", "Paris", "et", "c'était", "super"], ["visiter", "est"], ["Hier j'ai visité Paris et c'était super", "Hier, j'ai visité Paris et c'était super"], "j'ai + visité; c'était = it was", "Hier, j'ai visité Paris et c'était super !", {"hier": "yesterday", "visité": "visited", "c'était": "it was"}),
            bld("tiles", "I took the train and I went to France.", "J'ai pris le train et je suis allé en France", ["j'ai", "pris", "le", "train", "et", "Je", "suis", "allé", "en France"], ["prendre", "vais"], ["J'ai pris le train et je suis allé en France"], "pris with j'ai, allé with je suis!", "J'ai pris le train et je suis allé en France.", {"pris": "took", "allé": "went"}),
            bld("tiles", "We ate some cheese and drank some wine.", "Nous avons mangé du fromage et bu du vin", ["nous", "avons", "mangé", "du", "fromage", "et", "bu", "du", "vin"], ["sommes", "manger"], ["Nous avons mangé du fromage et bu du vin"], "avons + mangé / bu", "Nous avons mangé du fromage et bu du vin.", {"bu": "drank"}),
            bld("text", "Type in French: 'Did you work yesterday? (formal)'", "Vous avez travaillé hier ?", ["vous", "avez", "travaillé", "hier"], [], ["Vous avez travaillé hier", "Vous avez travaillé hier ?", "Est-ce que vous avez travaillé hier ?"], "vous avez travaillé + hier", "Vous avez travaillé hier ?", {"travaillé": "worked"}),
            bld("text", "Type in French: 'I saw my friend and we talked'", "J'ai vu mon ami et nous avons parlé", ["j'ai", "vu", "mon", "ami", "et", "nous", "avons", "parlé"], [], ["J'ai vu mon ami et nous avons parlé", "J'ai vu mon amie et nous avons parlé"], "vu = saw, parlé = talked", "J'ai vu mon ami et nous avons parlé.", {"vu": "saw", "parlé": "talked"}),
        ],
        "dialogue": {
            "title": "Monday Morning Recap",
            "plays": 2,
            "turns": [
                turn("Marc", "Bonjour ! Tu as travaillé le week-end ?", ["tu", "as", "travaillé", "le", "week-end"], "Hello! Did you work on the weekend?"),
                turn("Ananya", "Non ! Samedi, je suis allée à Paris. J'ai visité, j'ai mangé au restaurant avec mon amie et c'était super !", ["Non", "samedi", "Je", "suis", "allée", "à", "Paris", "j'ai", "visité", "j'ai", "mangé", "au", "restaurant", "avec", "mon", "amie", "et", "c'était", "super"], "No! Saturday I went to Paris. I visited, ate at the restaurant with my friend, and it was great!"),
                turn("Marc", "Et hier dimanche ?", ["et", "hier", "dimanche"], "And yesterday Sunday?"),
                turn("Ananya", "Hier, j'ai pris le train et j'ai bu un café.", ["hier", "j'ai", "pris", "le", "train", "et", "j'ai", "bu", "un", "café"], "Yesterday I took the train and drank a coffee."),
            ],
            "questions": [
                qst("What did Ananya do on Saturday?", ["Worked late", "Went to Paris and ate at a restaurant", "Stayed home cold"], 1, "She went to Paris ('je suis allée à Paris') and ate at a restaurant."),
                qst("How did she travel back on Sunday?", ["By car", "By train ('j'ai pris le train')", "By metro"], 1, "'Hier, j'ai pris le train.'"),
            ],
        },
        "checkout": {
            "scenario": "DELF A1 Postcard Capstone: write to a friend about your weekend in Paris.",
            "promptEn": "Say: 'Hello! Saturday I went to Paris. I ate at the restaurant and I saw my friend. It was great!'",
            "tokens": ["Bonjour", "samedi", "Je", "suis", "allé", "à", "Paris", "j'ai", "mangé", "au", "restaurant", "et", "j'ai", "vu", "mon", "ami", "c'était", "super"],
            "distractors": ["travaillé", "demain"],
            "accepted": ["Bonjour samedi je suis allé à Paris j'ai mangé au restaurant et j'ai vu mon ami c'était super", "Bonjour ! Samedi, je suis allé à Paris. J'ai mangé au restaurant et j'ai vu mon ami. C'était super !", "Bonjour ! Samedi, je suis allée à Paris. J'ai mangé au restaurant et j'ai vu mon amie. C'était super !"],
            "sample": "Bonjour ! Samedi, je suis allé à Paris. J'ai mangé au restaurant et j'ai vu mon ami. C'était super !",
            "hint": "Bonjour, samedi je suis allé à Paris, j'ai mangé au restaurant et j'ai vu mon ami. C'était super !",
            "gloss": {},
        },
    },
]


# ==============================================================================
# 16 JAPANESE GUIDED UNITS (Stage 0 Mora/Kana + Complete JLPT N5 Foundations)
# Note: From jp-n5-1 onward, NO Romaji appears in prompts — readings live only in glosses!
# ==============================================================================

JP_UNITS = [
    {
        "id": "jp-s0-1",
        "lang": "jp",
        "level": "Stage0",
        "ord": 1,
        "chapter": "Stage 0 · Kana & Mora Bootcamp",
        "title": "5 Vowels (`あいうえお`), `k / s` Rows & Mora Rhythm",
        "subtitle": "Read your first 15 Hiragana characters and build real Japanese words immediately.",
        "estMin": 6,
        "ltTracks": [],
        "bricks": [
            brk("あ い う え お", "a i u e o", "the 5 pure vowels", "each beat (mora) takes equal time", "あ、い、う、え、お", "kana"),
            brk("か き く け こ", "ka ki ku ke ko", "K-row hiragana", "crisp 'k' + 5 vowels", "か、き、く、け、こ", "kana"),
            brk("さ し す せ そ", "sa shi su se so", "S-row hiragana", "し is always 'shi' (never si)", "さ、し、す、せ、そ", "kana"),
            brk("いえ", "ie", "house", "い (i) + え (e) = 2 beats", "いえ", "vocab"),
            brk("うえ", "ue", "up / above", "う (u) + え (e)", "うえ", "vocab"),
            brk("あお", "ao", "blue", "あ (a) + お (o)", "あお", "vocab"),
            brk("かお", "kao", "face", "か (ka) + お (o)", "かお", "vocab"),
            brk("かさ", "kasa", "umbrella", "か (ka) + さ (sa)", "かさ", "vocab"),
            brk("あさ", "asa", "morning", "あ (a) + さ (sa)", "あさ", "vocab"),
            brk("すし", "sushi", "sushi", "す (su) + し (shi)", "すし", "vocab"),
            brk("こえ", "koe", "voice", "こ (ko) + え (e)", "こえ", "vocab"),
            brk("あき", "aki", "autumn", "あ (a) + き (ki)", "あき", "vocab"),
        ],
        "blueprint": {
            "headline": "Japanese Is Syllabic Clockwork (Zero Hidden Vowels)",
            "bullets": [
                "Unlike English or French, the 5 vowels (`あ a`, `い i`, `う u`, `え e`, `お o`) NEVER change sound. Every kana is one equal musical beat called a mora.",
                "Watch `すし` (sushi) — every `し` is `'shi'`, never `'si'`, and `う` is pronounced with flat lips (don't pucker like English `'oo'`).",
                "Try tapping the audio on two-vowel pairs like `いえ` (i-e = house) vs `うえ` (u-e = above) — both vowels stay clear.",
            ],
            "contrasts": [
                {"left": "いえ (house)", "right": "うえ (above)", "note": "i-e vs u-e — keep each beat crisp", "audioText": "いえ、うえ"},
                {"left": "かさ (umbrella)", "right": "あさ (morning)", "note": "ka-sa vs a-sa", "audioText": "かさ、あさ"},
            ],
        },
        "builds": [
            bld("tiles", "Build the Japanese word for 'sushi' (su + shi)", "すし", ["すし"], ["かさ", "あさ"], ["すし"], "su + shi", "すし (su-shi) = sushi.", {"すし": "sushi"}),
            bld("tiles", "Combine: 'morning' + 'sushi'", "あさ すし", ["あさ", "すし"], ["いえ", "かお"], ["あさすし", "あさ すし"], "あさ = morning", "あさ (morning) + すし (sushi).", {"あさ": "asa · morning", "すし": "sushi"}),
            bld("tiles", "Build 'blue umbrella' (あお + かさ)", "あお かさ", ["あお", "かさ"], ["あき", "こえ"], ["あおかさ", "あお かさ"], "あお = blue, かさ = umbrella", "あお (ao) + かさ (kasa).", {"あお": "ao · blue", "かさ": "kasa · umbrella"}),
            bld("text", "Type in Hiragana (using your phone JP keyboard or paste): 'house' (ie)", "いえ", ["いえ"], [], ["いえ"], "い + え", "いえ (i-e) = house.", {"いえ": "ie · house"}),
            bld("text", "Type in Hiragana: 'autumn' (aki)", "あき", ["あき"], [], ["あき"], "あ + き", "あき (a-ki) = autumn.", {"あき": "aki · autumn"}),
        ],
        "dialogue": {
            "title": "Kana Sound Check",
            "plays": 1,
            "turns": [
                turn("A", "あさ、すし。", ["あさ", "すし"], "Morning, sushi."),
                turn("B", "いえ、かさ。", ["いえ", "かさ"], "House, umbrella."),
            ],
            "questions": [
                qst("What two words did Speaker A say?", ["morning, sushi", "blue, face", "voice, autumn"], 0, "あさ (morning) + すし (sushi)."),
                qst("What does かさ (kasa) mean?", ["house", "umbrella", "voice"], 1, "かさ = umbrella."),
            ],
        },
        "checkout": {
            "scenario": "Combine two beginner Hiragana nouns without any Romaji crutches.",
            "promptEn": "Put together: 'autumn' + 'morning' + 'voice' (aki, asa, koe)",
            "tokens": ["あき", "あさ", "こえ"],
            "distractors": ["すし", "いえ"],
            "accepted": ["あき あさ こえ", "あきあさこえ"],
            "sample": "あき あさ こえ",
            "hint": "あき (autumn) + あさ (morning) + こえ (voice)",
            "gloss": {},
        },
    },
    {
        "id": "jp-s0-2",
        "lang": "jp",
        "level": "Stage0",
        "ord": 2,
        "chapter": "Stage 0 · Kana & Mora Bootcamp",
        "title": "Rest of Hiragana, Dakuten & Your First Real Sentence",
        "subtitle": "Unlock `t / n / h / m / r / w / n`, voiced dots (`だ・で・が`), and build `これ は みず です`.",
        "estMin": 7,
        "ltTracks": [],
        "bricks": [
            brk("わたし", "watashi", "I / me", "わ た し", "わたし", "vocab"),
            brk("これ", "kore", "this (near me)", "こ れ", "これ", "vocab"),
            brk("みず", "mizu", "water", "ず = す + dakuten voice dots!", "みず", "vocab"),
            brk("おちゃ", "ocha", "green tea", "small ゃ blends chi + ya -> cha!", "おちゃ", "vocab"),
            brk("さかな", "sakana", "fish", "さ か な", "さかな", "vocab"),
            brk("ねこ", "neko", "cat", "ね こ", "ねこ", "vocab"),
            brk("いぬ", "inu", "dog", "い ぬ", "いぬ", "vocab"),
            brk("にほん", "nihon", "Japan", "ん adds 1 full beat: ni-ho-n", "にほん", "vocab"),
            brk("は", "wa (topic)", "topic marker ('as for...')", "written ha (は), pronounced 'wa' ONLY when used as particle!", "これは", "grammar"),
            brk("です", "desu", "is / am / are (polite)", "polite sentence anchor; -u softly fades ('dess')", "です", "grammar"),
            brk("か", "ka", "question mark word", "stick か at the end of ANY です sentence -> instant question!", "ですか", "grammar"),
        ],
        "blueprint": {
            "headline": "2 Secret Symbols: Dakuten (`゛`) & Topic `は` (`wa`)",
            "bullets": [
                "Adding two tiny dots (`゛` dakuten) voices a sound: `す su -> ず zu` (`みず`), `て te -> で de` (`です`).",
                "Small `ゃゅょ` fuses with the character before it (`ち + ゃ -> ちゃ`, `おちゃ`).",
                "`は` is normally read `'ha'` (`はな` = flower), EXCEPT when tagging the topic after a noun — then it ALWAYS sounds like **`wa`** (`これ は みず です`).",
            ],
            "contrasts": [
                {"left": "さかな (fish)", "right": "おちゃ (tea)", "note": "plain 3 beats vs combined glide 'cha'", "audioText": "さかな、おちゃ"},
                {"left": "これ は みず です", "right": "これ は みず です か", "note": "Adding か at the end flips statement -> question!", "audioText": "これはみずです。これはみずですか。"},
            ],
        },
        "builds": [
            bld("tiles", "This is water.", "これはみずです", ["これ", "は", "みず", "です"], ["おちゃ", "か"], ["これはみずです", "これ は みず です"], "topic は + みず + です", "これは みず です (This is water).", {"これ": "kore · this", "は": "wa · topic", "みず": "mizu · water", "です": "desu · is"}),
            bld("tiles", "Is this green tea?", "これはおちゃですか", ["これ", "は", "おちゃ", "です", "か"], ["みず", "ねこ"], ["これはおちゃですか", "これ は おちゃ です か"], "end with か for question", "これは おちゃ です か？", {"おちゃ": "ocha · tea", "か": "ka · ?"}),
            bld("tiles", "This is sushi.", "これはすしです", ["これ", "は", "すし", "です"], ["いぬ", "ねこ"], ["これはすしです", "これ は すし です"], "これ は すし です", "これは すし です。", {}),
            bld("text", "Type in Hiragana: 'This is a cat' (kore wa neko desu)", "これはねこです", ["これ", "は", "ねこ", "です"], [], ["これはねこです", "これ は ねこ です"], "これ + は + ねこ + です", "これはねこです。", {"ねこ": "neko · cat"}),
            bld("text", "Type in Hiragana: 'Is this Japan?' (kore wa nihon desu ka)", "これはにほんですか", ["これ", "は", "にほん", "です", "か"], [], ["これはにほんですか", "これ は にほん です か"], "ん = n in にほん", "これはにほんですか？", {"にほん": "nihon · Japan"}),
        ],
        "dialogue": {
            "title": "First Real Japanese Exchange",
            "plays": 1,
            "turns": [
                turn("A", "これ は みず です か。", ["これ", "は", "みず", "です", "か"], "Is this water?"),
                turn("B", "おちゃ です。", ["おちゃ", "です"], "It's green tea."),
            ],
            "questions": [
                qst("What did Speaker A think it might be?", ["Water (みず)", "Fish (さかな)", "Tea (おちゃ)"], 0, "これはみずですか (Is this water?)"),
                qst("What is it actually?", ["Water", "Green tea (おちゃ)", "Sushi"], 1, "B answers: 'おちゃ です。'"),
            ],
        },
        "checkout": {
            "scenario": "Ask someone whether something on the table is water.",
            "promptEn": "Build: 'Is this water?' (in pure Japanese Hiragana)",
            "tokens": ["これ", "は", "みず", "です", "か"],
            "distractors": ["ねこ", "おちゃ"],
            "accepted": ["これはみずですか", "これ は みず です か"],
            "sample": "これはみずですか",
            "hint": "これ + は + みず + です + か",
            "gloss": {},
        },
    },
    {
        "id": "jp-s0-3",
        "lang": "jp",
        "level": "Stage0",
        "ord": 3,
        "chapter": "Stage 0 · Kana & Mora Bootcamp",
        "title": "Katakana Loanword Decoder (`ー` Long Vowels & `っ` Pause)",
        "subtitle": "Read café menus, station signs, and hotels in Japan right away.",
        "estMin": 7,
        "ltTracks": [],
        "bricks": [
            brk("コーヒー", "koohii", "coffee", "ー doubles the vowel beat!", "コーヒー", "vocab"),
            brk("カフェ", "kafe", "café", "small ェ tunes フ (fu) -> fe", "カフェ", "vocab"),
            brk("パン", "pan", "bread", "from Portuguese pão!", "パン", "vocab"),
            brk("ビール", "biiru", "beer", "ー holds 'bi-' longer", "ビール", "vocab"),
            brk("ホテル", "hoteru", "hotel", "ホ テ ル", "ホテル", "vocab"),
            brk("トイレ", "toire", "restroom / toilet", "ト イ レ", "トイレ", "vocab"),
            brk("メニュー", "menyuu", "menu", "small ュ + ー = nyuu", "メニュー", "vocab"),
            brk("チケット", "chiketto", "ticket", "small ッ pauses a beat before t!", "チケット", "vocab"),
            brk("バス", "basu", "bus", "バ = ハ + dakuten", "バス", "vocab"),
            brk("タクシー", "takushii", "taxi", "シ = shi", "タクシー", "vocab"),
        ],
        "blueprint": {
            "headline": "Katakana = Sharp Angles + Free Vocabulary You Already Know!",
            "bullets": [
                "Japan uses **Katakana** for foreign loanwords, menus, and signs. Every `ー` bar stretches the previous vowel for one extra beat (`コ-ー-ヒ-ー` = ko-o-hi-i, 4 beats).",
                "Small `ッ` (`tsu`) is a silent **half-beat catch** before the next consonant (`チ・ケ・ッ・ト` = chi-ke-tto). Never skip it or words change meaning!",
                "From the next unit (`N5.1`) onward, **Romaji disappears from prompts** — tap any word anytime if you want a reading peek.",
            ],
            "contrasts": [
                {"left": "ビル (building)", "right": "ビール (beer)", "note": "Missing the ー bar turns 'beer' into 'building'!", "audioText": "ビル、ビール"},
                {"left": "カフェ (café)", "right": "コーヒー (coffee)", "note": "both vowels held with ー in コーヒー", "audioText": "カフェ、コーヒー"},
            ],
        },
        "builds": [
            bld("tiles", "This is coffee.", "これはコーヒーです", ["これ", "は", "コーヒー", "です"], ["ビール", "パン"], ["これはコーヒーです", "これ は コーヒー です"], "コーヒー = coffee", "これは コーヒー です。", {"コーヒー": "koohii · coffee"}),
            bld("tiles", "Is this a menu?", "これはメニューですか", ["これ", "は", "メニュー", "です", "か"], ["チケット", "ホテル"], ["これはメニューですか", "これ は メニュー です か"], "メニュー = menu", "これは メニュー です か？", {"メニュー": "menyuu · menu"}),
            bld("tiles", "Is this a hotel?", "これはホテルですか", ["これ", "は", "ホテル", "です", "か"], ["トイレ", "バス"], ["これはホテルですか", "これ は ホテル です か"], "ホテル = hotel", "これは ホテル です か？", {"ホテル": "hoteru · hotel"}),
            bld("text", "Type in Katakana + Hiragana: 'This is bread' (kore wa pan desu)", "これはパンです", ["これ", "は", "パン", "です"], [], ["これはパンです", "これ は パン です"], "パン = pan (bread)", "これはパンです。", {"パン": "pan · bread"}),
            bld("text", "Type in Japanese: 'Is this a ticket?'", "これはチケットですか", ["これ", "は", "チケット", "です", "か"], [], ["これはチケットですか", "これ は チケット です か"], "small ッ in チケット", "これはチケットですか？", {"チケット": "chiketto · ticket"}),
        ],
        "dialogue": {
            "title": "Tokyo Café Arrival",
            "plays": 1,
            "turns": [
                turn("Serveur", "これはメニューです。", ["これ", "は", "メニュー", "です"], "Here is the menu."),
                turn("あなた", "これはパンですか。コーヒーですか。", ["これ", "は", "パン", "です", "か", "コーヒー", "です", "か"], "Is this bread? Is this coffee?"),
                turn("店員", "コーヒーです。", ["コーヒー", "です"], "It's coffee."),
            ],
            "questions": [
                qst("What does the staff hand over first?", ["A bus ticket", "The menu (メニュー)", "Beer"], 1, "これはメニューです (This is the menu)."),
                qst("What two items does the customer ask about?", ["Hotel & taxi", "Bread (パン) & coffee (コーヒー)", "Tea & sushi"], 1, "パン and コーヒー."),
            ],
        },
        "checkout": {
            "scenario": "Double check your hotel key/ticket at reception.",
            "promptEn": "Build: 'Is this a hotel? Is this a ticket?'",
            "tokens": ["これ", "は", "ホテル", "です", "か", "チケット", "です", "か"],
            "distractors": ["バス", "ビール"],
            "accepted": ["これはホテルですか チケットですか", "これはホテルですかチケットですか"],
            "sample": "これはホテルですか チケットですか",
            "hint": "これはホテルですか + チケットですか",
            "gloss": {},
        },
    },
    {
        "id": "jp-n5-1",
        "lang": "jp",
        "level": "N5",
        "ord": 4,
        "chapter": "Chapter 1 · Pure-Kana Foundations (Zero Kanji Overload)",
        "title": "Self-Introduction (`A は B です / じゃありません`) & `の`",
        "subtitle": "Introduce your name and nationality smoothly — no Kanji memorized until the sounds stick.",
        "estMin": 7,
        "ltTracks": [],
        "bricks": [
            brk("がくせい", "gakusei", "student", "が く せ い", "がくせい", "vocab"),
            brk("せんせい", "sensei", "teacher", "せ ん せ い", "せんせい", "vocab"),
            brk("かいしゃいん", "kaishain", "office worker", "か い し ゃ い ん", "かいしゃいん", "vocab"),
            brk("にほんじん", "nihonjin", "Japanese person", "にほん + じん (person)", "にほんじん", "vocab"),
            brk("いんどじん", "indojin", "Indian person", "いんど + じん", "いんどじん", "vocab"),
            brk("じゃありません", "ja arimasen", "is not / am not (polite)", "negative twin of です!", "じゃありません", "grammar"),
            brk("はい", "hai", "yes", "polite yes", "はい", "vocab"),
            brk("いいえ", "iie", "no", "polite no", "いいえ", "vocab"),
            brk("なまえ", "namae", "name", "な ま え", "なまえ", "vocab"),
            brk("さん", "san", "Mr. / Ms. (polite suffix)", "attached AFTER someone else's name (never your own!)", "さん", "vocab"),
            brk("の", "no", "of / 's (noun glue)", "A の B = B of A (e.g. にほん の がくせい)", "の", "grammar"),
            brk("あなた", "anata", "you (use rarely — prefer names!)", "prefer Name + さん", "あなた", "vocab"),
        ],
        "blueprint": {
            "headline": "`です` vs `じゃありません` & Japanese Word Order (`A の B`)",
            "bullets": [
                "Flip any `A は B です` statement negative by swapping `です` -> `じゃありません` (`わたし は がくせい じゃありません` = I am not a student).",
                "Possession/description flips compared to English: `A の B` = **`A's B`** or **`B of A`** (`わたし の なまえ` = my name, `にほん の パン` = Japanese bread).",
                "Politeness tip: never attach `-さん` to your own name, and prefer `Name + さん` over `あなた` (you).",
            ],
            "contrasts": [
                {"left": "がくせい です", "right": "がくせい じゃありません", "note": "am a student vs am not a student", "audioText": "がくせいです。がくせいじゃありません。"},
                {"left": "わたし の なまえ", "right": "にほん の カフェ", "note": "の glues noun 1 onto noun 2 (my name, Japan's café)", "audioText": "わたしのなまえ、にほんのかふぇ"},
            ],
        },
        "builds": [
            bld("tiles", "I am an office worker (not a student).", "わたしはかいしゃいんです", ["わたし", "は", "かいしゃいん", "です"], ["がくせい", "じゃありません"], ["わたしはかいしゃいんです", "わたし は かいしゃいん です"], "topic は + noun + です", "わたし は かいしゃいん です。", {"わたし": "watashi · I", "かいしゃいん": "kaishain · office worker"}),
            bld("tiles", "I am not a teacher.", "わたしはせんせいじゃありません", ["わたし", "は", "せんせい", "じゃありません"], ["です", "か"], ["わたしはせんせいじゃありません", "わたし は せんせい じゃありません"], "swap です -> じゃありません", "わたし は せんせい じゃありません。", {"せんせい": "sensei · teacher", "じゃありません": "ja arimasen · am not"}),
            bld("tiles", "This is my coffee.", "これはわたしのコーヒーです", ["これ", "は", "わたし", "の", "コーヒー", "です"], ["がくせい", "か"], ["これはわたしのコーヒーです", "これ は わたし の コーヒー です"], "わたしの = my", "これ は わたし の コーヒー です。", {"の": "no · 's / of"}),
            bld("text", "Type in Japanese: 'I am an Indian person' (watashi wa indojin desu)", "わたしはいんどじんです", ["わたし", "は", "いんどじん", "です"], [], ["わたしはいんどじんです", "わたし は いんどじん です"], "いんど + じん", "わたしはいんどじんです。", {"いんどじん": "indojin · Indian person"}),
            bld("text", "Type in Japanese: 'Are you a student?' (anata wa gakusei desu ka)", "あなたはがくせいですか", ["あなた", "は", "がくせい", "です", "か"], [], ["あなたはがくせいですか", "あなた は がくせい です か"], "add か at the end", "あなたはがくせいですか？", {"がくせい": "gakusei · student"}),
        ],
        "dialogue": {
            "title": "First Meetup",
            "plays": 1,
            "turns": [
                turn("さとう", "かいしゃいん です か。", ["かいしゃいん", "です", "か"], "Are you an office worker?"),
                turn("ロタシュ", "はい、わたし は かいしゃいん です。いんどじん です。", ["はい", "わたし", "は", "かいしゃいん", "です", "いんどじん", "です"], "Yes, I'm an office worker. I am Indian."),
                turn("さとう", "わたし は がくせい です。せんせい じゃありません。", ["わたし", "は", "がくせい", "です", "せんせい", "じゃありません"], "I am a student, not a teacher."),
            ],
            "questions": [
                qst("What is Speaker B's job?", ["Teacher (せんせい)", "Office worker (かいしゃいん)", "Student (がくせい)"], 1, "はい、わたし は かいしゃいん です。"),
                qst("Is Speaker A a teacher?", ["Yes", "No, Speaker A is a student", "They work at a hotel"], 1, "わたし は がくせい です。せんせい じゃありません。"),
            ],
        },
        "checkout": {
            "scenario": "Introduce yourself at a language meetup.",
            "promptEn": "Say: 'I am Indian, I am an office worker, I am not a teacher.'",
            "tokens": ["わたし", "は", "いんどじん", "です", "かいしゃいん", "です", "せんせい", "じゃありません"],
            "distractors": ["ねこ", "か"],
            "accepted": ["わたしはいんどじんです かいしゃいんです せんせいじゃありません", "わたしはいんどじんです。かいしゃいんです。せんせいじゃありません。"],
            "sample": "わたしはいんどじんです。かいしゃいんです。せんせいじゃありません。",
            "hint": "わたしはいんどじんです + かいしゃいんです + せんせいじゃありません",
            "gloss": {},
        },
    },
]

JP_UNITS.extend([
    {
        "id": "jp-n5-2",
        "lang": "jp",
        "level": "N5",
        "ord": 5,
        "chapter": "Chapter 1 · Pure-Kana Foundations (Zero Kanji Overload)",
        "title": "Ordering & Pointing (`を + ください`, `それ・あれ`, `いくら`)",
        "subtitle": "Order items at a café/shop politely and ask what something is or how much it costs.",
        "estMin": 7,
        "ltTracks": [],
        "bricks": [
            brk("それ", "sore", "that (near you)", "これ / それ / あれ / どれ", "それ", "vocab"),
            brk("あれ", "are", "that over there", "far from both", "あれ", "vocab"),
            brk("どれ", "dore", "which one?", "どれですか", "どれ", "vocab"),
            brk("を", "o (object)", "direct object marker", "written を (wo), pronounced 'o'", "みずをください", "grammar"),
            brk("ください", "kudasai", "please give me", "Item + を + ください", "ください", "grammar"),
            brk("おねがいします", "onegaishimasu", "please (request)", "even more polite at shops", "おねがいします", "vocab"),
            brk("いくら", "ikura", "how much?", "これはいくらですか", "いくら", "vocab"),
            brk("すみません", "sumimasen", "excuse me / sorry", "use to call staff or apologize", "すみません", "vocab"),
            brk("ありがとうございます", "arigatou gozaimasu", "thank you very much", "polite thank you", "ありがとうございます", "vocab"),
            brk("と", "to", "and (listing nouns)", "A と B = A and B", "と", "grammar"),
            brk("も", "mo", "also / too", "replaces は or を!", "も", "grammar"),
        ],
        "blueprint": {
            "headline": "Pointing Triangle (`こ・そ・あ・ど`) & Object Marker `を`",
            "bullets": [
                "`これ` (near me), `それ` (near you), `あれ` (over there), `どれ` (which?). Same 4-way grid works everywhere in Japanese!",
                "Japanese puts the object FIRST, tagged with `を` (`o`), and the action LAST: `コーヒー を ください` = `'Coffee (object) please give'`.",
                "Never put `は + も` together — `も` (also) replaces `は`: `わたし も がくせい です` (I'm ALSO a student).",
            ],
            "contrasts": [
                {"left": "これ は みず です", "right": "みず を ください", "note": "Topic は ('As for this') vs Object を ('Please give water')", "audioText": "これはみずです。みずをください。"},
                {"left": "それ は いくら ですか", "right": "あれ は どれ ですか", "note": "that near you vs that over there", "audioText": "それはいくらですか。"},
            ],
        },
        "builds": [
            bld("tiles", "Water, please.", "みずをください", ["みず", "を", "ください"], ["は", "おちゃ"], ["みずをください", "みず を ください"], "item + を + ください", "みず を ください。", {"を": "o · object marker", "ください": "kudasai · please give me"}),
            bld("tiles", "Excuse me, coffee and bread, please.", "すみません、コーヒーとパンをおねがいします", ["すみません", "コーヒー", "と", "パン", "を", "おねがいします"], ["も", "か"], ["すみませんコーヒーとパンをおねがいします", "すみません、コーヒーとパンをおねがいします"], "と links two nouns", "すみません、コーヒー と パン を おねがいします。", {"すみません": "sumimasen · excuse me", "と": "to · and", "おねがいします": "onegaishimasu · please"}),
            bld("tiles", "How much is that (near you)?", "それはいくらですか", ["それ", "は", "いくら", "です", "か"], ["これ", "どれ"], ["それはいくらですか", "それ は いくら です か"], "それ = near listener", "それ は いくら です か？", {"それ": "sore · that", "いくら": "ikura · how much"}),
            bld("text", "Type in Japanese: 'I am a student too' (watashi mo gakusei desu)", "わたしもがくせいです", ["わたし", "も", "がくせい", "です"], [], ["わたしもがくせいです", "わたし も がくせい です"], "も replaces は", "わたしもがくせいです。", {"も": "mo · also"}),
            bld("text", "Type in Japanese: 'Which one is sushi?' (sushi wa dore desu ka)", "すしはどれですか", ["すし", "は", "どれ", "です", "か"], [], ["すしはどれですか", "すし は どれ です か"], "topic + は + どれ + です + か", "すしはどれですか？", {"どれ": "dore · which one"}),
        ],
        "dialogue": {
            "title": "At the Café Register",
            "plays": 1,
            "turns": [
                turn("あなた", "すみません、あれ は いくら です か。", ["すみません", "あれ", "は", "いくら", "です", "か"], "Excuse me, how much is that over there?"),
                turn("店員", "コーヒー と パン です か。", ["コーヒー", "と", "パン", "です", "か"], "The coffee and bread?"),
                turn("あなた", "はい、それ を ください。みず も おねがいします。", ["はい", "それ", "を", "ください", "みず", "も", "おねがいします"], "Yes, please give me that. Water too, please."),
                turn("店員", "ありがとうございます。", ["ありがとうございます"], "Thank you very much."),
            ],
            "questions": [
                qst("What did the customer ask the price of?", ["Green tea", "That item over there (あれ)", "A ticket"], 1, "あれ は いくら です か。"),
                qst("What extra drink did they add at the end?", ["Beer (ビール)", "Water (みず)", "Coffee"], 1, "'みず も おねがいします。'"),
            ],
        },
        "checkout": {
            "scenario": "Order at a café counter in Tokyo politely.",
            "promptEn": "Say: 'Excuse me, coffee and tea, please. Thank you very much.'",
            "tokens": ["すみません", "コーヒー", "と", "おちゃ", "を", "ください", "ありがとうございます"],
            "distractors": ["いくら", "あれ"],
            "accepted": ["すみません コーヒーとおちゃをください ありがとうございます", "すみません、コーヒーとおちゃをください。ありがとうございます。"],
            "sample": "すみません、コーヒーとおちゃをください。ありがとうございます。",
            "hint": "すみません + コーヒー と おちゃ を ください + ありがとうございます",
            "gloss": {},
        },
    },
    {
        "id": "jp-n5-3",
        "lang": "jp",
        "level": "N5",
        "ord": 6,
        "chapter": "Chapter 2 · Kanji Unlocked From Known Words + Space",
        "title": "Sound-Before-Kanji I: `一 二 三 五 百 千 円 水 人`",
        "subtitle": "Swap Kanji onto words you ALREADY know (`みず -> 水`, `えん -> 円`) and read real ¥ prices.",
        "estMin": 7,
        "ltTracks": [],
        "bricks": [
            brk("水", "みず (mizu)", "water", "pictorial flowing river! Already learned as みず", "みず", "kanji"),
            brk("円", "えん (en)", "yen (¥)", "price unit! e.g. 百円", "えん", "kanji"),
            brk("人", "ひと / じん", "person / nationality suffix", "にっぽんじん / いんどじん -> 日本人", "ひと", "kanji", ["人", "にほん人"]),
            brk("一", "いち (ichi)", "one", "1 horizontal stroke", "いち", "kanji"),
            brk("二", "に (ni)", "two", "2 horizontal strokes", "に", "kanji"),
            brk("三", "さん (san)", "three", "3 horizontal strokes", "さん", "kanji", ["三", "三百"]),
            brk("五", "ご (go)", "five", "5", "ご", "kanji"),
            brk("百", "ひゃく (hyaku)", "hundred (100)", "100 yen = 百円; 300 = 三百", "ひゃく", "kanji", ["百", "百円", "三百円"]),
            brk("千", "せん (sen)", "thousand (1,000)", "1,000 yen = 千円", "せん", "kanji", ["千", "千円"]),
            brk("五百円", "ごひゃくえん", "500 yen", "五 (5) + 百 (100) + 円 (yen)", "ごひゃくえん", "vocab"),
            brk("二百円", "にひゃくえん", "200 yen", "二 (2) + 百 (100) + 円", "にひゃくえん", "vocab"),
        ],
        "blueprint": {
            "headline": "The Golden Kanji Rule: Sound First, Character Second",
            "bullets": [
                "You already know the spoken word `みず` (water). Now your brain just attaches ONE visual badge to it: **`水`**.",
                "Japanese prices stack clean building blocks: `百円` = 100 yen (`ひゃくえん`), `五百円` = 500 yen (`ごひゃくえん`), `千円` = 1,000 yen (`せんえん`).",
                "Watch the sound shift on 300: `三` (san) + `百` (hyaku) softens into **`三百円`** (`さんびゃくえん`).",
            ],
            "contrasts": [
                {"left": "百円 (100 yen)", "right": "三百円 (300 yen)", "note": "hyaku vs sanbyaku (b-sound blending!)", "audioText": "ひゃくえん、さんびゃくえん"},
                {"left": "五百円 (500 yen)", "right": "千円 (1,000 yen)", "note": "Japan's classic coin vs paper note", "audioText": "ごひゃくえん、せんえん"},
            ],
        },
        "builds": [
            bld("tiles", "Water, please. (using Kanji 水)", "水をください", ["水", "を", "ください"], ["円", "千"], ["水をください", "水 を ください"], "みず -> 水", "水 を ください。", {"水": "みず · water"}),
            bld("tiles", "This is 500 yen.", "これは五百円です", ["これ", "は", "五百円", "です"], ["千円", "二百円"], ["これは五百円です", "これ は 五百円 です"], "五百円 = 500 yen", "これ は 五百円 です。", {"五百円": "ごひゃくえん · ¥500"}),
            bld("tiles", "Sushi is 1,000 yen, bread is 200 yen.", "すしは千円です パンは二百円です", ["すし", "は", "千円", "です", "パン", "は", "二百円", "です"], ["三百円", "百円"], ["すしは千円ですパンは二百円です", "すしは千円です パンは二百円です"], "千 = 1000, 二百 = 200", "すしは千円です。パンは二百円です。", {"千円": "せんえん · ¥1,000", "二百円": "にひゃくえん · ¥200"}),
            bld("text", "Type in Japanese: 'How much is water?' (mizu wa ikura desu ka, use 水)", "水はいくらですか", ["水", "は", "いくら", "です", "か"], [], ["水はいくらですか", "水 は いくら です か"], "水 + は + いくら + です + か", "水はいくらですか？", {"水": "みず · water"}),
            bld("text", "Type in Japanese: 'That over there is 100 yen' (are wa hyakuen desu, use 百円)", "あれは百円です", ["あれ", "は", "百円", "です"], [], ["あれは百円です", "あれ は 百円 です"], "百円 = 100 yen", "あれは百円です。", {"百円": "ひゃくえん · ¥100"}),
        ],
        "dialogue": {
            "title": "Konbini Price Check",
            "plays": 1,
            "turns": [
                turn("客", "すみません、水 は いくら です か。", ["すみません", "水", "は", "いくら", "です", "か"], "Excuse me, how much is the water?"),
                turn("店員", "百円 です。パン は 二百円 です。", ["百円", "です", "パン", "は", "二百円", "です"], "It's 100 yen. Bread is 200 yen."),
                turn("客", "すみません、水 と パン を ください。", ["すみません", "水", "と", "パン", "を", "ください"], "Excuse me, water and bread, please."),
            ],
            "questions": [
                qst("How much does the water cost?", ["100 yen (百円)", "200 yen (二百円)", "500 yen (五百円)"], 0, "店員 says: '百円 です。'"),
                qst("What is the total cost of water + bread?", ["200 yen", "300 yen (三百円)", "1,000 yen"], 1, "100 yen + 200 yen = 300 yen!"),
            ],
        },
        "checkout": {
            "scenario": "Ask how much the ticket is and respond with 1,000 yen.",
            "promptEn": "Say: 'Excuse me, how much is the ticket? 1,000 yen? This, please.'",
            "tokens": ["すみません", "チケット", "は", "いくら", "です", "か", "千円", "です", "か", "これ", "を", "ください"],
            "distractors": ["五百円", "水"],
            "accepted": ["すみません チケットはいくらですか 千円ですか これをください", "すみません、チケットはいくらですか。千円ですか。これをください。"],
            "sample": "すみません、チケットはいくらですか。千円ですか。これをください。",
            "hint": "すみません チケットはいくらですか + 千円ですか + これをください",
            "gloss": {},
        },
    },
    {
        "id": "jp-n5-4",
        "lang": "jp",
        "level": "N5",
        "ord": 7,
        "chapter": "Chapter 2 · Kanji Unlocked From Known Words + Space",
        "title": "Location & Existence (`ここ / そこ` + `あります / います`)",
        "subtitle": "Ask where the station/restroom is and distinguish living beings (`います`) from objects (`あります`).",
        "estMin": 8,
        "ltTracks": [],
        "bricks": [
            brk("ここ", "koko", "here (near me)", "これ -> ここ (places!)", "ここ", "vocab"),
            brk("そこ", "soko", "there (near you)", "それ -> そこ", "そこ", "vocab"),
            brk("あそこ", "asoko", "over there", "あれ -> あそこ", "あそこ", "vocab"),
            brk("どこ", "doko", "where?", "どれ -> どこ", "どこ", "vocab"),
            brk("に", "ni", "at / in (location of existence)", "marked before あります / います", "ここに", "grammar"),
            brk("が", "ga", "subject marker (exists/new focus)", "Place に Thing が あります", "が", "grammar"),
            brk("あります", "arimasu", "there is / exists (things/places)", "objects, buildings, plants", "あります", "grammar", ["あります", "ありません"]),
            brk("います", "imasu", "there is / exists (people/animals)", "living things ONLY!", "います", "grammar", ["います", "いません"]),
            brk("えき", "eki", "train station", "え き", "えき", "vocab"),
            brk("へや", "heya", "room", "へ や", "へや", "vocab"),
            brk("みせ", "mise", "shop / store", "み せ", "みせ", "vocab"),
        ],
        "blueprint": {
            "headline": "`あります` (Things) vs `います` (Living Creatures)",
            "bullets": [
                "Japanese splits 'there is' in two: inanimate objects & places (`トイレ`, `えき`, `水`) ALWAYS use `あります` / negative `ありません`. People & animals (`せんせい`, `ねこ`, `人`) ALWAYS use `います` / `いません`.",
                "Standard location formula: **[Place] に [Thing] が あります / います** (`ここ に カフェ が あります` = There's a café here).",
                "Notice the `こ・そ・あ・ど` parallel: `これ/それ/あれ/どれ` (things) -> `ここ/そこ/あそこ/どこ` (places)!",
            ],
            "contrasts": [
                {"left": "水 が あります", "right": "ねこ が います", "note": "Non-living water (あります) vs living cat (います)", "audioText": "みずがあります。ねこがいます。"},
                {"left": "トイレ は どこ です か", "right": "あそこ に あります", "note": "Asking 'where?' -> 'It's over there'", "audioText": "トイレはどこですか。あそこにあります。"},
            ],
        },
        "builds": [
            bld("tiles", "Where is the restroom?", "トイレはどこですか", ["トイレ", "は", "どこ", "です", "か"], ["ここ", "に"], ["トイレはどこですか", "トイレ は どこ です か"], "place + は + どこ + です + か", "トイレ は どこ です か？", {"どこ": "doko · where"}),
            bld("tiles", "The station is over there.", "えきはあそこです", ["えき", "は", "あそこ", "です"], ["そこ", "どこ"], ["えきはあそこです", "えき は あそこ です"], "えき = station", "えき は あそこ です。", {"えき": "eki · station", "あそこ": "asoko · over there"}),
            bld("tiles", "There is a café in the station.", "えきにカフェがあります", ["えき", "に", "カフェ", "が", "あります"], ["います", "を"], ["えきにカフェがあります", "えき に カフェ が あります"], "place に + non-living が + あります", "えき に カフェ が あります。", {"に": "ni · at/in", "が": "ga · subject", "あります": "arimasu · exists (thing)"}),
            bld("text", "Type in Japanese: 'There is a cat in the room' (heya ni neko ga imasu)", "へやにねこがいます", ["へや", "に", "ねこ", "が", "います"], [], ["へやにねこがいます", "へや に ねこ が います"], "ねこ is alive -> います!", "へやにねこがいます。", {"へや": "heya · room", "います": "imasu · exists (living)"}),
            bld("text", "Type in Japanese: 'There isn't any water here' (koko ni mizu ga arimasen, use 水)", "ここに水がありません", ["ここ", "に", "水", "が", "ありません"], [], ["ここに水がありません", "ここ に 水 が ありません"], "negative of あります -> ありません", "ここに水がありません。", {"ありません": "arimasen · doesn't exist"}),
        ],
        "dialogue": {
            "title": "Asking for the Station & Shop",
            "plays": 1,
            "turns": [
                turn("旅行者", "すみません、えき は どこ です か。", ["すみません", "えき", "は", "どこ", "です", "か"], "Excuse me, where is the station?"),
                turn("店員", "えき は あそこ です。ここ に カフェ が あります。", ["えき", "は", "あそこ", "です", "ここ", "に", "カフェ", "が", "あります"], "The station is over there. There is a café right here."),
                turn("旅行者", "えき に みせ が あります か。", ["えき", "に", "みせ", "が", "あります", "か"], "Are there shops in the station?"),
                turn("店員", "はい、あります。", ["はい", "あります"], "Yes, there are."),
            ],
            "questions": [
                qst("Where is the station?", ["Right here (ここ)", "Over there (あそこ)", "Near the listener (そこ)"], 1, "'えき は あそこ です。'"),
                qst("Are there shops inside the station?", ["Yes", "No", "Not mentioned"], 0, "店員 confirms: 'はい、あります。'"),
            ],
        },
        "checkout": {
            "scenario": "Ask a hotel receptionist where the restroom is and whether there is a shop nearby.",
            "promptEn": "Say: 'Excuse me, where is the restroom? Is there a shop here?'",
            "tokens": ["すみません", "トイレ", "は", "どこ", "です", "か", "ここ", "に", "みせ", "が", "あります", "か"],
            "distractors": ["います", "あそこ"],
            "accepted": ["すみません トイレはどこですか ここにみせがありますか", "すみません、トイレはどこですか。ここにみせがありますか。"],
            "sample": "すみません、トイレはどこですか。ここにみせがありますか。",
            "hint": "すみません トイレはどこですか + ここにみせがありますか",
            "gloss": {},
        },
    },
    {
        "id": "jp-n5-5",
        "lang": "jp",
        "level": "N5",
        "ord": 8,
        "chapter": "Chapter 3 · Polite Verbs, Time & Daily Actions",
        "title": "Polite Action Verbs (`-ます / -ません`) & Destination (`へ / に`)",
        "subtitle": "Say what you go to, eat, drink, see, and do in polite everyday Japanese.",
        "estMin": 8,
        "ltTracks": [],
        "bricks": [
            brk("いきます", "ikimasu", "go / will go", "行く (-ます form)", "いきます", "grammar", ["いきます", "いきません"]),
            brk("きます", "kimasu", "come / will come", "来る (-ます form)", "きます", "grammar", ["きます", "きません"]),
            brk("かえります", "kaerimasu", "return / go home", "帰る", "かえります", "grammar", ["かえります", "かえりません"]),
            brk("たべます", "tabemasu", "eat", "食べる (takes を object!)", "たべます", "grammar", ["たべます", "たべません"]),
            brk("のみます", "nomimasu", "drink", "飲む (takes を object!)", "のみます", "grammar", ["のみます", "のみません"]),
            brk("みます", "mimasu", "watch / look at / see", "見る", "みます", "grammar", ["みます", "みません"]),
            brk("します", "shimasu", "do / play", "する", "します", "grammar", ["します", "しません"]),
            brk("へ", "e (direction)", "toward / to (destination)", "written へ (he), pronounced 'e' ONLY as particle!", "えきへ", "grammar"),
            brk("うち", "uchi", "home / house", "うち へ かえります", "うち", "vocab"),
            brk("かいしゃ", "kaisha", "company / office", "かいしゃ へ いきます", "かいしゃ", "vocab"),
            brk("がっこう", "gakkou", "school", "がっこう", "がっこう", "vocab"),
        ],
        "blueprint": {
            "headline": "Verbs ALWAYS Sit at the End — And Cover Both Present & Future!",
            "bullets": [
                "`いきます` covers BOTH `'I go'` (habit) AND `'I'm going / will go'` (future). Flip negative cleanly: `-ます` -> `-ません` (`たべません` = won't eat / don't eat).",
                "Remember the final hidden reading particle: **`へ`** (`he`) is always pronounced **`e`** when pointing toward a destination (`えき へ いきます`).",
                "Action targets (`パン`, `コーヒー`) take `を`, while destinations (`うち`, `えき`, `にほん`) take `へ` or `に`.",
            ],
            "contrasts": [
                {"left": "たべます", "right": "たべません", "note": "eat / will eat vs don't eat / won't eat", "audioText": "たべます。たべません。"},
                {"left": "うち へ かえります", "right": "コーヒー を のみます", "note": "Destination uses へ ('e'); Object uses を ('o')", "audioText": "うちへかえります。コーヒーをのみます。"},
            ],
        },
        "builds": [
            bld("tiles", "I eat bread.", "わたしはパンをたべます", ["わたし", "は", "パン", "を", "たべます"], ["のみます", "へ"], ["わたしはパンをたべます", "わたし は パン を たべます"], "topic は + object を + verb", "わたし は パン を たべます。", {"を": "o · object marker", "たべます": "tabemasu · eat"}),
            bld("tiles", "I am going to Japan.", "わたしはにほんへいきます", ["わたし", "は", "にほん", "へ", "いきます"], ["を", "かえります"], ["わたしはにほんへいきます", "わたし は にほん へ いきます"], "destination + へ + いきます", "わたし は にほん へ いきます。", {"へ": "e · toward", "いきます": "ikimasu · go"}),
            bld("tiles", "I won't drink beer.", "ビールをのみません", ["ビール", "を", "のみません"], ["のみます", "たべません"], ["ビールをのみません", "ビール を のみません"], "ます -> ません for negative", "ビール を のみません。", {"のみません": "nomimasen · don't/won't drink"}),
            bld("text", "Type in Japanese: 'I go home' (uchi e kaerimasu)", "うちへかえります", ["うち", "へ", "かえります"], [], ["うちへかえります", "うち へ かえります"], "うち + へ + かえります", "うちへかえります。", {"うち": "uchi · home", "かえります": "kaerimasu · return home"}),
            bld("text", "Type in Japanese: 'Are you going to the company/office?' (kaisha e ikimasu ka)", "かいしゃへいきますか", ["かいしゃ", "へ", "いきます", "か"], [], ["かいしゃへいきますか", "かいしゃ へ いきます か"], "add か at end", "かいしゃへいきますか？", {"かいしゃ": "kaisha · office/company"}),
        ],
        "dialogue": {
            "title": "Morning Commute",
            "plays": 1,
            "turns": [
                turn("A", "かいしゃ へ いきます か。", ["かいしゃ", "へ", "いきます", "か"], "Are you going to the office?"),
                turn("B", "いいえ、いきません。がっこう へ いきます。", ["いいえ", "いきません", "がっこう", "へ", "いきます"], "No, I'm not. I'm going to school."),
                turn("A", "わたし は コーヒー を のみます。", ["わたし", "は", "コーヒー", "を", "のみます"], "I drink coffee."),
            ],
            "questions": [
                qst("Where is Speaker B going?", ["To the company (かいしゃ)", "To school (がっこう)", "Back home (うち)"], 1, "'いいえ、いきません。がっこう へ いきます。'"),
                qst("Does Speaker B go to the office?", ["Yes", "No (いきません)", "Only tomorrow"], 1, "いいえ、いきません。"),
            ],
        },
        "checkout": {
            "scenario": "Say where you're heading and what you won't eat today.",
            "promptEn": "Say: 'I am going to the station. I won't eat sushi.'",
            "tokens": ["えき", "へ", "いきます", "すし", "を", "たべません"],
            "distractors": ["うち", "のみます"],
            "accepted": ["えきへいきます すしをたべません", "えきへいきます。すしをたべません。"],
            "sample": "えきへいきます。すしをたべません。",
            "hint": "えき へ いきます + すし を たべません",
            "gloss": {},
        },
    },
    {
        "id": "jp-n5-6",
        "lang": "jp",
        "level": "N5",
        "ord": 9,
        "chapter": "Chapter 3 · Polite Verbs, Time & Daily Actions",
        "title": "Action Place (`で`), Invitations (`〜ませんか`) & Transport",
        "subtitle": "Distinguish `に` (existence) from `で` (action stage), and invite someone nicely.",
        "estMin": 8,
        "ltTracks": [],
        "bricks": [
            brk("で", "de", "at (action stage) / by (transport)", "カフェ で たべます; バス で いきます", "カフェで", "grammar"),
            brk("いきませんか", "ikimasen ka", "won't you go? (polite invite)", "negative question = gentle invite!", "いきませんか", "grammar"),
            brk("いきましょう", "ikimashou", "let's go!", "eager 'let's...' form", "いきましょう", "grammar"),
            brk("たべませんか", "tabemasen ka", "won't you eat (with me)?", "polite invite", "たべませんか", "grammar"),
            brk("たべましょう", "tabemashou", "let's eat!", "reply to invite", "たべましょう", "grammar"),
            brk("のみませんか", "nomimasen ka", "won't you drink...?", "polite invite", "のみませんか", "grammar"),
            brk("きょう", "kyou", "today", "き ょ う (long kyou)", "きょう", "vocab"),
            brk("あした", "ashita", "tomorrow", "no に needed on relative days!", "あした", "vocab"),
            brk("まいにち", "mainichi", "every day", "ま い に ち", "まいにち", "vocab"),
            brk("ともだち", "tomodachi", "friend", "ともだち と = with a friend", "ともだち", "vocab"),
            brk("でんしゃ", "densha", "train", "でんしゃ で いきます", "でんしゃ", "vocab"),
            brk("ひとりで", "hitori de", "alone / by oneself", "takes no extra で", "ひとりで", "vocab"),
        ],
        "blueprint": {
            "headline": "`に` (Where It Sits) vs `で` (Where You DO Something) + Polite Invites",
            "bullets": [
                "`えき に カフェ が あります` uses **`に`** because the café just *exists* there. `カフェ で コーヒー を のみます` uses **`で`** because drinking is an *action happening* at that stage!",
                "`で` also marks your **tool or vehicle**: `でんしゃ で いきます` (go BY train), `バス で かえります` (go home BY bus).",
                "`〜ませんか` ('Won't you...?') is the polite way to invite someone without putting pressure on them; `〜ましょう` accepts (`Let's...!`).",
            ],
            "contrasts": [
                {"left": "カフェ に います", "right": "カフェ で たべます", "note": "Existence takes に vs Action stage takes で!", "audioText": "カフェにいます。カフェでたべます。"},
                {"left": "いきませんか", "right": "いきましょう", "note": "Gentle invite ('won't you go?') vs enthusiastic ('let's go!')", "audioText": "いきませんか。いきましょう。"},
            ],
        },
        "builds": [
            bld("tiles", "I go to the office by train every day.", "まいにちでんしゃでかいしゃへいきます", ["まいにち", "でんしゃ", "で", "かいしゃ", "へ", "いきます"], ["バス", "に"], ["まいにちでんしゃでかいしゃへいきます", "まいにち でんしゃ で かいしゃ へ いきます"], "vehicle + で", "まいにち でんしゃ で かいしゃ へ いきます。", {"まいにち": "every day", "でんしゃ": "train", "で": "by"}),
            bld("tiles", "I eat sushi at a café with a friend.", "ともだちとカフェですしをたべます", ["ともだち", "と", "カフェ", "で", "すし", "を", "たべます"], ["に", "ひとりで"], ["ともだちとカフェですしをたべます", "ともだち と カフェ で すし を たべます"], "person + と; action place + で", "ともだち と カフェ で すし を たべます。", {"ともだち": "friend"}),
            bld("tiles", "Won't you drink coffee tomorrow?", "あしたコーヒーをのみませんか", ["あした", "コーヒー", "を", "のみませんか"], ["のみます", "きょう"], ["あしたコーヒーをのみませんか", "あした コーヒー を のみませんか"], "あした needs no に", "あした コーヒー を のみませんか？", {"あした": "tomorrow", "のみませんか": "won't you drink?"}),
            bld("text", "Type in Japanese: 'Let's go to Japan!' (nihon e ikimashou)", "にほんへいきましょう", ["にほん", "へ", "いきましょう"], [], ["にほんへいきましょう", "にほん へ いきましょう"], "いきましょう = let's go", "にほんへいきましょう！", {"いきましょう": "let's go"}),
            bld("text", "Type in Japanese: 'Today I'll eat alone' (kyou hitori de tabemasu)", "きょうひとりでたべます", ["きょう", "ひとりで", "たべます"], [], ["きょうひとりでたべます", "きょう ひとりで たべます"], "きょう + ひとりで + たべます", "きょうひとりでたべます。", {"きょう": "today", "ひとりで": "alone"}),
        ],
        "dialogue": {
            "title": "Lunch Invitation",
            "plays": 1,
            "turns": [
                turn("さとう", "きょう、カフェ で パン を たべませんか。", ["きょう", "カフェ", "で", "パン", "を", "たべませんか"], "Won't you eat bread at the café today?"),
                turn("あなた", "はい、たべましょう！ともだち も いきます か。", ["はい", "たべましょう", "ともだち", "も", "いきます", "か"], "Yes, let's eat! Is your friend going too?"),
                turn("さとう", "いいえ、ともだち は きません。でんしゃ で いきます か。", ["いいえ", "ともだち", "は", "きません", "でんしゃ", "で", "いきます", "か"], "No, my friend isn't coming. Shall we go by train?"),
            ],
            "questions": [
                qst("How did Speaker A invite the listener?", ["With たべませんか", "With あります", "With ください"], 0, "カフェ で パン を たべませんか。"),
                qst("Is the friend coming along?", ["Yes, by bus", "No (きません)", "Later tonight"], 1, "いいえ、ともだち は きません。"),
            ],
        },
        "checkout": {
            "scenario": "Invite a friend to go to Tokyo / Japan or a restaurant together by train.",
            "promptEn": "Say: 'Tomorrow, won't you go to the station by train with me (together)? Let's eat sushi!'",
            "tokens": ["あした", "でんしゃ", "で", "えき", "へ", "いきませんか", "すし", "を", "たべましょう"],
            "distractors": ["ひとりで", "に"],
            "accepted": ["あしたでんしゃでえきへいきませんか すしをたべましょう", "あした でんしゃ で えき へ いきませんか すし を たべましょう"],
            "sample": "あした、でんしゃでえきへいきませんか。すしをたべましょう！",
            "hint": "あした でんしゃ で えき へ いきませんか + すし を たべましょう",
            "gloss": {},
        },
    },
    {
        "id": "jp-n5-7",
        "lang": "jp",
        "level": "N5",
        "ord": 10,
        "chapter": "Chapter 3 · Polite Verbs, Time & Daily Actions",
        "title": "Time (`いま何時`) & Sound-Before-Kanji II: `日本 駅 行 食 飲 見`",
        "subtitle": "Tell hours on the clock and swap Kanji onto every daily verb & noun you already know.",
        "estMin": 8,
        "ltTracks": [],
        "bricks": [
            brk("いま", "ima", "now", "いま なんじ ですか", "いま", "vocab"),
            brk("なんじ", "nanji", "what time?", "何時", "なんじ", "vocab"),
            brk("ごぜん", "gozen", "a.m. (morning)", "ごぜん + time", "ごぜん", "vocab"),
            brk("ごご", "gogo", "p.m. (afternoon/evening)", "ごご + time", "ごご", "vocab"),
            brk("一時", "いちじ (ichiji)", "1 o'clock", "一 + 時", "いちじ", "kanji", ["一時", "二時", "三時", "五時"]),
            brk("はん", "han", "half past (:30)", "一時 はん = 1:30", "いちじはん", "vocab"),
            brk("日本", "にほん (nihon)", "Japan", "replaces にほん! 日本人 / 日本語", "にほん", "kanji", ["日本", "日本人"]),
            brk("日本語", "にほんご (nihongo)", "Japanese language", "語 = language", "にほんご", "kanji"),
            brk("駅", "えき (eki)", "train station", "replaces えき!", "えき", "kanji"),
            brk("行きます", "いきます (ikimasu)", "go", "replaces いきます! neg: 行きません", "いきます", "kanji", ["行きます", "行きません"]),
            brk("食べます", "たべます (tabemasu)", "eat", "replaces たべます! neg: 食べません", "たべます", "kanji", ["食べます", "食べません", "食べませんか"]),
            brk("飲みます", "のみます (nomimasu)", "drink", "replaces のみます! neg: 飲みません", "のみます", "kanji", ["飲みます", "飲みません"]),
            brk("見ます", "みます (mimasu)", "see / watch", "replaces みます!", "みます", "kanji", ["見ます", "見ません"]),
        ],
        "blueprint": {
            "headline": "Upgrading Known Kana -> Real Japanese Kanji + Telling Time (`〜時 + に`)",
            "bullets": [
                "Specific clock times (`一時`, `三時 はん`) take particle **`に`** (`ごご 五時 に 帰ります` / `三時 に 行きます`). Relative words (`きょう`, `あした`, `まいにち`) take NO `に`.",
                "Notice how Kanji shrinks sentences and makes word boundaries pop cleanly: `わたし は えき で すし を たべます` -> `わたし は 駅 で すし を 食べます`!",
            ],
            "contrasts": [
                {"left": "きょう 行きます", "right": "三時 に 行きます", "note": "No に on today/tomorrow; exact clock hours ALWAYS take に!", "audioText": "きょういきます。さんじにいきます。"},
                {"left": "ごぜん (AM)", "right": "ごご (PM)", "note": "gozen comes BEFORE the hour (ごぜん 一時)", "audioText": "ごぜんいちじ、ごごさんじ"},
            ],
        },
        "builds": [
            bld("tiles", "What time is it now?", "いまなんじですか", ["いま", "なんじ", "です", "か"], ["ごご", "に"], ["いまなんじですか", "いま なんじ です か"], "no に on 'now'", "いま なんじ です か？", {"いま": "now", "なんじ": "what time"}),
            bld("tiles", "It is 3:30 PM.", "ごご三時はんです", ["ごご", "三時", "はん", "です"], ["ごぜん", "一時"], ["ごご三時はんです", "ごご 三時 はん です"], "ごご + 三時 + はん", "ごご 三時 はん です。", {"三時": "さんじ · 3 o'clock", "はん": "half past"}),
            bld("tiles", "I go to the station at 5 o'clock.", "五時に駅へ行きます", ["五時", "に", "駅", "へ", "行きます"], ["を", "食べます"], ["五時に駅へ行きます", "五時 に 駅 へ 行きます"], "exact hour takes に; station is 駅", "五時 に 駅 へ 行きます。", {"駅": "えき · station", "行きます": "いきます · go"}),
            bld("text", "Type in Japanese: 'I drink water at 1 o'clock' (using 水, 一時, 飲みます)", "一時に水を飲みます", ["一時", "に", "水", "を", "飲みます"], [], ["一時に水を飲みます", "一時 に 水 を 飲みます"], "一時 に 水 を 飲みます", "一時に水を飲みます。", {"飲みます": "のみます · drink"}),
            bld("text", "Type in Japanese: 'I eat Japanese sushi' (nihon no sushi wo tabemasu, use 日本, 食べます)", "日本のすしを食べます", ["日本", "の", "すし", "を", "食べます"], [], ["日本のすしを食べます", "日本 の すし を 食べます"], "日本 の すし", "日本のすしを食べます。", {"日本": "にほん · Japan", "食べます": "たべます · eat"}),
        ],
        "dialogue": {
            "title": "Setting a Meeting Time",
            "plays": 1,
            "turns": [
                turn("A", "いま なんじ です か。", ["いま", "なんじ", "です", "か"], "What time is it now?"),
                turn("B", "ごぜん 二時 はん です。ごご 三時 に 駅 へ 行きます か。", ["ごぜん", "二時", "はん", "です", "ごご", "三時", "に", "駅", "へ", "行きます", "か"], "It's 2:30 AM. Are you going to the station at 3:00 PM?"),
                turn("A", "はい、駅 で コーヒー を 飲みます。", ["はい", "駅", "で", "コーヒー", "を", "飲みます"], "Yes, I'll drink coffee at the station."),
            ],
            "questions": [
                qst("What time is it right now?", ["2:30 AM (ごぜん二時はん)", "3:00 PM", "5:00 PM"], 0, "ごぜん 二時 はん です。"),
                qst("What will Speaker A do at the station?", ["Go home", "Drink coffee", "Buy a bag"], 1, "駅 で コーヒー を 飲みます。"),
            ],
        },
        "checkout": {
            "scenario": "Say what time you go to the station and eat lunch.",
            "promptEn": "Say: 'Tomorrow at 1 o'clock I go to the station and eat bread at a café.'",
            "tokens": ["あした", "一時", "に", "駅", "へ", "行きます", "カフェ", "で", "パン", "を", "食べます"],
            "distractors": ["ごぜん", "見ます"],
            "accepted": ["あした一時に駅へ行きます カフェでパンを食べます", "あした、一時に駅へ行きます。カフェでパンを食べます。"],
            "sample": "あした、一時に駅へ行きます。カフェでパンを食べます。",
            "hint": "あした 一時 に 駅 へ 行きます + カフェ で パン を 食べます",
            "gloss": {},
        },
    },
    {
        "id": "jp-n5-8",
        "lang": "jp",
        "level": "N5",
        "ord": 11,
        "chapter": "Chapter 4 · Past, Adjectives, Te-Form & N5 Capstone",
        "title": "Past Polite (`-ました / -ませんでした`) & Days of Week",
        "subtitle": "Talk cleanly about yesterday and your weekend in polite past tense.",
        "estMin": 7,
        "ltTracks": [],
        "bricks": [
            brk("きのう", "kinou", "yesterday", "past marker", "きのう", "vocab"),
            brk("行きました", "いきました (ikimashita)", "went", "行きます -> 行きました", "いきました", "grammar", ["行きました", "行きませんでした"]),
            brk("食べました", "たべました (tabemashita)", "ate", "食べます -> 食べました", "たべました", "grammar", ["食べました", "食べませんでした"]),
            brk("飲みました", "のみました (nomimashita)", "drank", "飲みます -> 飲みました", "のみました", "grammar", ["飲みました", "飲みませんでした"]),
            brk("見ました", "みました (mimashita)", "saw / watched", "見ます -> 見ました", "みました", "grammar", ["見ました", "見ませんでした"]),
            brk("しました", "しました (shimashita)", "did", "します -> しました", "しました", "grammar", ["しました", "しませんでした"]),
            brk("でした", "deshita", "was (past of です)", "じゃありませんでした = was not", "でした", "grammar", ["でした", "じゃありませんでした"]),
            brk("どようび", "doyoubi", "Saturday", "optional に", "どようび", "vocab"),
            brk("にちようび", "nichiyoubi", "Sunday", "にちようび", "にちようび", "vocab"),
            brk("えいが", "eiga", "movie", "えいが を 見ました", "えいが", "vocab"),
            brk("すこし", "sukoshi", "a little", "にほんご を すこし", "すこし", "vocab"),
        ],
        "blueprint": {
            "headline": "One Ending Rules Them All: `-ます -> -ました` / `-ません -> -ませんでした`",
            "bullets": [
                "No irregular past surprises! Every polite verb becomes past by changing `-su` -> `-shita`: `行きます -> 行きました` (went), `食べます -> 食べました` (ate).",
                "For negative past ('didn't do'), just glue **`でした`** onto `-ません`: `行きませんでした` (didn't go), `食べませんでした` (didn't eat)!",
                "`です` becomes `でした` (was) / `じゃありませんでした` (wasn't).",
            ],
            "contrasts": [
                {"left": "行きます (will go)", "right": "行きました (went)", "note": "Future/habit vs completed past", "audioText": "いきます。いきました。"},
                {"left": "食べませんでした", "right": "見ませんでした", "note": "-ません + でした = polite 'didn't'", "audioText": "たべませんでした。みませんでした。"},
            ],
        },
        "builds": [
            bld("tiles", "Yesterday I ate sushi.", "きのうすしを食べました", ["きのう", "すし", "を", "食べました"], ["食べます", "食べませんでした"], ["きのうすしを食べました", "きのう すし を 食べました"], "きのう = yesterday -> past ました", "きのう すし を 食べました。", {"きのう": "yesterday", "食べました": "ate"}),
            bld("tiles", "Sunday I watched a movie with a friend.", "にちようびともだちとえいがを見ました", ["にちようび", "ともだち", "と", "えいが", "を", "見ました"], ["見ます", "どようび"], ["にちようびともだちとえいがを見ました", "にちようび ともだち と えいが を 見ました"], "えいが = movie", "にちようび ともだち と えいが を 見ました。", {"にちようび": "Sunday", "えいが": "movie", "見ました": "watched"}),
            bld("tiles", "Yesterday I didn't go to the office.", "きのうかいしゃへ行きませんでした", ["きのう", "かいしゃ", "へ", "行きませんでした"], ["行きました", "行きません"], ["きのうかいしゃへ行きませんでした", "きのう かいしゃ へ 行きませんでした"], "didn't go = 行きませんでした", "きのう かいしゃ へ 行きませんでした。", {"行きませんでした": "didn't go"}),
            bld("text", "Type in Japanese: 'Saturday I drank coffee' (doyoubi koohii wo nomimashita)", "どようびコーヒーを飲みました", ["どようび", "コーヒー", "を", "飲みました"], [], ["どようびコーヒーを飲みました", "どようび コーヒー を 飲みました"], "飲みました = drank", "どようびコーヒーを飲みました。", {"どようび": "Saturday", "飲みました": "drank"}),
            bld("text", "Type in Japanese: 'Yesterday I was not a student' (kinou gakusei ja arimasen deshita)", "きのうがくせいじゃありませんでした", ["きのう", "がくせい", "じゃありませんでした"], [], ["きのうがくせいじゃありませんでした", "きのう がくせい じゃありませんでした"], "じゃありません + でした", "きのうがくせいじゃありませんでした。", {}),
        ],
        "dialogue": {
            "title": "Weekend Check-In",
            "plays": 1,
            "turns": [
                turn("A", "どようび、えいが を 見ました か。", ["どようび", "えいが", "を", "見ました", "か"], "Did you watch a movie on Saturday?"),
                turn("B", "いいえ、見ませんでした。カフェ へ 行きました。", ["いいえ", "見ませんでした", "カフェ", "へ", "行きました"], "No, I didn't. I went to a café."),
                turn("A", "そうですか。わたし は にちようび に すし を 食べました。", ["わたし", "は", "にちようび", "に", "すし", "を", "食べました"], "I ate sushi on Sunday."),
            ],
            "questions": [
                qst("Did Speaker B watch a movie on Saturday?", ["Yes, with a friend", "No (見ませんでした)", "At 3 o'clock"], 1, "いいえ、見ませんでした。"),
                qst("What did Speaker A eat on Sunday?", ["Bread", "Sushi", "Nothing"], 1, "にちようび に すし を 食べました。"),
            ],
        },
        "checkout": {
            "scenario": "Tell a colleague two things about your yesterday.",
            "promptEn": "Say: 'Yesterday I didn't go to the station. I watched a movie at home.'",
            "tokens": ["きのう", "駅", "へ", "行きませんでした", "うち", "で", "えいが", "を", "見ました"],
            "distractors": ["食べました", "きょう"],
            "accepted": ["きのう駅へ行きませんでした うちでえいがを見ました", "きのう、駅へ行きませんでした。うちでえいがを見ました。"],
            "sample": "きのう、駅へ行きませんでした。うちでえいがを見ました。",
            "hint": "きのう 駅 へ 行きませんでした + うち で えいが を 見ました",
            "gloss": {},
        },
    },
    {
        "id": "jp-n5-9",
        "lang": "jp",
        "level": "N5",
        "ord": 12,
        "chapter": "Chapter 4 · Past, Adjectives, Te-Form & N5 Capstone",
        "title": "`い`-Adjectives vs `な`-Adjectives (`高い / 静か / 好き`)",
        "subtitle": "Describe food, places, and prices cleanly — and avoid the #1 N5 adjective conjugation trap.",
        "estMin": 8,
        "ltTracks": [],
        "bricks": [
            brk("大きい", "おおきい (ookii)", "big (い-adj)", "neg: 大きくない / past: 大きかった", "おおきい", "vocab", ["大きい", "大きくない"]),
            brk("小さい", "ちいさい (chiisai)", "small (い-adj)", "neg: 小さくない", "ちいさい", "vocab", ["小さい", "小さくない"]),
            brk("高い", "たかい (takai)", "expensive / tall (い-adj)", "neg: 高くない / past: 高かった", "たかい", "vocab", ["高い", "高くない", "高かった"]),
            brk("やすい", "yasui", "cheap / inexpensive (い-adj)", "やすくない", "やすい", "vocab"),
            brk("おいしい", "oishii", "delicious (い-adj)", "past: おいしかった！", "おいしい", "vocab", ["おいしい", "おいしかった", "おいしくない"]),
            brk("あたらしい", "atarashii", "new (い-adj)", "あたらしくない", "あたらしい", "vocab"),
            brk("しずか", "shizuka", "quiet (な-adj)", "before noun: しずかな + noun!", "しずか", "vocab", ["しずか", "しずかな"]),
            brk("べんり", "benri", "convenient (な-adj)", "before noun: べんりな", "べんり", "vocab", ["べんり", "べんりな"]),
            brk("すき", "suki", "liked / favorite (な-adj)", "takes が! すし が すき です", "すき", "vocab"),
            brk("とても", "totemo", "very", "とても おいしい！", "とても", "vocab"),
        ],
        "blueprint": {
            "headline": "Japanese Has TWO Adjective Families (`い` vs `な`)",
            "bullets": [
                "**`い`-adjectives** (`おいしい`, `高い`, `大きい`) conjugate themselves BEFORE `です`! Chop final `い`: negative = **`〜くない です`** (`高くないです`), past = **`〜かった です`** (`おいしかったです`).",
                "**`な`-adjectives** (`しずか`, `べんり`, `すき`) behave like nouns! Keep `じゃありません` / `でした` at the end (`しずか です`), and insert **`な`** before another noun (`しずか な カフェ`).",
                "Careful: `'I like sushi'` is **`すし が すき です`** (using `が`, NOT `を`)!",
            ],
            "contrasts": [
                {"left": "おいしかった です", "right": "高くない です", "note": "い-adjectives bend the stem (-かった / -くない) before です", "audioText": "おいしかったです。たかくないです。"},
                {"left": "しずか な カフェ", "right": "大きい 駅", "note": "な-adj inserts な before a noun; い-adj snaps right on", "audioText": "しずかなカフェ。おおきいえき。"},
            ],
        },
        "builds": [
            bld("tiles", "This was very delicious!", "これはとてもおいしかったです", ["これ", "は", "とても", "おいしかった", "です"], ["おいしい", "高かった"], ["これはとてもおいしかったです", "これ は とても おいしかった です"], "い -> かった for past", "これ は とても おいしかった です。", {"おいしかった": "was delicious"}),
            bld("tiles", "The coffee is not expensive.", "コーヒーは高くないです", ["コーヒー", "は", "高くない", "です"], ["高い", "じゃありません"], ["コーヒーは高くないです", "コーヒー は 高くない です"], "高い -> 高くない", "コーヒー は 高くない です。", {"高くない": "not expensive"}),
            bld("tiles", "I like quiet cafés.", "しずかなカフェがすきです", ["しずかな", "カフェ", "が", "すき", "です"], ["を", "べんりな"], ["しずかなカフェがすきです", "しずかな カフェ が すき です"], "しずか + な before noun; すき takes が!", "しずかな カフェ が すき です。", {"しずかな": "quiet (な-adj)", "すき": "suki · liked"}),
            bld("text", "Type in Japanese: 'Tokyo / That station is convenient' (eki wa benri desu)", "駅はべんりです", ["駅", "は", "べんり", "です"], [], ["駅はべんりです", "駅 は べんり です"], "べんり + です", "駅はべんりです。", {"べんり": "convenient"}),
            bld("text", "Type in Japanese: 'I like Japanese tea' (nihon no ocha ga suki desu)", "日本のおちゃがすきです", ["日本", "の", "おちゃ", "が", "すき", "です"], [], ["日本のおちゃがすきです", "日本 の おちゃ が すき です"], "が + すき です", "日本のおちゃがすきです。", {"すき": "like"}),
        ],
        "dialogue": {
            "title": "Café Review",
            "plays": 1,
            "turns": [
                turn("A", "駅 の カフェ は しずか です か。", ["駅", "の", "カフェ", "は", "しずか", "です", "か"], "Is the station café quiet?"),
                turn("B", "はい、とても しずか です。べんり です！パン も 高くない です。", ["はい", "とても", "しずか", "です", "べんり", "です", "パン", "も", "高くない", "です"], "Yes, very quiet. It's convenient! Bread isn't expensive either."),
                turn("A", "すし は おいしかった です か。", ["すし", "は", "おいしかった", "です", "か"], "Was the sushi delicious?"),
                turn("B", "はい、とても おいしかった です。", ["はい", "とても", "おいしかった", "です"], "Yes, it was very delicious."),
            ],
            "questions": [
                qst("How does Speaker B describe the café?", ["Noisy and expensive", "Quiet and convenient", "Closed"], 1, "とても しずか です。べんり です。"),
                qst("How was the bread price?", ["Not expensive (高くない)", "1,000 yen", "Very expensive"], 0, "パン も 高くない です。"),
            ],
        },
        "checkout": {
            "scenario": "Describe a restaurant you visited yesterday.",
            "promptEn": "Say: 'This shop is quiet. The coffee was delicious and not expensive!'",
            "tokens": ["みせ", "は", "しずか", "です", "コーヒー", "は", "おいしかった", "です", "高くない", "です"],
            "distractors": ["小さい", "あたらしい"],
            "accepted": ["みせはしずかです コーヒーはおいしかったです 高くないです", "みせはしずかです。コーヒーはおいしかったです。高くないです。"],
            "sample": "みせはしずかです。コーヒーはおいしかったです。高くないです。",
            "hint": "みせはしずかです + コーヒーはおいしかったです + 高くないです",
            "gloss": {},
        },
    },
    {
        "id": "jp-n5-10",
        "lang": "jp",
        "level": "N5",
        "ord": 13,
        "chapter": "Chapter 4 · Past, Adjectives, Te-Form & N5 Capstone",
        "title": "Desire (`〜たい`) & Reasons (`〜から` / `どうして`)",
        "subtitle": "Say what you want to do (`行きたい / 食べたい`) and explain why (`〜から`).",
        "estMin": 7,
        "ltTracks": [],
        "bricks": [
            brk("行きたい", "いきたい (ikitai)", "want to go", "chop -ます -> add たい!", "いきたい", "grammar", ["行きたい", "行きたくない"]),
            brk("食べたい", "たべたい (tabetai)", "want to eat", "食べ(ます) + たい", "たべたい", "grammar", ["食べたい", "食べたくない"]),
            brk("飲みたい", "のみたい (nomitai)", "want to drink", "飲み(ます) + たい", "のみたい", "grammar", ["飲みたい", "飲みたくない"]),
            brk("見たい", "みたい (mitai)", "want to see/watch", "見(ます) + たい", "みたい", "grammar"),
            brk("買いたい", "かいたい (kaitai)", "want to buy", "買い(ます) + たい", "かいたい", "grammar", ["買いたい", "買います"]),
            brk("から", "kara", "because / from", "Reason + から, Result!", "から", "grammar"),
            brk("どうして", "doushite", "why?", "どうして + ... + か", "どうして", "vocab"),
            brk("おかね", "okane", "money", "おかね が ありません", "おかね", "vocab"),
            brk("じかん", "jikan", "time", "じかん が ありません", "じかん", "vocab"),
            brk("でも", "demo", "but / however", "sentence starter 'But...'", "でも", "vocab"),
        ],
        "blueprint": {
            "headline": "Instant Desire: Chop `-ます` and Snap On `-たい です`!",
            "bullets": [
                "You already know polite `-ます` stems (`行き-`, `食べ-`, `飲み-`). Simply swap `-ます` for **`-たい です`** to say `'I want to...'`! Even better: `-たい` conjugates just like an **`い`-adjective** (`行きたくない` = don't want to go).",
                "`[Reason] から、[Result]`: put the reason FIRST with `から` (`じかん が ありません から、行きません` = Because I have no time, I'm not going).",
            ],
            "contrasts": [
                {"left": "日本 へ 行きます", "right": "日本 へ 行きたい です", "note": "I will go vs I want to go", "audioText": "にほんへいきます。にほんへいきたいです。"},
                {"left": "食べたい です", "right": "食べたくない です", "note": "want to eat vs don't want to eat (behaves like い-adj!)", "audioText": "たべたいです。たべたくないです。"},
            ],
        },
        "builds": [
            bld("tiles", "I want to go to Japan.", "日本へ行きたいです", ["日本", "へ", "行きたい", "です"], ["行きます", "見たい"], ["日本へ行きたいです", "日本 へ 行きたい です"], "行き(ます) + たい", "日本 へ 行きたい です。", {"行きたい": "want to go"}),
            bld("tiles", "I want to drink coffee because I am here? No: Because the coffee is delicious, I want to drink it.", "おいしいから飲みたいです", ["おいしい", "から", "飲みたい", "です"], ["でも", "高くない"], ["おいしいから飲みたいです", "おいしい から 飲みたい です"], "reason + から + result", "おいしい から 飲みたい です。", {"から": "because", "飲みたい": "want to drink"}),
            bld("tiles", "I want to buy sushi, but I have no money.", "すしを買いたいです。でも、おかねがありません。", ["すし", "を", "買いたい", "です", "でも", "おかね", "が", "ありません"], ["じかん", "あります"], ["すしを買いたいです でも おかねがありません", "すしを買いたいです。でも、おかねがありません。"], "でも starts contrast clause", "すしを買いたいです。でも、おかねがありません。", {"買いたい": "want to buy", "でも": "but", "おかね": "money"}),
            bld("text", "Type in Japanese: 'Why won't you eat?' (doushite tabemasen ka)", "どうして食べませんか", ["どうして", "食べません", "か"], [], ["どうして食べませんか", "どうして 食べません か"], "どうして + 食べません + か", "どうして食べませんか？", {"どうして": "why"}),
            bld("text", "Type in Japanese: 'Because I don't have time' (jikan ga arimasen kara)", "じかんがありませんから", ["じかん", "が", "ありません", "から"], [], ["じかんがありませんから", "じかん が ありません から"], "reason + から", "じかんがありませんから。", {"じかん": "time"}),
        ],
        "dialogue": {
            "title": "Skipping Lunch",
            "plays": 1,
            "turns": [
                turn("A", "カフェ で パン を 食べませんか。", ["カフェ", "で", "パン", "を", "食べませんか"], "Won't you eat bread at the café?"),
                turn("B", "はい、食べたい です！でも、きょう は じかん が ありません から、行きません。", ["はい", "食べたい", "です", "でも", "きょう", "は", "じかん", "が", "ありません", "から", "行きません"], "Yes, I want to eat! But I don't have time today, so I'm not going."),
                turn("A", "あ、そうですか。では、水 を 買います か。", ["水", "を", "買います", "か"], "Oh, will you buy water?"),
            ],
            "questions": [
                qst("Does Speaker B want to eat?", ["Yes (食べたいです)", "No (食べたくない)", "Already ate"], 0, "'はい、食べたい です！'"),
                qst("Why aren't they going?", ["No money", "No time (じかんがありません)", "Don't like bread"], 1, "じかん が ありません から。"),
            ],
        },
        "checkout": {
            "scenario": "Tell someone what you want to eat/buy and give a reason.",
            "promptEn": "Say: 'I want to eat sushi because it's delicious. I want to go to Japan!'",
            "tokens": ["おいしい", "から", "すし", "を", "食べたい", "です", "日本", "へ", "行きたい", "です"],
            "distractors": ["おかね", "でも"],
            "accepted": ["おいしいからすしを食べたいです 日本へ行きたいです", "おいしいから、すしを食べたいです。日本へ行きたいです。"],
            "sample": "おいしいから、すしを食べたいです。日本へ行きたいです。",
            "hint": "おいしい から すし を 食べたい です + 日本 へ 行きたい です",
            "gloss": {},
        },
    },
    {
        "id": "jp-n5-11",
        "lang": "jp",
        "level": "N5",
        "ord": 14,
        "chapter": "Chapter 4 · Past, Adjectives, Te-Form & N5 Capstone",
        "title": "The `て`-Form Engine (`〜てください / 〜ています / 〜てもいい`)",
        "subtitle": "Unlock polite requests, ongoing actions ('doing right now'), and permission.",
        "estMin": 9,
        "ltTracks": [],
        "bricks": [
            brk("見て", "みて (mite)", "looking / look (て-form)", "見る -> 見て; 見てください", "みて", "grammar", ["見て", "見ています"]),
            brk("食べて", "たべて (tabete)", "eating / eat (て-form)", "食べる -> 食べて", "たべて", "grammar", ["食べて", "食べています"]),
            brk("飲んで", "のんで (nonde)", "drinking / drink (て-form)", "飲む (-み) -> 飲んで", "のんで", "grammar", ["飲んで", "飲んでいます"]),
            brk("行って", "いって (itte)", "going / go (て-form)", "行く exception -> 行って!", "いって", "grammar", ["行って", "行っています"]),
            brk("まって", "matte", "wait (て-form)", "まちます (-ち) -> まって", "まって", "grammar", ["まって", "まっています"]),
            brk("して", "shite", "doing (て-form)", "します -> して", "して", "grammar", ["して", "しています"]),
            brk("書いて", "かいて (kaite)", "write (て-form)", "かきます (-き) -> 書いて", "かいて", "grammar", ["書いて"]),
            brk("いいですか", "ii desu ka", "is it okay? / may I?", "て-form + も + いいですか", "いいですか", "grammar"),
            brk("ゆっくり", "yukkuri", "slowly", "ゆっくり ください", "ゆっくり", "vocab"),
            brk("ここ", "koko", "here", "already known; reinforce here", "ここ", "vocab"),
        ],
        "blueprint": {
            "headline": "Why the `て`-Form Is the Swiss Army Knife of Japanese",
            "bullets": [
                "Once you have a verb's `て`-form, THREE huge JLPT N5 patterns unlock immediately:",
                "1. **`[て-form] + ください`** = `'Please do...'` (`書いてください` = Please write, `まってください` = Please wait).",
                "2. **`[て-form] + います`** = `'Right now, I am -ing'` (`コーヒー を 飲んでいます` = I'm drinking coffee).",
                "3. **`[て-form] + も いいですか`** = `'May I...?'` (`ここに すわって / 見て も いいですか` = May I look?).",
            ],
            "contrasts": [
                {"left": "食べます (eat / will eat)", "right": "食べています (am eating right now)", "note": "て-form + います = live ongoing action", "audioText": "たべます。たべています。"},
                {"left": "見てください (Please look)", "right": "見てもいいですか (May I look?)", "note": "One て-form powers both request and permission!", "audioText": "みてください。みてもいいですか。"},
            ],
        },
        "builds": [
            bld("tiles", "Please wait here.", "ここでまってください", ["ここ", "で", "まって", "ください"], ["書いて", "に"], ["ここでまってください", "ここ で まって ください"], "まって + ください", "ここ で まって ください。", {"まって": "wait (て-form)"}),
            bld("tiles", "I am drinking coffee right now.", "いまコーヒーを飲んでいます", ["いま", "コーヒー", "を", "飲んでいます"], ["飲みます", "食べています"], ["いまコーヒーを飲んでいます", "いま コーヒー を 飲んでいます"], "飲んで + います", "いま コーヒー を 飲んでいます。", {"飲んでいます": "am drinking"}),
            bld("tiles", "May I eat here? (Use 食べて + も + いいですか)", "ここで食べてもいいですか", ["ここ", "で", "食べて", "も", "いいですか"], ["ください", "見て"], ["ここで食べてもいいですか", "ここ で 食べて も いいですか"], "て + も いいですか = may I?", "ここ で 食べて も いいですか？", {"いいですか": "is it OK?"}),
            bld("text", "Type in Japanese: 'Please write your name' (namae wo kaite kudasai)", "なまえを書いてください", ["なまえ", "を", "書いて", "ください"], [], ["なまえを書いてください", "なまえ を 書いて ください"], "書いて + ください", "なまえを書いてください。", {"書いて": "write (て-form)"}),
            bld("text", "Type in Japanese: 'Look slowly / Please look' (mite kudasai)", "見てください", ["見て", "ください"], [], ["見てください", "見て ください"], "見て + ください", "見てください。", {"見て": "look (て-form)"}),
        ],
        "dialogue": {
            "title": "At the Café Seat",
            "plays": 1,
            "turns": [
                turn("あなた", "すみません、ここ で 水 を 飲んで も いいですか。", ["すみません", "ここ", "で", "水", "を", "飲んで", "も", "いいですか"], "Excuse me, may I drink water here?"),
                turn("店員", "はい！まって ください。メニュー を 見て ください。", ["はい", "まって", "ください", "メニュー", "を", "見て", "ください"], "Yes! Please wait. Please look at the menu."),
            ],
            "questions": [
                qst("What permission did the customer ask?", ["To drink water here", "To leave early", "To pay by card"], 0, "ここ で 水 を 飲んで も いいですか。"),
                qst("What did the staff ask them to do?", ["Wait and look at the menu", "Buy sushi", "Go to the station"], 0, "まってください + メニューを見てください。"),
            ],
        },
        "checkout": {
            "scenario": "Ask permission at a museum/shop and ask someone politely to write something.",
            "promptEn": "Say: 'May I look? Please write the price (how much) here.'",
            "tokens": ["見て", "も", "いいですか", "ここ", "に", "書いて", "ください"],
            "distractors": ["飲んで", "食べています"],
            "accepted": ["見てもいいですか ここに書いてください", "見てもいいですか。ここに書いてください。"],
            "sample": "見てもいいですか。ここに書いてください。",
            "hint": "見てもいいですか + ここに書いてください",
            "gloss": {},
        },
    },
    {
        "id": "jp-n5-12",
        "lang": "jp",
        "level": "N5",
        "ord": 15,
        "chapter": "Chapter 4 · Past, Adjectives, Te-Form & N5 Capstone",
        "title": "Counters (`ひとつ〜みっつ`, `〜枚`) & Comparisons (`より / いちばん`)",
        "subtitle": "Count items natively at Japanese restaurants and compare options cleanly.",
        "estMin": 8,
        "ltTracks": [],
        "bricks": [
            brk("ひとつ", "hitotsu", "1 item (native counter)", "ひとつ ください", "ひとつ", "vocab"),
            brk("ふたつ", "futatsu", "2 items", "ふたつ おねがいします", "ふたつ", "vocab"),
            brk("みっつ", "mittsu", "3 items", "small っ!", "みっつ", "vocab"),
            brk("二枚", "にまい (nimai)", "2 flat things (tickets, bread)", "枚 = flat objects!", "にまい", "kanji", ["二枚", "一枚"]),
            brk("より", "yori", "more than (than...)", "A は B より [adj]", "より", "grammar"),
            brk("いちばん", "ichiban", "the most / #1", "いちばん すき です", "いちばん", "vocab"),
            brk("どちら", "dochira", "which of the two?", "polite compare question", "どちら", "vocab"),
            brk("ほう", "hou", "the ~ side / option", "A の ほう が [adj] = A is more...", "ほうが", "grammar", ["ほう", "ほうが"]),
            brk("あつい", "atsui", "hot (weather / drink)", "コーヒー は あつい", "あつい", "vocab"),
            brk("さむい", "samui", "cold (weather)", "きょう は さむい", "さむい", "vocab"),
        ],
        "blueprint": {
            "headline": "Ordering Without Knowing Every Specialized Counter (`ひとつ・ふたつ・みっつ`)",
            "bullets": [
                "`ひとつ (1), ふたつ (2), みっつ (3)` is the universal native Japanese item counter — works for apples, bags, tables, or pointing at items on a menu without a noun in front (`コーヒー を ふたつ ください`, NOT `を` before `を`, just drop `ふたつ` right before `ください`!).",
                "For flat things (`チケット`, `パン`), use `-枚` (`まい`): `チケット を 二枚 ください`.",
                "Compare two items: `[A] は [B] より [adj]` (`すし は パン より 高い です` = Sushi is more expensive than bread). Pick #1 with `いちばん`.",
            ],
            "contrasts": [
                {"left": "パン を ふたつ ください", "right": "チケット を 二枚 ください", "note": "General counter ふたつ vs flat counter 二枚", "audioText": "パンをふたつください。チケットをにまいください。"},
                {"left": "おちゃ より コーヒー が すき", "right": "すし が いちばん すき", "note": "A over B (より) vs #1 favorite (いちばん)", "audioText": "おちゃよりコーヒーがすきです。すしがいちばんすきです。"},
            ],
        },
        "builds": [
            bld("tiles", "Two coffees, please.", "コーヒーをふたつください", ["コーヒー", "を", "ふたつ", "ください"], ["ひとつ", "二枚"], ["コーヒーをふたつください", "コーヒー を ふたつ ください"], "quantity goes right before the verb!", "コーヒー を ふたつ ください。", {"ふたつ": "2 items"}),
            bld("tiles", "Two tickets, please (flat counter).", "チケットを二枚ください", ["チケット", "を", "二枚", "ください"], ["一枚", "みっつ"], ["チケットを二枚ください", "チケット を 二枚 ください"], "tickets are flat -> 枚", "チケット を 二枚 ください。", {"二枚": "にまい · 2 flat items"}),
            bld("tiles", "Tea is cheaper than coffee.", "おちゃはコーヒーよりやすいです", ["おちゃ", "は", "コーヒー", "より", "やすい", "です"], ["高い", "いちばん"], ["おちゃはコーヒーよりやすいです", "おちゃ は コーヒー より やすい です"], "A は B より + adjective", "おちゃ は コーヒー より やすい です。", {"より": "than", "やすい": "cheap"}),
            bld("text", "Type in Japanese: 'I like sushi the most' (sushi ga ichiban suki desu)", "すしがいちばんすきです", ["すし", "が", "いちばん", "すき", "です"], [], ["すしがいちばんすきです", "すし が いちばん すき です"], "いちばん + すき", "すしがいちばんすきです。", {"いちばん": "the most / #1"}),
            bld("text", "Type in Japanese: 'Which of the two is better/preferred?' (dochira ga suki desu ka)", "どちらがすきですか", ["どちら", "が", "すき", "です", "か"], [], ["どちらがすきですか", "どちら が すき です か"], "どちら = which of 2", "どちらがすきですか？", {"どちら": "which of two"}),
        ],
        "dialogue": {
            "title": "Ordering for Two",
            "plays": 1,
            "turns": [
                turn("店員", "コーヒー と おちゃ、どちら が すき です か。", ["コーヒー", "と", "おちゃ", "どちら", "が", "すき", "です", "か"], "Which do you like, coffee or tea?"),
                turn("あなた", "コーヒー の ほう が すき です。あつい コーヒー を ふたつ ください。", ["コーヒー", "の", "ほうが", "すき", "です", "あつい", "コーヒー", "を", "ふたつ", "ください"], "I prefer coffee. Two hot coffees, please."),
                turn("店員", "はい、ひとつ 五百円 です。", ["はい", "ひとつ", "五百円", "です"], "Yes, one is 500 yen."),
            ],
            "questions": [
                qst("Which drink does the customer prefer?", ["Green tea", "Coffee (コーヒーのほうがすき)", "Water"], 1, "'コーヒー の ほうが すき です。'"),
                qst("How much will TWO coffees cost?", ["500 yen", "1,000 yen", "200 yen"], 1, "500 yen each (ひとつ五百円) x 2 = 1,000 yen."),
            ],
        },
        "checkout": {
            "scenario": "Order multiple items and express your #1 favorite food.",
            "promptEn": "Say: 'One green tea and three breads, please. Sushi is the most delicious!'",
            "tokens": ["おちゃ", "を", "ひとつ", "と", "パン", "を", "みっつ", "ください", "すし", "が", "いちばん", "おいしい", "です"],
            "distractors": ["二枚", "さむい"],
            "accepted": ["おちゃをひとつとパンをみっつください すしがいちばんおいしいです", "おちゃをひとつと、パンをみっつください。すしがいちばんおいしいです。"],
            "sample": "おちゃをひとつと、パンをみっつください。すしがいちばんおいしいです。",
            "hint": "おちゃをひとつ と パンをみっつ ください + すしがいちばんおいしいです",
            "gloss": {},
        },
    },
    {
        "id": "jp-n5-13",
        "lang": "jp",
        "level": "N5",
        "ord": 16,
        "chapter": "Chapter 4 · Past, Adjectives, Te-Form & N5 Capstone",
        "title": "JLPT N5 Station & Konbini Capstone",
        "subtitle": "Bring particles, time, Kanji, `〜たい`, `て`-form, and counters together in natural conversation.",
        "estMin": 9,
        "ltTracks": [],
        "bricks": [
            brk("まえに", "maeni", "before (doing / noun)", "行く まえに / 三時 の まえに", "まえに", "grammar"),
            brk("あとで", "atode", "after / later", "食べた あとで", "あとで", "grammar"),
            brk("もうすぐ", "mousugu", "soon / almost", "もうすぐ 三時 です", "もうすぐ", "vocab"),
            brk("とても べんり", "totemo benri", "very convenient", "reinforce!", "とてもべんり", "vocab"),
            brk("駅員", "えきいん (ekiin)", "station attendant", "駅 + 員", "えきいん", "vocab"),
        ],
        "blueprint": {
            "headline": "Putting Every N5 Piece Together Smoothly",
            "bullets": [
                "You can now read pure Japanese + core Kanji without Romaji crutches, locate places (`に`), set action stages (`で`), make requests (`〜てください`), state desires (`〜たい`), explain reasons (`〜から`), and recount the past (`〜ました`).",
                "Quick JLPT N5 Listening tip: real JLPT audio NEVER replays twice — listen for the **very last verb ending** (`〜ます` vs `〜ません` vs `〜ました` vs `〜ましょう`) because Japanese flips the entire meaning at the final syllable!",
            ],
            "contrasts": [
                {"left": "行きます (will go)", "right": "行きました (already went)", "note": "Always lock onto the final word in Japanese listening!", "audioText": "いきます。いきました。"},
                {"left": "行きましょう (let's go)", "right": "行きません (won't go)", "note": "The verb ending decides the answer on JLPT N5", "audioText": "いきましょう。いきません。"},
            ],
        },
        "builds": [
            bld("tiles", "Excuse me, two tickets please.", "すみません、チケットを二枚ください", ["すみません", "チケット", "を", "二枚", "ください"], ["ひとつ", "五百円"], ["すみませんチケットを二枚ください", "すみません、チケットを二枚ください"], "二枚 = 2 flat tickets", "すみません、チケット を 二枚 ください。", {}),
            bld("tiles", "We are going to the station by train at 5 o'clock.", "五時にでんしゃで駅へ行きます", ["五時", "に", "でんしゃ", "で", "駅", "へ", "行きます"], ["バス", "行きました"], ["五時にでんしゃで駅へ行きます", "五時 に でんしゃ で 駅 へ 行きます"], "time に + vehicle で + destination へ", "五時 に でんしゃ で 駅 へ 行きます。", {}),
            bld("tiles", "May I drink coffee here?", "ここでコーヒーを飲んでもいいですか", ["ここ", "で", "コーヒー", "を", "飲んで", "も", "いいですか"], ["書いて", "ください"], ["ここでコーヒーを飲んでもいいですか", "ここ で コーヒー を 飲んで も いいですか"], "place で + て + も いいですか", "ここ で コーヒー を 飲んで も いいですか？", {}),
            bld("text", "Type in Japanese: 'I want to eat delicious sushi after / later' (atode oishii sushi wo tabetai desu)", "あとでおいしいすしを食べたいです", ["あとで", "おいしい", "すし", "を", "食べたい", "です"], [], ["あとでおいしいすしを食べたいです", "あとで おいしい すし を 食べたい です"], "あとで + おいしい すし を 食べたい です", "あとでおいしいすしを食べたいです。", {"あとで": "later / after"}),
            bld("text", "Type in Japanese: 'Yesterday I went to Japan and drank tea'", "きのう日本へ行っておちゃを飲みました", ["きのう", "日本", "へ", "行って", "おちゃ", "を", "飲みました"], [], ["きのう日本へ行っておちゃを飲みました", "きのう 日本 へ 行って おちゃ を 飲みました"], "て-form links two actions in order!", "きのう日本へ行っておちゃを飲みました。", {"行って": "went and..."}),
        ],
        "dialogue": {
            "title": "Shinjuku Station Ticket Desk",
            "plays": 1,
            "turns": [
                turn("あなた", "すみません、チケット を 二枚 買いたい です。いくら です か。", ["すみません", "チケット", "を", "二枚", "買いたい", "です", "いくら", "です", "か"], "Excuse me, I want to buy two tickets. How much is it?"),
                turn("駅員", "一枚 五百円 です から、千円 です。もうすぐ でんしゃ が きます。", ["一枚", "五百円", "です", "から", "千円", "です", "もうすぐ", "でんしゃ", "が", "きます"], "One is 500 yen, so 1,000 yen. The train is coming soon."),
                turn("あなた", "ありがとうございます！あ、トイレ は どこ です か。", ["ありがとうございます", "トイレ", "は", "どこ", "です", "か"], "Thank you! Oh, where is the restroom?"),
                turn("駅員", "あそこ に あります。", ["あそこ", "に", "あります"], "It's over there."),
            ],
            "questions": [
                qst("Why is the total 1,000 yen?", ["Each ticket is 1,000 yen", "500 yen per ticket x 2 tickets", "Includes a coffee"], 1, "一枚 五百円 です から、千円 です。"),
                qst("What is arriving soon?", ["A bus", "A taxi", "The train (でんしゃ)"], 2, "'もうすぐ でんしゃ が きます。'"),
            ],
        },
        "checkout": {
            "scenario": "JLPT N5 Capstone: handle a station stop from ticket purchase to grabbing coffee.",
            "promptEn": "Say: 'Two tickets, please. I want to drink hot coffee at a quiet café.'",
            "tokens": ["チケット", "を", "二枚", "ください", "しずかな", "カフェ", "で", "あつい", "コーヒー", "を", "飲みたい", "です"],
            "distractors": ["食べました", "さむい"],
            "accepted": ["チケットを二枚ください しずかなカフェであついコーヒーを飲みたいです", "チケットを二枚ください。しずかなカフェであついコーヒーを飲みたいです。"],
            "sample": "チケットを二枚ください。しずかなカフェであついコーヒーを飲みたいです。",
            "hint": "チケット を 二枚 ください + しずかな カフェ で あつい コーヒー を 飲みたい です",
            "gloss": {},
        },
    },
])


# ==============================================================================
# ALL 40 LANGUAGE TRANSFER FRENCH TRACKS -> DEDUCTIONS + LINKED UNIT + DRILLS
# ==============================================================================

LT_DRILL_GROUPS = {
    "cognates": [
        {"kind": "tiles", "promptEn": "LT Deduction: 'It is normal' (-al cognate, final L pronounced)", "target": "C'est normal", "tokens": ["C'est", "normal"], "distractors": ["petit", "table"], "accepted": ["C'est normal"], "hint": "CaReFuL: pronounce the final -l"},
        {"kind": "tiles", "promptEn": "LT Deduction: 'It is very important' (nasal -an-, silent final -t)", "target": "C'est très important", "tokens": ["C'est", "très", "important"], "distractors": ["possible", "normal"], "accepted": ["C'est très important"], "hint": "Keep final -t silent on important"},
        {"kind": "text", "promptEn": "LT Deduction: 'It is possible' (-ible cognate)", "target": "C'est possible", "tokens": ["C'est", "possible"], "distractors": [], "accepted": ["C'est possible"], "hint": "Same spelling as English"},
    ],
    "vowels_polite": [
        {"kind": "tiles", "promptEn": "LT Sound Bridge: 'Hello, thank you very much'", "target": "Bonjour, merci beaucoup", "tokens": ["Bonjour", "merci", "beaucoup"], "distractors": ["bonsoir", "non"], "accepted": ["Bonjour merci beaucoup", "Bonjour, merci beaucoup"], "hint": "eau = oh, ou = oo, silent p"},
        {"kind": "tiles", "promptEn": "LT Polite Frame: 'I would like a coffee, please'", "target": "Je voudrais un café, s'il vous plaît", "tokens": ["Je", "voudrais", "un", "café", "s'il vous plaît"], "distractors": ["une", "thé"], "accepted": ["Je voudrais un café s'il vous plaît", "Je voudrais un café, s'il vous plaît"], "hint": "un (masc.) + café"},
        {"kind": "text", "promptEn": "LT Check: 'Goodbye'", "target": "Au revoir", "tokens": ["au revoir"], "distractors": [], "accepted": ["Au revoir"], "hint": "au = oh, oi = wa"},
    ],
    "articles_prices": [
        {"kind": "tiles", "promptEn": "LT Gender Rule: 'I would like the menu and the bill'", "target": "Je voudrais le menu et l'addition", "tokens": ["Je", "voudrais", "le", "menu", "et", "l'addition"], "distractors": ["la", "des"], "accepted": ["Je voudrais le menu et l'addition"], "hint": "elision la + addition -> l'addition"},
        {"kind": "tiles", "promptEn": "LT Price Check: 'How much does it cost? Ten euros'", "target": "C'est combien ? Dix euros", "tokens": ["C'est", "combien", "dix", "euros"], "distractors": ["deux", "vingt"], "accepted": ["C'est combien dix euros", "C'est combien ? Dix euros"], "hint": "liaison: deez-uh-roh"},
        {"kind": "text", "promptEn": "LT Check: 'By card, please'", "target": "Par carte, s'il vous plaît", "tokens": ["par carte", "s'il vous plaît"], "distractors": [], "accepted": ["Par carte s'il vous plaît", "Par carte, s'il vous plaît"], "hint": "par carte"},
    ],
    "etre_avoir": [
        {"kind": "tiles", "promptEn": "LT Identity: 'I am Indian and I am in Paris'", "target": "Je suis indien et je suis à Paris", "tokens": ["Je", "suis", "indien", "et", "Je", "suis", "à", "Paris"], "distractors": ["avez", "il y a"], "accepted": ["Je suis indien et je suis à Paris", "Je suis indienne et je suis à Paris"], "hint": "à + city"},
        {"kind": "tiles", "promptEn": "LT Possession vs Existence: 'I have a question, is there a problem?'", "target": "J'ai une question, il y a un problème ?", "tokens": ["j'ai", "une", "question", "il y a", "un", "problème"], "distractors": ["suis", "est"], "accepted": ["J'ai une question il y a un problème", "J'ai une question, il y a un problème ?"], "hint": "je + ai -> j'ai; il y a = there is"},
        {"kind": "text", "promptEn": "LT Check: 'We have time'", "target": "Nous avons le temps", "tokens": ["nous", "avons", "le", "temps"], "distractors": [], "accepted": ["Nous avons le temps"], "hint": "temps ends in silent -ps"},
    ],
    "er_verbs": [
        {"kind": "tiles", "promptEn": "LT -ER Stem Secret: 'I speak a little French'", "target": "Je parle un peu français", "tokens": ["Je", "parle", "un peu", "français"], "distractors": ["parlez", "parlons"], "accepted": ["Je parle un peu français"], "hint": "parle = parl (silent -e)"},
        {"kind": "tiles", "promptEn": "LT Plural -ENT: 'They work in France'", "target": "Ils travaillent en France", "tokens": ["ils", "travaillent", "en France"], "distractors": ["travaille", "nous"], "accepted": ["Ils travaillent en France"], "hint": "-ent is ALWAYS silent on verbs!"},
        {"kind": "text", "promptEn": "LT Check: 'Do you live in Paris? (formal)'", "target": "Vous habitez à Paris ?", "tokens": ["vous", "habitez", "à", "Paris"], "distractors": [], "accepted": ["Vous habitez à Paris", "Vous habitez à Paris ?"], "hint": "vous takes -ez"},
    ],
    "negation_questions": [
        {"kind": "tiles", "promptEn": "LT Sandwich Rule: 'I don't know'", "target": "Je ne sais pas", "tokens": ["Je", "ne", "sais", "pas"], "distractors": ["n'", "comprends"], "accepted": ["Je ne sais pas", "Je sais pas"], "hint": "ne + verb + pas"},
        {"kind": "tiles", "promptEn": "LT Question Key: 'When does the train leave?'", "target": "Quand est-ce que le train part ?", "tokens": ["quand", "est-ce que", "le", "train", "part"], "distractors": ["où", "arrive"], "accepted": ["Quand est-ce que le train part", "Quand est-ce que le train part ?", "Le train part quand ?"], "hint": "est-ce que keeps normal word order!"},
        {"kind": "text", "promptEn": "LT Check: 'I have no problem (not any)'", "target": "Je n'ai pas de problème", "tokens": ["Je", "n'", "ai", "pas de", "problème"], "distractors": [], "accepted": ["Je n'ai pas de problème"], "hint": "un -> pas de"},
    ],
    "modals_partitives": [
        {"kind": "tiles", "promptEn": "LT Leverage (1+1): 'Can I pay by card?'", "target": "Est-ce que je peux payer par carte ?", "tokens": ["est-ce que", "Je", "peux", "payer", "par carte"], "distractors": ["veux", "dois"], "accepted": ["Est-ce que je peux payer par carte", "Est-ce que je peux payer par carte ?"], "hint": "peux + raw infinitive payer"},
        {"kind": "tiles", "promptEn": "LT Partitive: 'I'm having cheese and water'", "target": "Je prends du fromage et de l'eau", "tokens": ["Je", "prends", "du", "fromage", "et", "de l'", "eau"], "distractors": ["de la", "vin"], "accepted": ["Je prends du fromage et de l'eau"], "hint": "de + le = du; vowel -> de l'"},
        {"kind": "text", "promptEn": "LT Check: 'I cannot come tomorrow'", "target": "Je ne peux pas venir demain", "tokens": ["Je", "ne", "peux", "pas", "venir", "demain"], "distractors": [], "accepted": ["Je ne peux pas venir demain"], "hint": "ne peux pas + venir"},
    ],
    "future_routine_past": [
        {"kind": "tiles", "promptEn": "LT Near Future: 'I'm going to work tomorrow'", "target": "Je vais travailler demain", "tokens": ["Je", "vais", "travailler", "demain"], "distractors": ["suis", "allé"], "accepted": ["Je vais travailler demain"], "hint": "vais + infinitive"},
        {"kind": "tiles", "promptEn": "LT Past Bridge: 'Yesterday I visited Paris and it was great!'", "target": "Hier, j'ai visité Paris et c'était super", "tokens": ["hier", "j'ai", "visité", "Paris", "et", "c'était", "super"], "distractors": ["visiter", "vais"], "accepted": ["Hier j'ai visité Paris et c'était super", "Hier, j'ai visité Paris et c'était super"], "hint": "j'ai + -é participle"},
        {"kind": "text", "promptEn": "LT Check: 'I went to France (with être)'", "target": "Je suis allé en France", "tokens": ["Je", "suis", "allé", "en France"], "distractors": [], "accepted": ["Je suis allé en France", "Je suis allée en France"], "hint": "aller uses être -> je suis allé"},
    ],
}

# 40 Official Language Transfer Introduction to French Track Titles, Core Deductions & Links
TRACK_TOPICS = [
    (1, "Cognates (-tion, -al) & Thinking Method", "Unlock shared English-French DNA with zero rote flashcards.", "fr-s0-1", "cognates"),
    (2, "Silent Final Consonants & Spoken Endings", "Why French drops final -s/-t/-d while keeping C-R-F-L.", "fr-s0-1", "cognates"),
    (3, "Vowels & Nasal Resonance", "Shape nasal vowels cleanly without pronouncing hard 'n'.", "fr-s0-2", "vowels_polite"),
    (4, "Vowel Pairs: ou, eau, oi & Polite Basics", "Decode everyday sound blocks and polite greetings.", "fr-s0-2", "vowels_polite"),
    (5, "Polite Conditional Requests ('Je voudrais...')", "Soften requests effortlessly at shops and cafés.", "fr-a1-1", "vowels_polite"),
    (6, "Grammatical Gender (`un` vs `une`)", "Stop translating 'a/an' in isolation; anchor articles to nouns.", "fr-a1-1", "vowels_polite"),
    (7, "Specific 'The' (`le, la, l', les`) & Liaison", "Contract vowels smoothly and hear singular vs plural articles.", "fr-a1-2", "articles_prices"),
    (8, "Plural Articles (`des`) vs Specific (`les`)", "Why French never drops 'some' before plural nouns.", "fr-a1-2", "articles_prices"),
    (9, "Counting Logic & Numbers 1–20", "Sound rules for prices, quantities, and liaison (`deux euros`).", "fr-a1-3", "articles_prices"),
    (10, "Prices, Transactions & Everyday Numbers", "Ask 'C'est combien ?' and handle card vs cash.", "fr-a1-3", "articles_prices"),
    (11, "Identity & `être` (`je suis, vous êtes`)", "Core state verb across pronouns + nationality adjectives.", "fr-a1-4", "etre_avoir"),
    (12, "Adjective Agreement & Liaison Check", "Hear how feminine -e brings silent endings back to life.", "fr-a1-4", "etre_avoir"),
    (13, "Location `à` vs Nationality & Identity", "Connect people to cities cleanly without 'in/at' confusion.", "fr-a1-4", "etre_avoir"),
    (14, "Vowel Collision (`je + ai -> j'ai`) & `avoir`", "Smooth vowel elision and owning core things.", "fr-a1-5", "etre_avoir"),
    (15, "Existence (`il y a`) vs Ownership (`avoir`)", "Say 'there is / there are' regardless of singular or plural.", "fr-a1-5", "etre_avoir"),
    (16, "Review: `être` (`ils sont`) vs `avoir` (`ils ont`)", "Keep 'sont' (are) vs 'z-ont' (have) crystal clear by ear.", "fr-a1-5", "etre_avoir"),
    (17, "The `-er` Verb Engine (90% of French Verbs)", "Drop `-er` and find the single sound shared by 4 pronouns.", "fr-a1-6", "er_verbs"),
    (18, "Spoken Stem vs Written `-e / -es / -ent`", "Trust your ear: why `-ent` on verbs is ALWAYS silent.", "fr-a1-6", "er_verbs"),
    (19, "Habitual Actions (`habiter, travailler, aimer`)", "Build natural personal introductions around `-er` verbs.", "fr-a1-6", "er_verbs"),
    (20, "The `ne ... pas` Negation Frame", "Wrap conjugated verbs cleanly to say what isn't so.", "fr-a1-7", "negation_questions"),
    (21, "Real Spoken Negation (Dropping `ne`)", "Understand fast street French when speakers clip `ne`.", "fr-a1-7", "negation_questions"),
    (22, "Negative Indefinites (`pas de`)", "Why `un/une/des` snaps back to bare `de` after `pas`.", "fr-a1-7", "negation_questions"),
    (23, "Instant Questions with `Est-ce que`", "Turn any statement into a yes/no question with 1 prefix.", "fr-a1-8", "negation_questions"),
    (24, "Question Words (`où, quand, pourquoi`)", "Place question words cleanly at front OR conversational end.", "fr-a1-8", "negation_questions"),
    (25, "Schedules, Time & Departure/Arrival", "Ask 'À quelle heure...' for trains, shops, and plans.", "fr-a1-8", "negation_questions"),
    (26, "Power Verb + Infinitive (`vouloir`)", "Pair `je veux` with unchanged dictionary verbs for instant fluency.", "fr-a1-9", "modals_partitives"),
    (27, "Ability & Permission (`pouvoir`)", "Ask permission (`je peux payer...`) naturally without extra endings.", "fr-a1-9", "modals_partitives"),
    (28, "Obligation & Necessities (`devoir`)", "Express what you have to do (`je dois prendre...`).", "fr-a1-9", "modals_partitives"),
    (29, "Uncountable Partitives (`du` vs `de la`)", "Understand why `de + le` ALWAYS collapses into `du`.", "fr-a1-10", "modals_partitives"),
    (30, "`prendre` in Everyday Food & Travel", "Why natives prefer `prendre` for ordering food or catching trains.", "fr-a1-10", "modals_partitives"),
    (31, "Combining `avec`, `pour` & Partitives", "Order meals cleanly with negatives (`pas de lait`).", "fr-a1-10", "modals_partitives"),
    (32, "Movement with `aller` + Contraction `au`", "Fuse `à + le -> au` automatically for masculine destinations.", "fr-a1-11", "future_routine_past"),
    (33, "Instant Near Future (`aller + Infinitive`)", "Express future intentions right now without future conjugations.", "fr-a1-11", "future_routine_past"),
    (34, "`chez moi` & Tonic Pronouns (`moi, toi`)", "Know when to use `moi` instead of `je` after prepositions.", "fr-a1-11", "future_routine_past"),
    (35, "Action Verb `faire` & Schedules (Days)", "Use bare day names cleanly (`samedi` vs `le samedi`).", "fr-a1-12", "future_routine_past"),
    (36, "Weather vs Feelings (`il fait froid` vs `j'ai froid`)", "Avoid translating 'I am cold' literally with `être`.", "fr-a1-12", "future_routine_past"),
    (37, "Possessives (`mon / ma / mes`) Match the Thing", "Agree possessives with the noun's gender + the `mon amie` rule.", "fr-a1-13", "future_routine_past"),
    (38, "Adjective Placement & Gender Shifts", "Hear silent consonants wake up in feminine adjectives.", "fr-a1-13", "future_routine_past"),
    (39, "Building the Past (`Passé Composé` with `avoir`)", "Pair `j'ai` + `-é` participle to talk about yesterday cleanly.", "fr-a1-14", "future_routine_past"),
    (40, "Movement in the Past (`être` + `allé`) & Next Steps", "Bring every Deduction brick together to tell your weekend story.", "fr-a1-14", "future_routine_past"),
]


from curriculum_upper import FR_UPPER_UNITS, JP_UPPER_UNITS  # noqa: E402

FR_UNITS = FR_UNITS + FR_UPPER_UNITS
JP_UNITS = JP_UNITS + JP_UPPER_UNITS


def build_guided_units():
    return FR_UNITS + JP_UNITS


def build_lt_tracks():
    here = os.path.dirname(os.path.abspath(__file__))
    manifest_path = os.path.join(here, "lt_french_manifest.json")
    with open(manifest_path, encoding="utf-8") as f:
        manifest = json.load(f)
    by_id = {lesson["id"]: lesson for lesson in manifest.get("lessons", [])}
    out = []
    for num, title, focus, unit_id, drill_key in TRACK_TOPICS:
        lid = f"french{num}"
        m = by_id[lid]
        lq = m["variants"]["lq"]
        hq = m["variants"].get("hq", lq)
        out.append({
            "track_num": num,
            "id": lid,
            "title": title,
            "focus": focus,
            "linked_unit_id": unit_id,
            "duration_sec": int(round(float(m.get("duration", 0)))),
            "lq_object": lq["object"],
            "lq_bytes": int(lq["filesize"]),
            "hq_object": hq["object"],
            "drills": LT_DRILL_GROUPS[drill_key],
        })
    return out


def _fr_text_words(text: str):
    cleaned = text.replace("’", "'").replace("‘", "'")
    out = []
    for raw in re.split(r"[\s,.;:!?()\[\]«»\"—–]+", cleaned):
        w = raw.strip("-").lower()
        if not w:
            continue
        # Preserve multi-part elisions like j'ai, s'il, c'est, l'eau, d'..., etc., and also yield suffix after apostrophe
        out.append(w)
    return out


def validate_zero_assumptions():
    errors = []
    jp_punct = set(" 、。！？!?,.-…「」『』（）()\n\t")
    for lang_name, units in (("fr", FR_UNITS), ("jp", JP_UNITS)):
        unlocked = set()
        unlocked_fr_parts = set()
        unlocked_jp_chars = set()
        expected_ord = 1
        for u in units:
            if u["ord"] != expected_ord:
                errors.append(f"{u['id']} has ord={u['ord']}, expected {expected_ord}")
            expected_ord += 1
            for b in u["bricks"]:
                for t in b["tokens"]:
                    nt = norm_token(t)
                    if nt:
                        unlocked.add(nt)
                        if lang_name == "fr":
                            for part in _fr_text_words(nt):
                                unlocked_fr_parts.add(part)
                                if "'" in part:
                                    unlocked_fr_parts.update(p for p in part.split("'") if p)
                        else:
                            for ch in nt:
                                if ch not in jp_punct:
                                    unlocked_jp_chars.add(ch)

            def check_surface_text(where: str, text: str):
                for bad in ("->", "...", "…"):
                    if bad in text:
                        errors.append(f"[{lang_name}] Draft marker '{bad}' in {where}: {text}")
                if lang_name == "fr":
                    for w in _fr_text_words(text):
                        if w in unlocked or w in unlocked_fr_parts:
                            continue
                        if "'" in w:
                            parts = [p for p in w.split("'") if p]
                            # Check prefix like l'/j'/c'/n'/d'/qu' or whole contracted form
                            if all((p in unlocked_fr_parts or f"{p}'" in unlocked) for p in parts):
                                continue
                        errors.append(f"[{lang_name}] Untaught text word '{w}' in {where}: {text}")
                else:
                    for ch in text:
                        if ch in jp_punct or ch.isspace():
                            continue
                        if ch not in unlocked_jp_chars:
                            errors.append(f"[{lang_name}] Untaught JP char '{ch}' in {where}: {text}")

            for idx, item in enumerate(u["builds"]):
                for tok in item["tokens"] + item["distractors"]:
                    nt = norm_token(tok)
                    if nt not in unlocked:
                        errors.append(f"[{lang_name}] Untaught '{tok}' in '{u['id']}' build[{idx}]")
                check_surface_text(f"{u['id']} build[{idx}].target", item["target"])
            for t_idx, t_obj in enumerate(u["dialogue"]["turns"]):
                for tok in t_obj["tokens"]:
                    nt = norm_token(tok)
                    if nt not in unlocked:
                        errors.append(f"[{lang_name}] Untaught '{tok}' in '{u['id']}' dialogue turn[{t_idx}]")
                check_surface_text(f"{u['id']} turn[{t_idx}]", t_obj["text"])
            co = u["checkout"]
            for tok in co["tokens"] + co["distractors"]:
                nt = norm_token(tok)
                if nt not in unlocked:
                    errors.append(f"[{lang_name}] Untaught '{tok}' in '{u['id']}' checkout")
            check_surface_text(f"{u['id']} checkout.sample", co["sample"])

    fr_unlocked = {norm_token(t) for u in FR_UNITS for b in u["bricks"] for t in b["tokens"]}
    for gname, drills in LT_DRILL_GROUPS.items():
        for idx, d in enumerate(drills):
            for tok in d["tokens"] + d.get("distractors", []):
                nt = norm_token(tok)
                if nt not in fr_unlocked:
                    errors.append(f"[LT] Untaught '{tok}' in '{gname}' drill[{idx}]")
    if errors:
        raise AssertionError("\n".join(errors))


if __name__ == "__main__":
    validate_zero_assumptions()
    tracks = build_lt_tracks()
    print(f"Validated {len(FR_UNITS)} FR units, {len(JP_UNITS)} JP units, {len(tracks)} LT tracks with ZERO untaught tokens!")
