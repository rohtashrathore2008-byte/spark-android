# -*- coding: utf-8 -*-
"""
Upper-Level Zero-Assumption Guided Units for SPARK Languages Android:
- 18 French units: DELF A2 (ord 17..22), DELF B1 (ord 23..28), DELF B2 (ord 29..34)
- 18 Japanese units: JLPT N4 (ord 17..22), JLPT N3 (ord 23..28), JLPT N2 (ord 29..34)
"""
import re

PUNCT_RE = re.compile(r"^[.,!?;:«»\"'()\[\]—–\-、。！？「」『』・…\s]+|[.,!?;:«»\"'()\[\]—–\-、。！？「」『』・…\s]+$")


def _norm(tok: str) -> str:
    s = (tok or "").strip().replace("’", "'").replace("‘", "'")
    return PUNCT_RE.sub("", s).strip().lower()


def brk(display, reading, meaning, literal="", audio="", category="vocab", extra_tokens=None):
    tokens = []
    for cand in ([display] + list(extra_tokens or [])):
        n = _norm(cand)
        if n and n not in tokens:
            tokens.append(n)
    return {
        "display": display, "reading": reading, "meaning": meaning,
        "literal": literal, "audioText": audio or display, "category": category, "tokens": tokens,
    }


def bld(kind, prompt_en, target, tokens, distractors=None, accepted=None, hint="", explanation="", gloss=None):
    return {
        "kind": kind, "promptEn": prompt_en, "target": target,
        "tokens": list(tokens), "distractors": list(distractors or []),
        "accepted": list(accepted or [target]), "hint": hint,
        "explanation": explanation, "gloss": dict(gloss or {}),
    }


def turn(speaker, text, tokens, eng):
    return {"speaker": speaker, "text": text, "tokens": list(tokens), "eng": eng}


def qst(prompt, options, correct_idx, explanation):
    return {"prompt": prompt, "options": list(options), "correctIndex": correct_idx, "explanation": explanation}


# ==============================================================================
# FRENCH UPPER LEVELS: A2 (17..22), B1 (23..28), B2 (29..34)
# ==============================================================================

FR_UPPER_UNITS = [
    # --- DELF A2 ---
    {
        "id": "fr-a2-1", "lang": "fr", "level": "A2", "ord": 17,
        "chapter": "DELF A2 · Storytelling, Reflexives & Pronouns",
        "title": "Setting the Scene: `Imparfait` (`étais, avais, faisait`)",
        "subtitle": "Describe habits, childhood, mood, and weather in the past.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("étais", "eh-teh", "was / used to be (je/tu)", "être -> imparfait", "j'étais", "grammar", ["étais", "était", "étions", "étiez", "étaient"]),
            brk("avais", "ah-veh", "had / used to have (je/tu/vous)", "avoir -> imparfait", "j'avais", "grammar", ["avais", "avait", "avions", "aviez"]),
            brk("faisait", "fuh-zeh", "was doing / weather was", "il faisait beau", "il faisait beau", "grammar", ["faisais", "faisait"]),
            brk("travaillais", "tra-vai-yeh", "used to work / was working", "travaillons stem -> -ais", "je travaillais", "grammar", ["travaillais", "travaillait", "travaillions"]),
            brk("habitais", "ah-bee-teh", "used to live", "j'habitais à Paris", "j'habitais", "grammar", ["habitais", "habitait"]),
            brk("avant", "ah-vahn", "before / previously", "before now", "avant", "vocab"),
            brk("toujours", "too-zhoor", "always / still", "habit signal!", "toujours", "vocab"),
            brk("fatigué", "fa-tee-geh", "tired (m/f)", "fatigué / fatiguée", "fatigué", "vocab", ["fatigué", "fatiguée"]),
            brk("content", "kohn-tahn", "happy / glad (m/f)", "content / contente", "content", "vocab", ["content", "contente"]),
        ],
        "blueprint": {
            "headline": "One Formula Builds 99% of `Imparfait` Stems",
            "bullets": [
                "Take the `nous` present form (`nous travaillons`, `nous avons`), drop `-ons`, and attach `-ais / -ait / -ions / -iez / -aient` (notice `-ais`, `-ait`, `-aient` ALL sound like `'eh'`).",
                "Only ONE verb breaks this rule: `être` -> **`ét-`** (`j'étais`, `il était`).",
                "Use `imparfait` for states, descriptions, weather (`il faisait froid`), and repeated habits (`avant, je travaillais toujours`).",
            ],
            "contrasts": [
                {"left": "j'ai travaillé", "right": "je travaillais", "note": "Completed event yesterday vs ongoing habit/background", "audioText": "j'ai travaillé, je travaillais"},
                {"left": "il fait beau", "right": "il faisait beau", "note": "Today's weather vs past backdrop weather", "audioText": "il fait beau, il faisait beau"},
            ],
        },
        "builds": [
            bld("tiles", "Before, I lived in Paris and worked a lot.", "Avant, j'habitais à Paris et je travaillais beaucoup", ["avant", "j'", "habitais", "à", "Paris", "et", "Je", "travaillais", "beaucoup"], ["avais", "étais"], ["Avant j'habitais à Paris et je travaillais beaucoup", "Avant, j'habitais à Paris et je travaillais beaucoup"], "imparfait for past habits", "Avant, j'habitais à Paris et je travaillais beaucoup.", {"habitais": "used to live", "travaillais": "used to work"}),
            bld("tiles", "Yesterday I was tired, but happy.", "Hier, j'étais fatigué mais content", ["hier", "j'", "étais", "fatigué", "mais", "content"], ["avais", "faisait"], ["Hier j'étais fatigué mais content", "Hier, j'étais fatigué mais content"], "feelings/states in past use imparfait", "Hier, j'étais fatigué mais content.", {"étais": "was"}),
            bld("tiles", "Saturday it was nice out and we had time.", "Samedi, il faisait beau et nous avions le temps", ["samedi", "il", "faisait", "beau", "et", "nous", "avions", "le", "temps"], ["fait", "avons"], ["Samedi il faisait beau et nous avions le temps", "Samedi, il faisait beau et nous avions le temps"], "il faisait = weather backdrop", "Samedi, il faisait beau et nous avions le temps.", {"faisait": "was (weather)", "avions": "had (we)"}),
            bld("text", "Type in French: 'She was always happy here'", "Elle était toujours contente ici", ["elle", "était", "toujours", "contente", "ici"], [], ["Elle était toujours contente ici"], "était + fem. contente", "Elle était toujours contente ici.", {"était": "was", "toujours": "always"}),
            bld("text", "Type in French: 'Did you have a problem before?' (vous)", "Vous aviez un problème avant ?", ["vous", "aviez", "un", "problème", "avant"], [], ["Vous aviez un problème avant", "Vous aviez un problème avant ?", "Est-ce que vous aviez un problème avant ?"], "nous avions -> aviez", "Vous aviez un problème avant ?"),
        ],
        "dialogue": {
            "title": "Remembering Old Habits",
            "plays": 2,
            "turns": [
                turn("Paul", "Avant, tu habitais en France ?", ["avant", "tu", "habitais", "en France"], "Before, did you live in France?"),
                turn("Ananya", "Oui ! Je travaillais à Paris et il faisait toujours froid le matin.", ["Oui", "Je", "travaillais", "à", "Paris", "et", "il", "faisait", "toujours", "froid", "le", "matin"], "Yes! I worked in Paris and it was always cold in the morning."),
                turn("Paul", "Mais tu étais contente ?", ["mais", "tu", "étais", "contente"], "But were you happy?"),
            ],
            "questions": [
                qst("What does Ananya say about mornings in Paris back then?", ["It was always hot", "It was always cold", "She stayed home"], 1, "il faisait toujours froid le matin."),
                qst("Which tense describes her old routine?", ["Imparfait (-ais/-ait)", "Futur", "Imperative"], 0, "habitais, travaillais, faisait, étais."),
            ],
        },
        "checkout": {
            "scenario": "Describe how things were on your past trip.",
            "promptEn": "Say: 'Before, I lived in France. It was nice out and I was very happy.'",
            "tokens": ["avant", "j'", "habitais", "en France", "il", "faisait", "beau", "et", "j'", "étais", "très", "content"],
            "distractors": ["travaillais", "fatigué"],
            "accepted": ["Avant j'habitais en France il faisait beau et j'étais très content", "Avant, j'habitais en France. Il faisait beau et j'étais très content."],
            "sample": "Avant, j'habitais en France. Il faisait beau et j'étais très content.",
            "hint": "avant j'habitais en France + il faisait beau et j'étais très content",
        },
    },
    {
        "id": "fr-a2-2", "lang": "fr", "level": "A2", "ord": 18,
        "chapter": "DELF A2 · Storytelling, Reflexives & Pronouns",
        "title": "Backdrop vs Action: `Imparfait` vs `Passé Composé`",
        "subtitle": "Tell real stories combining what was happening with what suddenly happened.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("pendant que", "pahn-dahn kuh", "while", "continuous backdrop", "pendant que", "vocab", ["pendant que", "pendant"]),
            brk("soudain", "soo-dan", "suddenly", "triggers passé composé action!", "soudain", "vocab"),
            brk("dormais", "dor-meh", "was sleeping", "dormir -> imparfait", "je dormais", "grammar", ["dormais", "dormait"]),
            brk("lisais", "lee-zeh", "was reading", "lire -> imparfait", "je lisais", "grammar", ["lisais", "lisait"]),
            brk("mangeais", "mahn-zheh", "was eating", "manger -> imparfait", "je mangeais", "grammar", ["mangeais", "mangeait"]),
            brk("est arrivé", "eh ah-ree-veh", "arrived (with être!)", "arriver takes être", "il est arrivé", "grammar", ["est arrivé", "est arrivée", "suis arrivé", "arrivé"]),
            brk("a téléphoné", "ah teh-leh-fo-neh", "called / telephoned", "téléphoner -> passé composé", "elle a téléphoné", "grammar", ["a téléphoné", "ai téléphoné", "téléphoné"]),
            brk("a commencé", "ah ko-mahn-seh", "started / began", "commencer -> a commencé", "ça a commencé", "grammar", ["a commencé", "ai commencé"]),
            brk("pluie", "plwee", "rain (la pluie)", "il pleuvait / la pluie", "la pluie", "vocab"),
        ],
        "blueprint": {
            "headline": "Movie Camera Rule: Scene (`Imparfait`) vs Cut/Event (`Passé Composé`)",
            "bullets": [
                "Think of a film: **`Imparfait`** sets the camera backdrop (`Je lisais un livre`, `Il faisait beau`).",
                "**`Passé composé`** is the sudden event that cuts into the scene (`soudain, Paul a téléphoné` / `le train est arrivé`).",
                "Notice: Verbs of movement/arrival (`arriver`, `aller`, `venir`) use **`être`** in passé composé (`est arrivé`, `suis arrivé`).",
            ],
            "contrasts": [
                {"left": "Je mangeais", "right": "il a téléphoné", "note": "Ongoing background action vs interrupting event", "audioText": "Je mangeais quand il a téléphoné."},
                {"left": "J'ai travaillé", "right": "Le train est arrivé", "note": "avoir verbs vs être movement verbs", "audioText": "J'ai travaillé. Le train est arrivé."},
            ],
        },
        "builds": [
            bld("tiles", "I was reading a book when my friend called.", "Je lisais un livre quand mon ami a téléphoné", ["Je", "lisais", "un", "livre", "quand", "mon", "ami", "a téléphoné"], ["a commencé", "dormais"], ["Je lisais un livre quand mon ami a téléphoné"], "lisais (scene) + a téléphoné (event)", "Je lisais un livre quand mon ami a téléphoné.", {"lisais": "was reading", "a téléphoné": "called"}),
            bld("tiles", "He was eating, and suddenly the train arrived.", "Il mangeait, et soudain le train est arrivé", ["il", "mangeait", "et", "soudain", "le", "train", "est arrivé"], ["lisait", "a téléphoné"], ["Il mangeait et soudain le train est arrivé", "Il mangeait, et soudain le train est arrivé"], "arriver uses être -> est arrivé", "Il mangeait, et soudain le train est arrivé.", {"mangeait": "was eating", "soudain": "suddenly"}),
            bld("tiles", "While I was sleeping, the rain started.", "Pendant que je dormais, la pluie a commencé", ["pendant que", "Je", "dormais", "la", "pluie", "a commencé"], ["est arrivé", "mangeait"], ["Pendant que je dormais la pluie a commencé", "Pendant que je dormais, la pluie a commencé"], "pendant que + imparfait", "Pendant que je dormais, la pluie a commencé.", {"pendant que": "while", "pluie": "rain"}),
            bld("text", "Type in French: 'I arrived at the hotel yesterday'", "Je suis arrivé à l'hôtel hier", ["Je", "suis", "arrivé", "à", "l'hôtel", "hier"], [], ["Je suis arrivé à l'hôtel hier", "Je suis arrivée à l'hôtel hier"], "arriver takes être -> je suis arrivé", "Je suis arrivé à l'hôtel hier."),
            bld("text", "Type in French: 'Wait: she called yesterday morning'", "Elle a téléphoné hier matin", ["elle", "a téléphoné", "hier", "matin"], [], ["Elle a téléphoné hier matin"], "elle a téléphoné", "Elle a téléphoné hier matin."),
        ],
        "dialogue": {
            "title": "Missed Call Story",
            "plays": 2,
            "turns": [
                turn("Marc", "Tu as téléphoné hier soir ?", ["tu", "as", "téléphoné", "hier", "soir"], "Did you call yesterday evening?"),
                turn("Claire", "Désolée ! Quand tu as téléphoné, je dormais, parce que j'étais très fatiguée.", ["désolée", "quand", "tu", "as", "téléphoné", "Je", "dormais", "parce que", "j'", "étais", "très", "fatiguée"], "Sorry! When you called, I was sleeping because I was very tired."),
            ],
            "questions": [
                qst("What was Claire doing when Marc called?", ["Eating at a restaurant", "Sleeping (je dormais)", "Reading a book"], 1, "je dormais = I was sleeping."),
                qst("Why was she asleep?", ["She was very tired", "It was raining", "Her train left early"], 0, "parce que j'étais très fatiguée."),
            ],
        },
        "checkout": {
            "scenario": "Explain what happened while you were eating.",
            "promptEn": "Say: 'While I was eating, my sister arrived and the rain started.'",
            "tokens": ["pendant que", "Je", "mangeais", "ma", "sœur", "est arrivée", "et", "la", "pluie", "a commencé"],
            "distractors": ["dormais", "soudain"],
            "accepted": ["Pendant que je mangeais ma sœur est arrivée et la pluie a commencé", "Pendant que je mangeais, ma sœur est arrivée et la pluie a commencé"],
            "sample": "Pendant que je mangeais, ma sœur est arrivée et la pluie a commencé.",
            "hint": "pendant que je mangeais, ma sœur est arrivée et la pluie a commencé",
        },
    },
    {
        "id": "fr-a2-3", "lang": "fr", "level": "A2", "ord": 19,
        "chapter": "DELF A2 · Storytelling, Reflexives & Pronouns",
        "title": "Daily Routine & Reflexive Verbs (`se lever, s'habiller, se dépêcher`)",
        "subtitle": "Talk smoothly about your morning routine in present AND past (using `être`).",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("me", "muh", "myself (je me...)", "reflexive pronoun", "je me", "grammar", ["me", "m'"]),
            brk("te", "tuh", "yourself (tu te...)", "tu te", "tu te", "grammar", ["te", "t'"]),
            brk("se", "suh", "himself/herself/themselves", "il/elle/ils se", "il se", "grammar", ["se", "s'"]),
            brk("lève", "lev", "get up (je me lève)", "se lever -> je me lève / nous levons", "je me lève", "grammar", ["lève", "lèves", "levons", "levez", "levé", "levée"]),
            brk("prépare", "preh-par", "get ready (je me prépare)", "se préparer", "je me prépare", "grammar", ["prépare", "prépares", "préparons", "préparez", "préparé"]),
            brk("dépêche", "deh-pesh", "hurry (je me dépêche)", "se dépêcher", "je me dépêche", "grammar", ["dépêche", "dépêchez", "dépêché", "dépêchée"]),
            brk("couche", "koosh", "go to bed (je me couche)", "se coucher", "je me couche", "grammar", ["couche", "couché", "couchée"]),
            brk("tôt", "toh", "early", "silent -t!", "tôt", "vocab"),
            brk("tard", "tar", "late", "silent -d!", "tard", "vocab"),
            brk("tous les jours", "too leh zhoor", "every day", "habit phrase", "tous les jours", "vocab"),
        ],
        "blueprint": {
            "headline": "Reflexives Bounce Back on Yourself — And ALWAYS Use `être` in the Past",
            "bullets": [
                "Actions you do to yourself carry a mirror pronoun right BEFORE the verb: `je ME lève` (I get myself up), `nous NOUS préparons`, `vous VOUS dépêchez`.",
                "In the past tense (`passé composé`), EVERY reflexive verb takes **`être`**: `je me SUIS levé(e) tôt` (never `j'ai`).",
            ],
            "contrasts": [
                {"left": "je me lève", "right": "je me suis levé", "note": "I get up vs I got up (être mandatory!)", "audioText": "je me lève, je me suis levé"},
                {"left": "tôt", "right": "tard", "note": "silent -t (toh) vs silent -d (tar)", "audioText": "tôt, tard"},
            ],
        },
        "builds": [
            bld("tiles", "Every day I get up early.", "Tous les jours, je me lève tôt", ["tous les jours", "Je", "me", "lève", "tôt"], ["tard", "se"], ["Tous les jours je me lève tôt", "Tous les jours, je me lève tôt"], "je -> me lève", "Tous les jours, je me lève tôt."),
            bld("tiles", "Are you getting ready early? (formal)", "Vous vous préparez tôt ?", ["vous", "vous", "préparez", "tôt"], ["nous", "me"], ["Vous vous préparez tôt", "Vous vous préparez tôt ?"], "vous -> vous préparez", "Vous vous préparez tôt ?"),
            bld("tiles", "Yesterday I went to bed late.", "Hier, je me suis couché tard", ["hier", "Je", "me", "suis", "couché", "tard"], ["ai", "tôt"], ["Hier je me suis couché tard", "Hier, je me suis couché tard", "Hier je me suis couchée tard"], "reflexives take être in past!", "Hier, je me suis couché tard."),
            bld("text", "Type in French: 'She got up early yesterday'", "Elle s'est levée tôt hier", ["elle", "s'", "est", "levé", "tôt", "hier"], [], ["Elle s'est levée tôt hier", "Elle s'est levé tôt hier"], "se + est -> s'est", "Elle s'est levée tôt hier."),
            bld("text", "Type in French: 'I get ready and I hurry'", "Je me prépare et je me dépêche", ["Je", "me", "prépare", "et", "Je", "me", "dépêche"], [], ["Je me prépare et je me dépêche"], "both verbs take me", "Je me prépare et je me dépêche."),
        ],
        "dialogue": {
            "title": "Busy Monday Morning",
            "plays": 2,
            "turns": [
                turn("Paul", "Tu te lèves tôt tous les jours ?", ["tu", "te", "lèves", "tôt", "tous les jours"], "Do you get up early every day?"),
                turn("Ananya", "Oui, mais hier soir je me suis couchée tard, et ce matin je me suis dépêchée.", ["Oui", "mais", "hier", "soir", "Je", "me", "suis", "couché", "tard", "et", "ce", "matin", "Je", "me", "suis", "dépêché"], "Yes, but last night I went to bed late, and this morning I hurried."),
            ],
            "questions": [
                qst("When did Ananya go to bed last night?", ["Early", "Late (tard)", "Not mentioned"], 1, "je me suis couchée tard."),
                qst("Why did she hurry this morning?", ["She got up after going to bed late", "No metro", "Rain"], 0, "She went to bed late and hurried."),
            ],
        },
        "checkout": {
            "scenario": "Describe your morning today vs yesterday evening.",
            "promptEn": "Say: 'Yesterday I went to bed late, and today I got up early and I'm getting ready.'",
            "tokens": ["hier", "Je", "me", "suis", "couché", "tard", "et", "aujourd'hui", "Je", "me", "suis", "lève", "tôt", "et", "Je", "me", "prépare"],
            "distractors": ["ai", "dépêche"],
            "accepted": ["Hier je me suis couché tard et aujourd'hui je me suis levé tôt et je me prépare", "Hier, je me suis couché tard, et aujourd'hui je me suis levé tôt et je me prépare"],
            "sample": "Hier, je me suis couché tard, et aujourd'hui je me suis levé tôt et je me prépare.",
            "hint": "Use me suis + couché/levé",
        },
    },
    {
        "id": "fr-a2-4", "lang": "fr", "level": "A2", "ord": 20,
        "chapter": "DELF A2 · Storytelling, Reflexives & Pronouns",
        "title": "Object Pronouns (`le, la, les, lui, leur`) Before the Verb",
        "subtitle": "Stop repeating nouns (`Je le vois`, `Je lui parle`) like fluent speakers.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("le / la (pron.)", "luh / lah", "him / it / her (direct object)", "BEFORE verb: Je le vois = I see him/it", "je le vois", "grammar", ["le", "la", "l'"]),
            brk("lui", "lwee", "to him / to her (indirect)", "replaces à + person: Je lui parle", "je lui parle", "grammar"),
            brk("leur", "luhr", "to them (indirect)", "replaces à + plural people", "je leur parle", "grammar"),
            brk("connais", "ko-neh", "know (person / place)", "je le connais = I know him!", "je connais", "grammar", ["connais", "connaît", "connaissons"]),
            brk("donne", "don", "give(s)", "je lui donne = I give him/her", "je donne", "grammar", ["donne", "donné", "donner"]),
            brk("vois", "vwa", "see(s) (je/tu vois)", "je le vois", "je vois", "grammar", ["vois", "voit"]),
            brk("voisins", "vwa-zan", "neighbors", "mes voisins", "les voisins", "vocab"),
            brk("cadeau", "ka-doh", "gift (masc.)", "un cadeau", "un cadeau", "vocab"),
            brk("souvent", "soo-vahn", "often", "souvent", "souvent", "vocab"),
        ],
        "blueprint": {
            "headline": "Object Pronouns Jump IN FRONT of the Verb",
            "bullets": [
                "English says `'I see IT'`. French puts the pronoun BEFORE the verb: **`Je LE vois`** (`I it see`), **`Je LA connais`** (`I her know`).",
                "Watch for **`à`** (to someone): `parler à Paul` / `donner à Marie` uses **`lui`** (`to him/her`) or **`leur`** (`to them`) — `Je LUI parle` (I speak to him/her), `Je LEUR donne un cadeau` (I give them a gift).",
            ],
            "contrasts": [
                {"left": "Je le connais", "right": "Je lui parle", "note": "Direct (no à: le/la) vs Indirect (à someone: lui/leur)", "audioText": "Je le connais. Je lui parle."},
                {"left": "Je lui donne", "right": "Je leur donne", "note": "to one person (lui) vs to several people (leur)", "audioText": "Je lui donne. Je leur donne."},
            ],
        },
        "builds": [
            bld("tiles", "My brother? I see him often!", "Mon frère ? Je le vois souvent !", ["mon", "frère", "Je", "le", "vois", "souvent"], ["lui", "leur"], ["Mon frère Je le vois souvent", "Mon frère ? Je le vois souvent !"], "voir someone directly -> le/la", "Je le vois souvent !"),
            bld("tiles", "My friend (f.)? I talk to her every day.", "Mon amie ? Je lui parle tous les jours", ["mon", "amie", "Je", "lui", "parle", "tous les jours"], ["la", "leur"], ["Mon amie Je lui parle tous les jours", "Mon amie ? Je lui parle tous les jours"], "parler À quelqu'un -> lui", "Je lui parle tous les jours."),
            bld("tiles", "My neighbors? I give them a gift.", "Mes voisins ? Je leur donne un cadeau", ["mes", "voisins", "Je", "leur", "donne", "un", "cadeau"], ["les", "lui"], ["Mes voisins Je leur donne un cadeau", "Mes voisins ? Je leur donne un cadeau"], "donner À plural people -> leur", "Je leur donne un cadeau."),
            bld("text", "Type in French: 'Do you know him? (tu)'", "Tu le connais ?", ["tu", "le", "connais"], [], ["Tu le connais", "Tu le connais ?"], "le before connais", "Tu le connais ?"),
            bld("text", "Type in French: 'I gave him the ticket yesterday'", "Je lui ai donné le billet hier", ["Je", "lui", "ai", "donné", "le", "billet", "hier"], [], ["Je lui ai donné le billet hier"], "pronoun BEFORE auxiliary ai!", "Je lui ai donné le billet hier."),
        ],
        "dialogue": {
            "title": "Helpful Neighbors",
            "plays": 2,
            "turns": [
                turn("Sophie", "Tu connais les voisins ?", ["tu", "connais", "les", "voisins"], "Do you know the neighbors?"),
                turn("Marc", "Oui, je les vois souvent ! Hier, je leur ai parlé et je leur ai donné du fromage.", ["Oui", "Je", "les", "vois", "souvent", "hier", "Je", "leur", "ai", "parlé", "et", "Je", "leur", "ai", "donné", "du", "fromage"], "Yes, I see them often! Yesterday I spoke to them and gave them some cheese."),
            ],
            "questions": [
                qst("Does Marc see the neighbors often?", ["Never", "Yes, often (je les vois souvent)", "Only Sundays"], 1, "je les vois souvent."),
                qst("Why did Marc use 'leur' in 'je leur ai parlé'?", ["Direct object", "Indirect 'parler à' plural people", "Possessive"], 1, "parler À + plural -> leur."),
            ],
        },
        "checkout": {
            "scenario": "Reply concisely using object pronouns instead of repeating nouns.",
            "promptEn": "Say: 'My sister? I see her tomorrow and I'm giving her a gift.'",
            "tokens": ["ma", "sœur", "Je", "la", "vois", "demain", "et", "Je", "lui", "donne", "un", "cadeau"],
            "distractors": ["leur", "le"],
            "accepted": ["Ma sœur je la vois demain et je lui donne un cadeau", "Ma sœur ? Je la vois demain et je lui donne un cadeau."],
            "sample": "Ma sœur ? Je la vois demain et je lui donne un cadeau.",
            "hint": "voir -> la; donner à -> lui",
        },
    },
    {
        "id": "fr-a2-5", "lang": "fr", "level": "A2", "ord": 21,
        "chapter": "DELF A2 · Storytelling, Reflexives & Pronouns",
        "title": "The Magic Shortcuts `y` (There) & `en` (Some / Of It)",
        "subtitle": "Never repeat places (`J'y vais`) or quantities (`J'en prends deux`) again.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("y", "ee", "there / to it (replaces à/en/dans + place)", "J'y vais = I'm going there", "j'y vais", "grammar"),
            brk("en", "ahn", "some / of it / any (replaces de + noun)", "J'en veux = I want some", "j'en veux", "grammar"),
            brk("j'y", "zhee", "I + y (elision)", "J'y travaille", "j'y vais", "grammar"),
            brk("j'en", "zhahn", "I + en (elision)", "J'en ai deux", "j'en ai", "grammar"),
            brk("acheté", "ah-shuh-teh", "bought (acheter -> acheté)", "j'en ai acheté", "acheté", "grammar", ["acheté", "achète", "acheter"]),
            brk("pommes", "pom", "apples", "des pommes", "les pommes", "vocab", ["pomme", "pommes"]),
            brk("supermarché", "sew-pehr-mar-sheh", "supermarket", "au supermarché", "au supermarché", "vocab"),
            brk("encore", "ahn-kor", "still / more / again", "j'en veux encore", "encore", "vocab"),
        ],
        "blueprint": {
            "headline": "`y` = Places (`à / en`) · `en` = Amounts (`de / du / des` + Numbers)",
            "bullets": [
                "Whenever a place starts with `à, au, en` (`à Paris`, `au supermarché`, `en France`), replace the whole phrase with **`y`** before the verb: `Tu vas au supermarché ? -> Oui, j'Y vais !`",
                "Whenever something has `de, du, de la, des` OR a number (`deux croissants`), replace the noun with **`en`**, keeping any number at the end: `Vous avez des pommes ? -> Oui, j'EN ai trois !`",
            ],
            "contrasts": [
                {"left": "J'y vais", "right": "J'en veux", "note": "Going THERE (y) vs Wanting SOME (en)", "audioText": "J'y vais. J'en veux."},
                {"left": "J'en ai deux", "right": "Je n'en ai pas", "note": "Keep number at the end (deux) when affirmative!", "audioText": "J'en ai deux. Je n'en ai pas."},
            ],
        },
        "builds": [
            bld("tiles", "Paris? I'm going there tomorrow!", "Paris ? J'y vais demain !", ["Paris", "j'y", "vais", "demain"], ["j'en", "au"], ["Paris J'y vais demain", "Paris ? J'y vais demain !"], "à Paris -> y", "J'y vais demain !"),
            bld("tiles", "Croissants? I bought two of them.", "Des croissants ? J'en ai acheté deux.", ["des", "croissants", "j'en", "ai", "acheté", "deux"], ["j'y", "les"], ["Des croissants j'en ai acheté deux", "Des croissants ? J'en ai acheté deux."], "number at end + en before ai!", "J'en ai acheté deux."),
            bld("tiles", "Do you want more coffee? Yes, I want some.", "Oui, j'en veux encore.", ["Oui", "j'en", "veux", "encore"], ["j'y", "du"], ["Oui j'en veux encore", "Oui, j'en veux encore."], "du café -> en", "Oui, j'en veux encore !"),
            bld("text", "Type in French: 'Wait: we live there (in France)'", "Nous y habitons", ["nous", "y", "habitons"], [], ["Nous y habitons"], "y before habitons", "Nous y habitons."),
            bld("text", "Type in French: 'I don't have any apples / I don't have any'", "Je n'en ai pas", ["Je", "n'", "en", "ai", "pas"], [], ["Je n'en ai pas"], "n' + en + ai pas", "Je n'en ai pas."),
        ],
        "dialogue": {
            "title": "Market Errand",
            "plays": 2,
            "turns": [
                turn("Claire", "Tu vas au supermarché ? Nous n'avons pas de pommes.", ["tu", "vas", "au", "supermarché", "nous", "n'", "avons", "pas de", "pommes"], "Are you going to the supermarket? We have no apples."),
                turn("Paul", "Oui, j'y vais ce soir, et je vais en acheter quatre.", ["Oui", "j'y", "vais", "ce soir", "et", "Je", "vais", "en", "acheter", "quatre"], "Yes, I'm going there tonight, and I'm going to buy four of them."),
            ],
            "questions": [
                qst("What does 'y' in 'j'y vais' replace?", ["Apples", "To the supermarket (au supermarché)", "Money"], 1, "au supermarché -> y."),
                qst("How many apples will Paul buy?", ["Two", "Four ('en acheter quatre')", "None"], 1, "en replaces pommes, leaving quatre at the end."),
            ],
        },
        "checkout": {
            "scenario": "Answer both questions naturally using `y` and `en`.",
            "promptEn": "Say: 'The supermarket? I'm going there today and I'm buying some apples, I want three.'",
            "tokens": ["le", "supermarché", "j'y", "vais", "aujourd'hui", "et", "j'en", "veux", "trois"],
            "distractors": ["acheté", "encore"],
            "accepted": ["Le supermarché j'y vais aujourd'hui et j'en veux trois", "Le supermarché ? J'y vais aujourd'hui et j'en veux trois."],
            "sample": "Le supermarché ? J'y vais aujourd'hui et j'en veux trois.",
            "hint": "j'y vais (place) + j'en veux trois (amount)",
        },
    },
    {
        "id": "fr-a2-6", "lang": "fr", "level": "A2", "ord": 22,
        "chapter": "DELF A2 · Storytelling, Reflexives & Pronouns",
        "title": "`Futur Simple`, Comparatives & `qui / que` (DELF A2 Capstone)",
        "subtitle": "Talk about next year (`j'irai, ce sera`), compare options (`plus... que`), and link clauses.",
        "estMin": 9, "ltTracks": [],
        "bricks": [
            brk("irai", "ee-reh", "will go (je)", "aller -> irai / ira / irons", "j'irai", "grammar", ["irai", "ira", "irons", "irez"]),
            brk("serai", "suh-reh", "will be (je)", "être -> serai / sera (ce sera!)", "ce sera", "grammar", ["serai", "sera", "serons"]),
            brk("aurai", "oh-reh", "will have (je)", "avoir -> aurai / aura", "j'aurai", "grammar", ["aurai", "aura"]),
            brk("ferai", "fuh-reh", "will do/make (je)", "faire -> ferai / fera", "je ferai", "grammar", ["ferai", "fera"]),
            brk("plus", "plew", "more (comparison)", "plus cher que...", "plus", "grammar"),
            brk("moins", "mwan", "less", "moins cher que...", "moins", "grammar"),
            brk("cher", "shehr", "expensive (m/f cher/chère)", "c'est trop cher", "cher", "vocab", ["cher", "chère"]),
            brk("que (compare/rel)", "kuh", "than / which / whom", "plus grand que / le livre que j'ai lu", "que", "grammar", ["que", "qu'"]),
            brk("qui", "kee", "who / which (subject)", "l'ami qui travaille", "qui", "grammar"),
            brk("de", "duh", "of / from", "preposition", "de", "grammar"),
            brk("année prochaine", "ah-neh pro-shen", "next year", "l'année prochaine", "prochaine", "vocab", ["l'année", "prochaine"]),
        ],
        "blueprint": {
            "headline": "`qui` (Acts) vs `que` (Receives Action) + `Futur Simple` Stems",
            "bullets": [
                "To connect two clauses: **`qui`** is immediately followed by a VERB (`le train QUI arrive` = the train THAT arrives). **`que`** is followed by a SUBJECT (`le livre QUE j'ai acheté` = the book THAT I bought).",
                "`Futur simple` adds `-ai / -as / -a / -ons / -ez / -ont` onto the future stem (`ce sera` = it will be, `j'irai` = I'll go, `je ferai` = I'll do).",
                "Comparisons: `plus [adj] que` (more... than) vs `moins [adj] que` (less... than).",
            ],
            "contrasts": [
                {"left": "le train QUI arrive", "right": "le train QUE je prends", "note": "qui + verb vs que + subject + verb", "audioText": "le train qui arrive. le train que je prends."},
                {"left": "c'est cher", "right": "ce sera moins cher", "note": "is expensive -> will be less expensive", "audioText": "c'est cher, ce sera moins cher"},
            ],
        },
        "builds": [
            bld("tiles", "Next year I will go to France.", "L'année prochaine, j'irai en France", ["l'année", "prochaine", "j'", "irai", "en France"], ["serai", "suis"], ["L'année prochaine j'irai en France", "L'année prochaine, j'irai en France"], "aller future stem -> irai", "L'année prochaine, j'irai en France."),
            bld("tiles", "The train is more expensive than the bus (use café vs restaurant).", "Le restaurant est plus cher que le café", ["le", "restaurant", "est", "plus", "cher", "que", "le", "café"], ["moins", "qui"], ["Le restaurant est plus cher que le café"], "plus + adj + que", "Le restaurant est plus cher que le café."),
            bld("tiles", "Here is the friend who works in Paris.", "Mon ami qui travaille à Paris", ["mon", "ami", "qui", "travaille", "à", "Paris"], ["que", "est"], ["Mon ami qui travaille à Paris"], "verb right after -> qui", "Mon ami qui travaille à Paris."),
            bld("text", "Type in French: 'The gift that I bought is small'", "Le cadeau que j'ai acheté est petit", ["le", "cadeau", "que", "j'ai", "acheté", "est", "petit"], [], ["Le cadeau que j'ai acheté est petit"], "subject j'ai right after -> que", "Le cadeau que j'ai acheté est petit."),
            bld("text", "Type in French: 'Tomorrow it will be great!'", "Demain ce sera super", ["demain", "ce", "sera", "super"], [], ["Demain ce sera super", "Demain, ce sera super"], "ce sera = it will be", "Demain, ce sera super !"),
        ],
        "dialogue": {
            "title": "Planning Next Year",
            "plays": 2,
            "turns": [
                turn("Marc", "L'année prochaine, vous irez à Paris ?", ["l'année", "prochaine", "vous", "irez", "à", "Paris"], "Next year, will you go to Paris?"),
                turn("Ananya", "Oui ! J'aurai plus de temps, et l'hôtel que j'ai vu sera moins cher.", ["Oui", "j'", "aurai", "plus", "de", "temps", "et", "l'hôtel", "que", "j'ai", "vu", "sera", "moins", "cher"], "Yes! I'll have more time, and the hotel that I saw will be less expensive."),
            ],
            "questions": [
                qst("Why is the hotel better next year?", ["It's free", "It will be less expensive (moins cher)", "It's bigger"], 1, "sera moins cher."),
                qst("Why does 'l'hôtel que j'ai vu' use QUE instead of QUI?", ["Because 'j'ai vu' has a subject (je)", "Because hôtel is masculine", "Plural agreement"], 0, "Subject + verb follows que."),
            ],
        },
        "checkout": {
            "scenario": "DELF A2 Capstone: talk about next year and compare two options.",
            "promptEn": "Say: 'Next year I will go to France. It will be less expensive than Paris, and it will be great!'",
            "tokens": ["l'année", "prochaine", "j'", "irai", "en France", "ce", "sera", "moins", "cher", "que", "Paris", "et", "ce", "sera", "super"],
            "distractors": ["qui", "aurai"],
            "accepted": ["L'année prochaine j'irai en France ce sera moins cher que Paris et ce sera super", "L'année prochaine, j'irai en France. Ce sera moins cher que Paris et ce sera super !"],
            "sample": "L'année prochaine, j'irai en France. Ce sera moins cher que Paris et ce sera super !",
            "hint": "j'irai en France + ce sera moins cher que Paris + ce sera super",
        },
    },
]

FR_UPPER_UNITS.extend([
    # --- DELF B1 ---
    {
        "id": "fr-b1-1", "lang": "fr", "level": "B1", "ord": 23,
        "chapter": "DELF B1 · Opinions, Subjunctive & Nuance",
        "title": "`Conditionnel Présent` & `Si + Imparfait -> Conditionnel`",
        "subtitle": "Express polite advice, wishes, and hypothetical situations smoothly.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("si", "see", "if", "si + imparfait -> conditionnel! (elision: s'il)", "si", "grammar", ["si", "s'il"]),
            brk("serais", "suh-reh", "would be (je/tu)", "être future stem ser- + imparfait -ais!", "je serais", "grammar", ["serais", "serait", "serions"]),
            brk("aurais", "oh-reh", "would have (je/tu)", "avoir aur- + -ais", "j'aurais", "grammar", ["aurais", "aurait"]),
            brk("irais", "ee-reh", "would go (je/tu)", "aller ir- + -ais", "j'irais", "grammar", ["irais", "irait"]),
            brk("ferais", "fuh-reh", "would do (je/tu)", "faire fer- + -ais", "je ferais", "grammar", ["ferais", "ferait"]),
            brk("pourrais", "poo-reh", "could (polite)", "pouvoir pourr- + -ais", "je pourrais", "grammar", ["pourrais", "pourrait", "pourriez"]),
            brk("devrais", "duh-vreh", "should / ought to", "devoir devr- + -ais", "tu devrais", "grammar", ["devrais", "devrait"]),
            brk("mieux", "myuh", "better", "ce serait mieux", "mieux", "vocab"),
            brk("vacances", "va-kahns", "vacation (always plural: les vacances)", "les vacances", "les vacances", "vocab"),
        ],
        "blueprint": {
            "headline": "Future Stem + Imparfait Ending = Instant Conditionnel!",
            "bullets": [
                "You already learned `ser-` (be), `aur-` (have), `ir-` (go), `fer-` (do) in `futur simple` and `-ais / -ait / -ions` in `imparfait`. Glue them together: **`je serais`** (I would be), **`je pourrais`** (I could), **`tu devrais`** (you should).",
                "Hypothetical rule: NEVER put `-rais` right after `si`! Use **`Si + Imparfait, Conditionnel`**: `Si j'avais le temps, j'irais en France`.",
            ],
            "contrasts": [
                {"left": "tu dois partir", "right": "tu devrais partir", "note": "you must (blunt) vs you should (B1 polite nuance)", "audioText": "tu dois partir, tu devrais partir"},
                {"left": "Si j'avais...", "right": "je serais content", "note": "si + imparfait -> conditionnel result", "audioText": "Si j'avais le temps, j'irais en France."},
            ],
        },
        "builds": [
            bld("tiles", "If I had time, I would go to France.", "Si j'avais le temps, j'irais en France", ["si", "j'", "avais", "le", "temps", "j'", "irais", "en France"], ["aurai", "irai"], ["Si j'avais le temps j'irais en France", "Si j'avais le temps, j'irais en France"], "si + imparfait -> conditionnel", "Si j'avais le temps, j'irais en France."),
            bld("tiles", "You should take the train.", "Tu devrais prendre le train", ["tu", "devrais", "prendre", "le", "train"], ["dois", "pourrais"], ["Tu devrais prendre le train"], "devrais = should", "Tu devrais prendre le train."),
            bld("tiles", "It would be better tomorrow.", "Ce serait mieux demain", ["ce", "serait", "mieux", "demain"], ["sera", "ferait"], ["Ce serait mieux demain"], "ce serait = it would be", "Ce serait mieux demain."),
            bld("text", "Type in French: 'Could you come tomorrow? (formal)'", "Vous pourriez venir demain ?", ["vous", "pourriez", "venir", "demain"], [], ["Vous pourriez venir demain", "Vous pourriez venir demain ?"], "pourr- + -iez", "Vous pourriez venir demain ?"),
            bld("text", "Type in French: 'If I were in Paris, I would be happy'", "Si j'étais à Paris, je serais content", ["si", "j'", "étais", "à", "Paris", "Je", "serais", "content"], [], ["Si j'étais à Paris je serais content", "Si j'étais à Paris, je serais content"], "si j'étais + je serais", "Si j'étais à Paris, je serais content."),
        ],
        "dialogue": {
            "title": "Planning Vacation Advice",
            "plays": 2,
            "turns": [
                turn("Claire", "Si tu avais des vacances demain, tu ferais quoi ?", ["si", "tu", "avais", "des", "vacances", "demain", "tu", "ferais", "quoi"], "If you had vacation tomorrow, what would you do?"),
                turn("Paul", "J'irais à Paris ! Mais tu devrais venir avec moi, ce serait mieux.", ["j'", "irais", "à", "Paris", "mais", "tu", "devrais", "venir", "avec", "moi", "ce", "serait", "mieux"], "I'd go to Paris! You should come with me, it would be better."),
            ],
            "questions": [
                qst("Where would Paul go if he had vacation?", ["Supermarket", "Paris", "Home"], 1, "J'irais à Paris."),
                qst("What advice does Paul give Claire?", ["She shouldn't travel", "She should come with him", "She should work"], 1, "tu devrais venir avec moi."),
            ],
        },
        "checkout": {
            "scenario": "Give polite advice and state a hypothetical condition.",
            "promptEn": "Say: 'If I had vacation, I would go in France. It would be better, you should come.'",
            "tokens": ["si", "j'", "avais", "des", "vacances", "j'", "irais", "en France", "ce", "serait", "mieux", "tu", "devrais", "venir"],
            "distractors": ["aurais", "ferais"],
            "accepted": ["Si j'avais des vacances j'irais en France ce serait mieux tu devrais venir", "Si j'avais des vacances, j'irais en France. Ce serait mieux, tu devrais venir."],
            "sample": "Si j'avais des vacances, j'irais en France. Ce serait mieux, tu devrais venir.",
            "hint": "si j'avais + j'irais + ce serait mieux + tu devrais venir",
        },
    },
    {
        "id": "fr-b1-2", "lang": "fr", "level": "B1", "ord": 24,
        "chapter": "DELF B1 · Opinions, Subjunctive & Nuance",
        "title": "Subjunctive Necessity (`Il faut que` & `Je veux que`)",
        "subtitle": "Cross the #1 DELF B1 threshold: subjunctive triggers for necessity and will.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("il faut que", "eel foh kuh", "it is necessary that (+ subj.)", "triggers subjunctive!", "il faut que", "grammar", ["il faut que", "il faut qu'", "faut"]),
            brk("sois", "swa", "be (subj.: je/tu sois, il soit)", "être subjunctive!", "soit", "grammar", ["sois", "soit", "soyons", "soyez"]),
            brk("aie", "eh", "have (subj.: j'aie, il ait)", "avoir subjunctive!", "ait", "grammar", ["aie", "aies", "ait", "ayons"]),
            brk("fasse", "fas", "do / make (subj.)", "faire subjunctive!", "fasse", "grammar", ["fasse", "fassions", "fassiez"]),
            brk("puisse", "pwees", "can / be able (subj.)", "pouvoir subjunctive!", "puisse", "grammar", ["puisse", "puisses"]),
            brk("vienne", "vyen", "come (subj.)", "venir subjunctive!", "vienne", "grammar", ["vienne", "viennes"]),
            brk("prenne", "pren", "take (subj.)", "prendre subjunctive!", "prenne", "grammar", ["prenne", "prennes"]),
            brk("projet", "pro-zheh", "project (masc.)", "un projet", "le projet", "vocab"),
            brk("prêt", "preh", "ready (m/f prêt/prête)", "prêt pour demain", "prêt", "vocab", ["prêt", "prête"]),
        ],
        "blueprint": {
            "headline": "Two Different People + Will/Need = Subjunctive (`que`)",
            "bullets": [
                "Same subject uses an infinitive (`Je veux partir`). When TWO different subjects are linked by `il faut que` or `je veux que` (`I want YOU to...`), French switches the second verb to the **Subjunctive mood**!",
                "Take the `ils` present form (`ils prennent`, `ils viennent`), drop `-ent`, and add `-e / -es / -e`: `il faut qu'il PRENNE` / `que tu VIENNES`.",
                "Memorize the 4 high-frequency irregulars: `sois/soit` (be), `aie/ait` (have), `fasse` (do), `puisse` (can).",
            ],
            "contrasts": [
                {"left": "Je veux partir", "right": "Je veux que tu viennes", "note": "1 subject (infinitive) vs 2 subjects (que + subjunctive)", "audioText": "Je veux partir. Je veux que tu viennes."},
                {"left": "il est prêt", "right": "il faut qu'il soit prêt", "note": "fact (est) vs necessity (soit)", "audioText": "il est prêt. il faut qu'il soit prêt."},
            ],
        },
        "builds": [
            bld("tiles", "He needs to be ready tomorrow.", "Il faut qu'il soit prêt demain", ["il faut qu'", "il", "soit", "prêt", "demain"], ["est", "ait"], ["Il faut qu'il soit prêt demain"], "il faut que + être subjunctive (soit)", "Il faut qu'il soit prêt demain."),
            bld("tiles", "I want you to take the train.", "Je veux que tu prennes le train", ["Je", "veux", "que", "tu", "prennes", "le", "train"], ["prends", "viennes"], ["Je veux que tu prennes le train"], "2 subjects -> prennes", "Je veux que tu prennes le train."),
            bld("tiles", "We must do the project today.", "Il faut que nous fassions le projet aujourd'hui", ["il faut que", "nous", "fassions", "le", "projet", "aujourd'hui"], ["faisons", "ayons"], ["Il faut que nous fassions le projet aujourd'hui"], "nous subjunctive uses -ions: fassions", "Il faut que nous fassions le projet aujourd'hui."),
            bld("text", "Type in French: 'It is necessary that I have the ticket' (il faut que j'aie...)", "Il faut que j'aie le billet", ["il faut que", "j'", "aie", "le", "billet"], [], ["Il faut que j'aie le billet"], "avoir subjunctive -> j'aie", "Il faut que j'aie le billet."),
            bld("text", "Type in French: 'I want her to come with us' (avec nous)", "Je veux qu'elle vienne avec nous", ["Je", "veux", "qu'", "elle", "vienne", "avec", "nous"], [], ["Je veux qu'elle vienne avec nous"], "venir subjunctive -> vienne", "Je veux qu'elle vienne avec nous."),
        ],
        "dialogue": {
            "title": "Project Deadline",
            "plays": 2,
            "turns": [
                turn("Chef", "Pour le projet, il faut que vous soyez prêt lundi et que vous fassiez bien attention.", ["pour", "le", "projet", "il faut que", "vous", "soyez", "prêt", "lundi", "et", "que", "vous", "fassiez", "attention"], "For the project, you need to be ready Monday and pay attention."),
                turn("Marc", "Oui, mais il faut que j'aie plus de temps.", ["Oui", "mais", "il faut que", "j'", "aie", "plus", "de", "temps"], "Yes, but I need to have more time."),
            ],
            "questions": [
                qst("Why did the manager use 'soyez' and 'fassiez'?", ["Past tense", "Subjunctive triggered by 'il faut que'", "Future tense"], 1, "il faut que triggers subjunctive!"),
                qst("What does Marc say he needs?", ["More coffee", "More time (plus de temps)", "A train ticket"], 1, "il faut que j'aie plus de temps."),
            ],
        },
        "checkout": {
            "scenario": "Tell a teammate what is necessary before tomorrow's meeting.",
            "promptEn": "Say: 'I want you to be ready and it is necessary that you can come tomorrow.'",
            "tokens": ["Je", "veux", "que", "tu", "sois", "prêt", "et", "il faut que", "tu", "puisses", "venir", "demain"],
            "distractors": ["fasse", "es"],
            "accepted": ["Je veux que tu sois prêt et il faut que tu puisses venir demain"],
            "sample": "Je veux que tu sois prêt et il faut que tu puisses venir demain.",
            "hint": "tu sois + tu puisses venir",
        },
    },
    {
        "id": "fr-b1-3", "lang": "fr", "level": "B1", "ord": 25,
        "chapter": "DELF B1 · Opinions, Subjunctive & Nuance",
        "title": "Opinions & Emotions: `Je pense que` (Fact) vs `Je doute que` (Subjunctive)",
        "subtitle": "Know automatically when French opinions take normal Indicative vs Subjunctive.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("pense que", "pahns kuh", "think that (takes NORMAL indicative!)", "Je pense qu'il vient", "je pense que", "grammar", ["pense", "penses", "pensons"]),
            brk("crois que", "krwa kuh", "believe that (indicative)", "Je crois que c'est vrai", "je crois que", "grammar", ["crois", "croit"]),
            brk("doute que", "doot kuh", "doubt that (takes SUBJUNCTIVE!)", "Je doute qu'il soit ici", "je doute que", "grammar", ["doute", "doutes"]),
            brk("content que", "kohn-tahn kuh", "happy that (+ SUBJUNCTIVE!)", "emotion -> subjunctive!", "content que", "grammar", ["contente", "heureux"]),
            brk("trouve", "troov", "find / think (opinion)", "je trouve que c'est bien", "je trouve", "grammar", ["trouve", "trouves"]),
            brk("vrai", "vreh", "true", "c'est vrai", "vrai", "vocab"),
            brk("raison", "reh-zohn", "reason / right (avoir raison)", "tu as raison", "raison", "vocab"),
            brk("avis", "ah-vee", "opinion (à mon avis)", "à mon avis", "mon avis", "vocab", ["avis", "à mon avis"]),
            brk("facile", "fa-seel", "easy", "ce soit facile", "facile", "vocab"),
        ],
        "blueprint": {
            "headline": "Certainty (`penser, croire`) = Normal Tense · Emotion / Doubt = Subjunctive",
            "bullets": [
                "Subjunctive lives in the world of **heart, doubt, and wish** (`je suis content que`, `je doute que`, `j'ai peur que`), NOT neutral head facts.",
                "Watch the famous trap: `Je pense qu'il EST prêt` (Indicative, I think it's a fact) flips to `Je ne pense PAS qu'il SOIT prêt` (Subjunctive, doubt!).",
                "`À mon avis` ('In my opinion') + `Tu as raison` ('You're right') anchor every DELF B1 debate.",
            ],
            "contrasts": [
                {"left": "Je pense qu'il EST ici", "right": "Je doute qu'il SOIT ici", "note": "Belief (indicative) vs Doubt (subjunctive)", "audioText": "Je pense qu'il est ici. Je doute qu'il soit ici."},
                {"left": "Je crois que oui", "right": "Je suis content qu'il vienne", "note": "opinion vs emotional reaction (subjunctive)", "audioText": "Je suis content qu'il vienne."},
            ],
        },
        "builds": [
            bld("tiles", "In my opinion, I think it's true.", "À mon avis, je pense que c'est vrai", ["à mon avis", "Je", "pense", "que", "c'est", "vrai"], ["doute", "soit"], ["À mon avis je pense que c'est vrai", "À mon avis, je pense que c'est vrai"], "penser -> normal indicative", "À mon avis, je pense que c'est vrai."),
            bld("tiles", "I'm happy that you are here!", "Je suis content que tu sois ici !", ["Je", "suis", "content", "que", "tu", "sois", "ici"], ["es", "pense"], ["Je suis content que tu sois ici", "Je suis content que tu sois ici !"], "emotion -> subjunctive sois!", "Je suis content que tu sois ici !"),
            bld("tiles", "I doubt that he has the time.", "Je doute qu'il ait le temps", ["Je", "doute", "qu'", "il", "ait", "le", "temps"], ["a", "crois"], ["Je doute qu'il ait le temps"], "douter triggers subjunctive ait", "Je doute qu'il ait le temps."),
            bld("text", "Type in French: 'I think (find) that you are right' (trouve)", "Je trouve que tu as raison", ["Je", "trouve", "que", "tu", "as", "raison"], [], ["Je trouve que tu as raison"], "trouve que + tu as raison", "Je trouve que tu as raison."),
            bld("text", "Type in French: 'I believe that she will come' (use sera ici / viendra -> use arrive)", "Je crois qu'elle arrive demain", ["Je", "crois", "qu'", "elle", "arrive", "demain"], [], ["Je crois qu'elle arrive demain"], "crois que + indicative", "Je crois qu'elle arrive demain."),
        ],
        "dialogue": {
            "title": "Debating a Plan",
            "plays": 2,
            "turns": [
                turn("Claire", "À mon avis, il a raison. Je pense que le projet est bon.", ["à mon avis", "il", "a", "raison", "Je", "pense", "que", "le", "projet", "est", "bon"], "In my opinion, he is right. I think the project is good."),
                turn("Marc", "Moi, je doute que ce soit facile, mais je suis content que tu prennes le projet.", ["moi", "Je", "doute", "que", "ce", "soit", "facile", "mais", "Je", "suis", "content", "que", "tu", "prennes", "le", "projet"], "I doubt it's easy, but I'm glad you're taking the project."),
            ],
            "questions": [
                qst("What is Claire's opinion?", ["Paul is wrong", "Paul is right and the project is good", "She doubts it"], 1, "Paul a raison. Je pense que le projet est bon."),
                qst("Why does Marc use 'soit' and 'prennes'?", ["Doubt (je doute que) and emotion (content que)", "Past habit", "Future comparison"], 0, "Doubt and emotion both take subjunctive."),
            ],
        },
        "checkout": {
            "scenario": "Express agreement AND cautious doubt for DELF B1 Speaking.",
            "promptEn": "Say: 'In my opinion you are right, I'm happy that you are coming, but I doubt that we have time.'",
            "tokens": ["à mon avis", "tu", "as", "raison", "Je", "suis", "content", "que", "tu", "viennes", "mais", "Je", "doute", "que", "nous", "ayons", "le", "temps"],
            "distractors": ["avons", "es"],
            "accepted": ["À mon avis tu as raison je suis content que tu viennes mais je doute que nous ayons le temps", "À mon avis, tu as raison, je suis content que tu viennes mais je doute que nous ayons le temps."],
            "sample": "À mon avis, tu as raison, je suis content que tu viennes mais je doute que nous ayons le temps.",
            "hint": "emotion -> viennes; doubt -> ayons",
        },
    },
    {
        "id": "fr-b1-4", "lang": "fr", "level": "B1", "ord": 26,
        "chapter": "DELF B1 · Opinions, Subjunctive & Nuance",
        "title": "Before the Past: `Plus-que-parfait` (`avais déjà vu / étais parti`)",
        "subtitle": "Explain what HAD already happened earlier in a story.",
        "estMin": 7, "ltTracks": [],
        "bricks": [
            brk("déjà", "deh-zhah", "already", "j'avais déjà fini", "déjà", "vocab"),
            brk("fini", "fee-nee", "finished", "j'ai fini / j'avais fini", "fini", "grammar"),
            brk("oublié", "oo-blee-yeh", "forgotten", "j'avais oublié", "oublié", "grammar"),
            brk("perdu", "pehr-dew", "lost", "j'avais perdu", "perdu", "grammar"),
            brk("parti", "par-tee", "left (with être!)", "il était déjà parti", "parti", "grammar", ["parti", "partie"]),
            brk("clé", "kleh", "key (la clé)", "les clés", "la clé", "vocab", ["clé", "clés"]),
            brk("maison / porte", "port", "door (la porte)", "la porte", "la porte", "vocab"),
        ],
        "blueprint": {
            "headline": "`Imparfait (avais / étais) + Participle` = Past Before the Past",
            "bullets": [
                "Take the `passé composé` (`j'ai mangé`, `je suis parti`), and slide the helper verb back into `imparfait` (`j'AVAIS mangé`, `j'ÉTAIS parti`).",
                "Instantly expresses `'I HAD already eaten / left / forgotten'` before another past moment!",
            ],
            "contrasts": [
                {"left": "le train est parti", "right": "le train était déjà parti", "note": "left vs had already left before I got there", "audioText": "le train est parti. le train était déjà parti."},
                {"left": "j'ai oublié", "right": "j'avais oublié mes clés", "note": "forgot vs realized I had forgotten", "audioText": "j'avais oublié mes clés"},
            ],
        },
        "builds": [
            bld("tiles", "When I arrived, the train had already left.", "Quand je suis arrivé, le train était déjà parti", ["quand", "Je", "suis", "arrivé", "le", "train", "était", "déjà", "parti"], ["est", "avait"], ["Quand je suis arrivé le train était déjà parti", "Quand je suis arrivé, le train était déjà parti"], "était + déjà + parti", "Quand je suis arrivé, le train était déjà parti."),
            bld("tiles", "I had forgotten my keys at the hotel.", "J'avais oublié mes clés à l'hôtel", ["j'", "avais", "oublié", "mes", "clés", "à", "l'hôtel"], ["étais", "perdu"], ["J'avais oublié mes clés à l'hôtel"], "oublié uses avoir -> avais", "J'avais oublié mes clés à l'hôtel."),
            bld("tiles", "She had already finished the project.", "Elle avait déjà fini le projet", ["elle", "avait", "déjà", "fini", "le", "projet"], ["a", "était"], ["Elle avait déjà fini le projet"], "avait déjà fini", "Elle avait déjà fini le projet."),
            bld("text", "Type in French: 'I had lost my ticket'", "J'avais perdu mon billet", ["j'", "avais", "perdu", "mon", "billet"], [], ["J'avais perdu mon billet"], "avais + perdu", "J'avais perdu mon billet."),
            bld("text", "Type in French: 'We had already eaten yesterday'", "Nous avions déjà mangé hier", ["nous", "avions", "déjà", "mangé", "hier"], [], ["Nous avions déjà mangé hier"], "avions + déjà + mangé", "Nous avions déjà mangé hier."),
        ],
        "dialogue": {
            "title": "Locked Out",
            "plays": 2,
            "turns": [
                turn("Paul", "Pourquoi tu es arrivé tard ?", ["pourquoi", "tu", "es", "arrivé", "tard"], "Why did you arrive late?"),
                turn("Claire", "Parce que j'avais oublié mes clés et le train était déjà parti !", ["parce que", "j'", "avais", "oublié", "mes", "clés", "et", "le", "train", "était", "déjà", "parti"], "Because I had forgotten my keys and the train had already left!"),
            ],
            "questions": [
                qst("What had Claire forgotten?", ["Her bag", "Her keys (mes clés)", "Her book"], 1, "j'avais oublié mes clés."),
                qst("What happened to the train when she arrived?", ["It had already left (était déjà parti)", "It was late", "It had not arrived"], 0, "était déjà parti."),
            ],
        },
        "checkout": {
            "scenario": "Explain two setbacks that had already happened before you arrived.",
            "promptEn": "Say: 'When I arrived at the station, I realized (no, say: I had lost my ticket and the train had already left).'",
            "tokens": ["quand", "Je", "suis", "arrivé", "à", "la", "gare", "j'", "avais", "perdu", "mon", "billet", "et", "le", "train", "était", "déjà", "parti"],
            "distractors": ["fini", "oublié"],
            "accepted": ["Quand je suis arrivé à la gare j'avais perdu mon billet et le train était déjà parti", "Quand je suis arrivé à la gare, j'avais perdu mon billet et le train était déjà parti."],
            "sample": "Quand je suis arrivé à la gare, j'avais perdu mon billet et le train était déjà parti.",
            "hint": "j'avais perdu + le train était déjà parti",
        },
    },
    {
        "id": "fr-b1-5", "lang": "fr", "level": "B1", "ord": 27,
        "chapter": "DELF B1 · Opinions, Subjunctive & Nuance",
        "title": "Relative `dont` ('Whose / Of Which') & Reported Speech",
        "subtitle": "Connect complex clauses (`le livre dont j'ai parlé`) and report what others said.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("dont", "dohn", "of which / whose / about which", "replaces DE + noun: parler DE -> dont!", "dont", "grammar"),
            brk("besoin", "buh-zwan", "need (avoir besoin de)", "ce dont j'ai besoin", "besoin", "vocab"),
            brk("envie", "ahn-vee", "desire / feel like (avoir envie de)", "l'hôtel dont j'ai envie", "envie", "vocab"),
            brk("dit", "dee", "said / told (dire -> il a dit que...)", "il m'a dit que", "il a dit", "grammar", ["dit", "dis"]),
            brk("expliqué", "eks-plee-keh", "explained", "elle a expliqué que", "expliqué", "grammar"),
            brk("viendrait", "vyan-dreh", "would come (conditionnel backshift!)", "il a dit qu'il viendrait", "viendrait", "grammar", ["viendrait", "viendrais"]),
            brk("travail", "tra-vai", "work / job (le travail)", "mon travail", "le travail", "vocab"),
            brk("ville", "veel", "city (la ville)", "une ville dont...", "la ville", "vocab"),
        ],
        "blueprint": {
            "headline": "`dont` = Anytime the Missing Glue Was `DE` (`parler DE`, `avoir besoin DE`)",
            "bullets": [
                "You say `J'ai besoin DE ce livre` or `J'ai parlé DE ce projet`. Reverse it into one relative clause -> `de` pops into **`dont`**: `Le livre DONT j'ai besoin`, `Le projet DONT j'ai parlé`!",
                "Reported speech in the past slides future actions into `conditionnel` ('future-in-the-past'): `Il a dit : \"Je viendrai\"` -> `Il a dit qu'il VIENDRAIT` (he said he *would* come).",
            ],
            "contrasts": [
                {"left": "le livre QUE je lis", "right": "le livre DONT j'ai besoin", "note": "lire takes direct object (que) vs avoir besoin DE (dont)", "audioText": "le livre que je lis. le livre dont j'ai besoin."},
                {"left": "il viendra", "right": "il a dit qu'il viendrait", "note": "reporting past promise slides futur -> conditionnel", "audioText": "il a dit qu'il viendrait"},
            ],
        },
        "builds": [
            bld("tiles", "The book (that) I need is here.", "Le livre dont j'ai besoin est ici", ["le", "livre", "dont", "j'", "ai", "besoin", "est", "ici"], ["que", "qui"], ["Le livre dont j'ai besoin est ici"], "avoir besoin DE -> dont", "Le livre dont j'ai besoin est ici."),
            bld("tiles", "The city (that) I talked about is Paris.", "La ville dont j'ai parlé est Paris", ["la", "ville", "dont", "j'", "ai", "parlé", "est", "Paris"], ["que", "qui"], ["La ville dont j'ai parlé est Paris"], "parler DE -> dont", "La ville dont j'ai parlé est Paris."),
            bld("tiles", "He said that he would come tomorrow.", "Il a dit qu'il viendrait demain", ["il", "a", "dit", "qu'", "il", "viendrait", "demain"], ["venir", "vienne"], ["Il a dit qu'il viendrait demain"], "a dit + conditionnel viendrait", "Il a dit qu'il viendrait demain."),
            bld("text", "Type in French: 'She explained that she had a new job' (travail)", "Elle a expliqué qu'elle avait un travail", ["elle", "a", "expliqué", "qu'", "elle", "avait", "un", "travail"], [], ["Elle a expliqué qu'elle avait un travail"], "reported past state uses imparfait (avait)", "Elle a expliqué qu'elle avait un travail."),
            bld("text", "Type in French: 'The work (that) I feel like (doing)' (use le projet dont j'ai envie)", "Le projet dont j'ai envie", ["le", "projet", "dont", "j'", "ai", "envie"], [], ["Le projet dont j'ai envie"], "avoir envie DE -> dont", "Le projet dont j'ai envie."),
        ],
        "dialogue": {
            "title": "Catching Up About Paul",
            "plays": 2,
            "turns": [
                turn("Marc", "Tu as parlé du travail dont je t'ai expliqué hier ?", ["tu", "as", "parlé", "du", "travail", "dont", "j'", "ai", "expliqué", "hier"], "Did you talk about the job I explained yesterday?"),
                turn("Claire", "Oui ! Il a dit qu'il viendrait demain et qu'il avait besoin du projet.", ["Oui", "il", "a", "dit", "qu'", "il", "viendrait", "demain", "et", "qu'", "il", "avait", "besoin", "du", "projet"], "Yes! He said he'd come tomorrow and needed the project."),
            ],
            "questions": [
                qst("Why does Claire use 'viendrait' after 'a dit que'?", ["Future-in-the-past after past reporting verb", "Subjunctive", "Imperative"], 0, "a dit qu'il viendrait = said he would come."),
                qst("What did he need?", ["A train ticket", "The project (du projet)", "More coffee"], 1, "il avait besoin du projet."),
            ],
        },
        "checkout": {
            "scenario": "Report what a colleague said and connect with `dont`.",
            "promptEn": "Say: 'She explained that the project that we need is ready and she would come tomorrow.'",
            "tokens": ["elle", "a", "expliqué", "que", "le", "projet", "dont", "nous", "avons", "besoin", "est", "prêt", "et", "qu'", "elle", "viendrait", "demain"],
            "distractors": ["qui", "serait"],
            "accepted": ["Elle a expliqué que le projet dont nous avons besoin est prêt et qu'elle viendrait demain"],
            "sample": "Elle a expliqué que le projet dont nous avons besoin est prêt et qu'elle viendrait demain.",
            "hint": "le projet dont nous avons besoin + qu'elle viendrait",
        },
    },
    {
        "id": "fr-b1-6", "lang": "fr", "level": "B1", "ord": 28,
        "chapter": "DELF B1 · Opinions, Subjunctive & Nuance",
        "title": "Essay Connectors & `Gérondif` (`en travaillant`, DELF B1 Capstone)",
        "subtitle": "Structure a coherent B1 argument with cause, contrast, and simultaneous action.",
        "estMin": 9, "ltTracks": [],
        "bricks": [
            brk("cependant", "suh-pahn-dahn", "however", "formal/essay contrast", "cependant", "vocab"),
            brk("pourtant", "poor-tahn", "yet / even so", "strong surprise contrast", "pourtant", "vocab"),
            brk("donc", "dohnk", "therefore / so", "logical conclusion", "donc", "vocab"),
            brk("grâce à", "grahs ah", "thanks to (+ positive cause)", "grâce à mon ami", "grâce à", "grammar", ["grâce à", "grâce"]),
            brk("à cause de", "ah kohz duh", "because of (+ neutral/neg. cause)", "à cause de la pluie", "à cause de", "grammar"),
            brk("en travaillant", "ahn tra-vai-yahn", "while working / by working (gérondif)", "en + -ant!", "en travaillant", "grammar"),
            brk("en parlant", "ahn par-lahn", "by speaking / while speaking", "en + -ant", "en parlant", "grammar"),
            brk("progrès", "pro-greh", "progress (masc.)", "faire des progrès", "progrès", "vocab"),
            brk("solution", "so-lew-syon", "solution (fem.)", "une solution", "la solution", "vocab"),
            brk("trouvé", "troo-veh", "found (past participle)", "j'ai trouvé une solution", "trouvé", "grammar"),
        ],
        "blueprint": {
            "headline": "DELF B1 Writing Power Tools: `Grâce à` vs `À cause de` + `Gérondif`",
            "bullets": [
                "Never mix up your causes: **`grâce à`** (`thanks to`) is ONLY for good outcomes (`grâce à mon travail, j'ai fait des progrès`). **`à cause de`** (`because of`) is for problems (`à cause de la pluie`).",
                "**`en + [nous-stem + -ant]`** creates the *gérondif*: `'by / while doing X'` (`On apprend en parlant` / `J'ai fait des progrès en travaillant`).",
                "Anchor essays cleanly: `Cependant` (however), `Donc` (therefore).",
            ],
            "contrasts": [
                {"left": "grâce à mon ami", "right": "à cause de la pluie", "note": "Positive outcome vs negative obstacle", "audioText": "grâce à mon ami. à cause de la pluie."},
                {"left": "en parlant", "right": "en travaillant", "note": "by/while speaking · by/while working", "audioText": "en parlant français, je fais des progrès."},
            ],
        },
        "builds": [
            bld("tiles", "Thanks to my friend, I made progress!", "Grâce à mon ami, j'ai fait des progrès", ["grâce à", "mon", "ami", "j'ai", "fait", "des", "progrès"], ["à cause de", "cependant"], ["Grâce à mon ami j'ai fait des progrès", "Grâce à mon ami, j'ai fait des progrès"], "positive result -> grâce à", "Grâce à mon ami, j'ai fait des progrès."),
            bld("tiles", "Because of the rain, we took the train.", "À cause de la pluie, nous avons pris le train", ["à cause de", "la", "pluie", "nous", "avons", "pris", "le", "train"], ["grâce à", "donc"], ["À cause de la pluie nous avons pris le train", "À cause de la pluie, nous avons pris le train"], "obstacle -> à cause de", "À cause de la pluie, nous avons pris le train."),
            bld("tiles", "I make progress by speaking every day.", "Je fais des progrès en parlant tous les jours", ["Je", "fais", "des", "progrès", "en parlant", "tous les jours"], ["en travaillant", "donc"], ["Je fais des progrès en parlant tous les jours"], "en + -ant = by doing", "Je fais des progrès en parlant tous les jours."),
            bld("text", "Type in French: 'The problem is big; however, there is a solution'", "Le problème est grand, cependant il y a une solution", ["le", "problème", "est", "grand", "cependant", "il y a", "une", "solution"], [], ["Le problème est grand cependant il y a une solution", "Le problème est grand, cependant il y a une solution"], "cependant = however", "Le problème est grand, cependant il y a une solution."),
            bld("text", "Type in French: 'I worked, therefore I am ready'", "J'ai travaillé, donc je suis prêt", ["j'ai", "travaillé", "donc", "Je", "suis", "prêt"], [], ["J'ai travaillé donc je suis prêt", "J'ai travaillé, donc je suis prêt"], "donc = therefore", "J'ai travaillé, donc je suis prêt."),
        ],
        "dialogue": {
            "title": "B1 Study Reflection",
            "plays": 2,
            "turns": [
                turn("Sophie", "À cause du travail, je n'avais pas le temps. Cependant, en parlant tous les jours, j'ai fait des progrès !", ["à cause de", "travail", "Je", "n'", "avais", "pas", "le", "temps", "cependant", "en parlant", "tous les jours", "j'ai", "fait", "des", "progrès"], "Because of work I had no time. However, by speaking every day I made progress!"),
                turn("Marc", "C'est grâce à ta solution, donc c'est super !", ["c'est", "grâce à", "ta", "solution", "donc", "c'est", "super"], "It's thanks to your solution, so it's awesome!"),
            ],
            "questions": [
                qst("How did Sophie improve despite busy work?", ["By studying alone", "By speaking every day (en parlant)", "Only reading"], 1, "en parlant tous les jours."),
                qst("Why did Sophie use 'à cause de' for work?", ["Work was a negative obstacle to her free time", "Work helped her", "Grammar rule for plurals"], 0, "à cause de marks an obstacle/negative factor."),
            ],
        },
        "checkout": {
            "scenario": "DELF B1 Capstone: weigh a challenge and explain how you solved it.",
            "promptEn": "Say: 'Because of the work, I was tired; however, by working every day, I found a solution.'",
            "tokens": ["à cause de", "le", "travail", "j'", "étais", "fatigué", "cependant", "en travaillant", "tous les jours", "j'ai", "trouvé", "une", "solution"],
            "distractors": ["grâce à", "pourtant"],
            "accepted": ["À cause de le travail j'étais fatigué cependant en travaillant tous les jours j'ai trouvé une solution", "À cause du travail j'étais fatigué cependant en travaillant tous les jours j'ai trouvé une solution"],
            "sample": "À cause du travail, j'étais fatigué, cependant en travaillant tous les jours j'ai trouvé une solution.",
            "hint": "Note: in French à cause de + le contracts to à cause du — check tokens!",
        },
    },

    # --- DELF B2 ---
    {
        "id": "fr-b2-1", "lang": "fr", "level": "B2", "ord": 29,
        "chapter": "DELF B2 · Debate, Synthesis & Formal Register",
        "title": "Concession With Subjunctive (`bien que, quoique, à moins que`)",
        "subtitle": "Concede counter-arguments effortlessly at C1/B2 essay and debate level.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("bien que", "byan kuh", "although (+ subjunctive!)", "most tested B2 connector", "bien que", "grammar", ["bien que", "bien qu'"]),
            brk("quoique", "kwa kuh", "although / even though (+ subjunctive)", "synonym of bien que", "quoique", "grammar"),
            brk("à moins que", "ah mwan kuh", "unless (+ subjunctive)", "à moins qu'il ne pleuve", "à moins que", "grammar", ["à moins que", "à moins qu'"]),
            brk("pourvu que", "poor-vew kuh", "provided that (+ subjunctive)", "condition/hope", "pourvu que", "grammar"),
            brk("malgré", "mal-greh", "despite (+ NOUN, never a verb!)", "malgré la pluie", "malgré", "grammar"),
            brk("difficile", "dee-fee-seel", "difficult", "bien que ce soit difficile", "difficile", "vocab"),
            brk("effort", "eh-for", "effort (masc.)", "malgré les efforts", "l'effort", "vocab", ["effort", "efforts"]),
            brk("réussir", "reh-ew-seer", "to succeed", "réussir à", "réussir", "vocab"),
        ],
        "blueprint": {
            "headline": "`Bien que + Verb (Subjunctive)` vs `Malgré + Noun`",
            "bullets": [
                "Huge DELF B2 exam rule: **`malgré`** ONLY accepts a NOUN (`malgré le problème` — NEVER say `malgré que`!).",
                "To attach a whole clause (`although it IS difficult`), switch to **`bien que`** or **`quoique`** + **Subjunctive** (`bien que ce SOIT difficile`).",
                "`à moins que` ('unless') and `pourvu que` ('provided that') also demand Subjunctive.",
            ],
            "contrasts": [
                {"left": "malgré la pluie", "right": "bien qu'il fasse froid", "note": "Noun phrase (malgré) vs full clause in Subjunctive (bien que)", "audioText": "malgré la pluie. bien qu'il fasse froid."},
                {"left": "quoique ce soit difficile", "right": "pourvu qu'on réussisse", "note": "Both conjunctions lock in the subjunctive mood", "audioText": "quoique ce soit difficile"},
            ],
        },
        "builds": [
            bld("tiles", "Although it is difficult, we are going to succeed.", "Bien que ce soit difficile, nous allons réussir", ["bien que", "ce", "soit", "difficile", "nous", "allons", "réussir"], ["malgré", "est"], ["Bien que ce soit difficile nous allons réussir", "Bien que ce soit difficile, nous allons réussir"], "bien que + soit (subjunctive)", "Bien que ce soit difficile, nous allons réussir."),
            bld("tiles", "Despite the rain, I went to Paris.", "Malgré la pluie, je suis allé à Paris", ["malgré", "la", "pluie", "Je", "suis", "allé", "à", "Paris"], ["bien que", "quoique"], ["Malgré la pluie je suis allé à Paris", "Malgré la pluie, je suis allé à Paris"], "noun la pluie -> malgré", "Malgré la pluie, je suis allé à Paris."),
            bld("tiles", "Provided that he has the time.", "Pourvu qu'il ait le temps", ["pourvu que", "il", "ait", "le", "temps"], ["malgré", "a"], ["Pourvu qu'il ait le temps"], "pourvu que + ait", "Pourvu qu'il ait le temps."),
            bld("text", "Type in French: 'Even though he is tired, he works' (bien qu'il soit...)", "Bien qu'il soit fatigué, il travaille", ["bien qu'", "il", "soit", "fatigué", "il", "travaille"], [], ["Bien qu'il soit fatigué il travaille", "Bien qu'il soit fatigué, il travaille"], "bien qu' + soit", "Bien qu'il soit fatigué, il travaille."),
            bld("text", "Type in French: 'Unless she comes tomorrow' (à moins qu'elle ne vienne... / vienne)", "À moins qu'elle vienne demain", ["à moins qu'", "elle", "vienne", "demain"], [], ["À moins qu'elle vienne demain", "À moins qu'elle ne vienne demain"], "à moins qu' + vienne", "À moins qu'elle vienne demain."),
        ],
        "dialogue": {
            "title": "B2 Project Assessment",
            "plays": 2,
            "turns": [
                turn("Directrice", "Bien que le projet soit difficile, vous allez réussir grâce à l'effort.", ["bien que", "le", "projet", "soit", "difficile", "vous", "allez", "réussir", "grâce à", "l'", "effort"], "Although the project is difficult, you will succeed thanks to the effort."),
                turn("Marc", "Malgré le problème, nous allons réussir pourvu que nous ayons du temps.", ["malgré", "le", "problème", "nous", "allons", "réussir", "pourvu que", "nous", "ayons", "du", "temps"], "Despite the problem, we'll succeed provided we have time."),
            ],
            "questions": [
                qst("Why did the director say 'Bien que le projet SOIT difficile'?", ["bien que + verb demands Subjunctive", "malgré requires a verb", "Conditional"], 0, "bien que requires subjunctive soit."),
                qst("Why did Marc use 'Malgré' before 'les problèmes'?", ["It's a noun phrase (no verb)", "It's a question", "Past tense"], 0, "malgré takes nouns directly."),
            ],
        },
        "checkout": {
            "scenario": "Write a B2 concession statement weighing obstacles against determination.",
            "promptEn": "Say: 'Although it is difficult, despite the problem, I am going to succeed.'",
            "tokens": ["bien que", "ce", "soit", "difficile", "malgré", "le", "problème", "Je", "vais", "réussir"],
            "distractors": ["à moins que", "est"],
            "accepted": ["Bien que ce soit difficile malgré le problème je vais réussir", "Bien que ce soit difficile, malgré le problème, je vais réussir."],
            "sample": "Bien que ce soit difficile, malgré le problème, je vais réussir.",
            "hint": "bien que ce soit + malgré le problème + je vais réussir",
        },
    },
    {
        "id": "fr-b2-2", "lang": "fr", "level": "B2", "ord": 30,
        "chapter": "DELF B2 · Debate, Synthesis & Formal Register",
        "title": "Regrets & Past Hypotheticals (`Si + Plus-que-parfait -> Conditionnel Passé`)",
        "subtitle": "Express what WOULD have happened differently (`j'aurais su, je serais venu`).",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("arrivé (p.p.)", "ah-ree-veh", "arrived", "arrivée fem.", "arrivé", "grammar", ["arrivé", "arrivée"]),
            brk("su", "sew", "known (savoir -> j'aurais su)", "si j'avais su = if I had known", "su", "grammar"),
            brk("pu", "pew", "been able (pouvoir)", "j'aurais pu / nous aurions pu", "pu", "grammar", ["pu", "aurions", "serions"]),
            brk("dû", "dew", "had to / should have (devoir)", "j'aurais dû = I should have!", "j'aurais dû", "grammar"),
            brk("venu", "vuh-new", "come (venir -> je serais venu)", "être!", "venu", "grammar", ["venu", "venue"]),
            brk("dommage", "do-mahzh", "a pity / shame", "c'est dommage", "dommage", "vocab"),
            brk("plus tôt", "plew toh", "earlier / sooner", "venu plus tôt", "plus tôt", "vocab"),
        ],
        "blueprint": {
            "headline": "Turning `Imparfait -> Conditionnel` One Step Deeper Into the Past",
            "bullets": [
                "Need to express `'If I HAD known, I WOULD HAVE done it'`? Simply step BOTH halves back by replacing each simple verb with `[helper + participle]`:",
                "**`Si + [avais/étais + participle]`** -> **`[aurais/serais + participle]`**.",
                "`J'aurais DÛ` + infinitive (`I SHOULD HAVE...`) and `J'aurais PU` (`I COULD HAVE...`) are among the most natural B2 phrases in French.",
            ],
            "contrasts": [
                {"left": "Si j'ai le temps", "right": "Si j'avais su", "note": "Real present vs unreal past counterfactual", "audioText": "Si j'avais su, je serais venu plus tôt."},
                {"left": "tu devrais venir", "right": "tu aurais dû venir", "note": "you should come vs you should have come (regret)", "audioText": "tu devrais venir. tu aurais dû venir."},
            ],
        },
        "builds": [
            bld("tiles", "If I had known, I would have come earlier!", "Si j'avais su, je serais venu plus tôt", ["si", "j'", "avais", "su", "Je", "serais", "venu", "plus tôt"], ["aurais", "était"], ["Si j'avais su je serais venu plus tôt", "Si j'avais su, je serais venu plus tôt"], "su takes avoir; venu takes être!", "Si j'avais su, je serais venu plus tôt."),
            bld("tiles", "I should have paid by card.", "J'aurais dû payer par carte", ["j'", "aurais", "dû", "payer", "par carte"], ["devrais", "serais"], ["J'aurais dû payer par carte"], "aurais dû + infinitive = should have", "J'aurais dû payer par carte."),
            bld("tiles", "We could have visited Paris yesterday.", "Nous aurions pu visiter Paris hier", ["nous", "aurions", "pu", "visiter", "Paris", "hier"], ["serions", "su"], ["Nous aurions pu visiter Paris hier"], "aurions + pu + visiter", "Nous aurions pu visiter Paris hier."),
            bld("text", "Type in French: 'It is a pity, he could have succeeded'", "C'est dommage, il aurait pu réussir", ["c'est", "dommage", "il", "aurait", "pu", "réussir"], [], ["C'est dommage il aurait pu réussir", "C'est dommage, il aurait pu réussir"], "aurait + pu + réussir", "C'est dommage, il aurait pu réussir."),
            bld("text", "Type in French: 'If she had taken the train, she would have arrived early'", "Si elle avait pris le train, elle serait arrivée tôt", ["si", "elle", "avait", "pris", "le", "train", "elle", "serait", "arrivée", "tôt"], [], ["Si elle avait pris le train elle serait arrivée tôt", "Si elle avait pris le train, elle serait arrivée tôt"], "arriver takes être -> serait arrivée", "Si elle avait pris le train, elle serait arrivée tôt."),
        ],
        "dialogue": {
            "title": "After the Event",
            "plays": 2,
            "turns": [
                turn("Claire", "C'est dommage ! Tu aurais dû prendre le train plus tôt.", ["c'est", "dommage", "tu", "aurais", "dû", "prendre", "le", "train", "plus tôt"], "What a shame! You should have taken the train earlier."),
                turn("Paul", "Si j'avais su, je serais venu plus tôt !", ["si", "j'", "avais", "su", "Je", "serais", "venu", "plus tôt"], "If I had known, I would have come earlier!"),
            ],
            "questions": [
                qst("What regret does Claire point out?", ["Paul didn't buy coffee", "Paul should have taken the train earlier", "Paul forgot his gift"], 1, "tu aurais dû prendre le train plus tôt."),
                qst("What would Paul have done if he had known?", ["Come earlier (serais venu plus tôt)", "Stayed at work", "Taken a taxi"], 0, "Si j'avais su, je serais venu plus tôt."),
            ],
        },
        "checkout": {
            "scenario": "Express a missed opportunity cleanly.",
            "promptEn": "Say: 'It's a pity! If I had known, I should have come earlier.'",
            "tokens": ["c'est", "dommage", "si", "j'", "avais", "su", "j'", "aurais", "dû", "venir", "plus tôt"],
            "distractors": ["pu", "serais"],
            "accepted": ["C'est dommage si j'avais su j'aurais dû venir plus tôt", "C'est dommage ! Si j'avais su, j'aurais dû venir plus tôt."],
            "sample": "C'est dommage ! Si j'avais su, j'aurais dû venir plus tôt.",
            "hint": "si j'avais su + j'aurais dû venir",
        },
    },
    {
        "id": "fr-b2-3", "lang": "fr", "level": "B2", "ord": 31,
        "chapter": "DELF B2 · Debate, Synthesis & Formal Register",
        "title": "Double Pronouns (`Il me l'a dit`, `Lui en`)",
        "subtitle": "Stack two pronouns before a verb in exact native order without hesitating.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("me le / me la", "muh luh", "it to me", "me BEFORE le/la: Il me l'a dit!", "il me le dit", "grammar", ["me l'", "me le", "me la"]),
            brk("te le", "tuh luh", "it to you", "je te le donne", "je te le donne", "grammar", ["te l'", "te le"]),
            brk("lui en", "lwee ahn", "some to him/her", "lui BEFORE en!", "je lui en donne", "grammar"),
            brk("envoyé", "ahn-vwa-yeh", "sent (envoyer -> envoyé)", "il me l'a envoyé", "envoyé", "grammar"),
            brk("promis", "pro-mee", "promised (promettre -> promis)", "elle me l'a promis", "promis", "grammar"),
            brk("rapport", "ra-por", "report (le rapport)", "un rapport", "le rapport", "vocab"),
            brk("conseil", "kohn-say", "advice (un conseil)", "donner des conseils", "un conseil", "vocab", ["conseil", "conseils"]),
        ],
        "blueprint": {
            "headline": "The Pronoun Lockbox Order Before Any Verb",
            "bullets": [
                "When TWO pronouns stack before a verb (`It to me`, `Some to him`):",
                "1. **`me / te / nous / vous`** ALWAYS comes FIRST (`Je TE le donne`, `Il ME l'a dit`).",
                "2. **`lui / leur`** comes BEFORE `y / en` (`Je LUI EN ai donné` — never `en lui`). `y` & `en` ALWAYS sit last!",
            ],
            "contrasts": [
                {"left": "Il me l'a dit", "right": "Je te le donne", "note": "me/te sits in slot 1 before le/la/les", "audioText": "Il me l'a dit. Je te le donne."},
                {"left": "Je lui en ai parlé", "right": "Je lui en donne", "note": "lui sits before en (last slot!)", "audioText": "Je lui en ai parlé."},
            ],
        },
        "builds": [
            bld("tiles", "He told it to me yesterday!", "Il me l'a dit hier", ["il", "me l'", "a", "dit", "hier"], ["lui", "en"], ["Il me l'a dit hier"], "me BEFORE l'", "Il me l'a dit hier."),
            bld("tiles", "The report? I'm giving it to you tomorrow.", "Le rapport ? Je te le donne demain", ["le", "rapport", "Je", "te le", "donne", "demain"], ["me l'", "lui"], ["Le rapport Je te le donne demain", "Le rapport ? Je te le donne demain"], "te before le", "Le rapport ? Je te le donne demain."),
            bld("tiles", "Advice? I gave some to him.", "Des conseils ? Je lui en ai donné", ["des", "conseils", "Je", "lui", "en", "ai", "donné"], ["me l'", "leur"], ["Des conseils Je lui en ai donné", "Des conseils ? Je lui en ai donné"], "lui BEFORE en!", "Des conseils ? Je lui en ai donné."),
            bld("text", "Type in French: 'She sent it to me yesterday'", "Elle me l'a envoyé hier", ["elle", "me l'", "a", "envoyé", "hier"], [], ["Elle me l'a envoyé hier"], "me + l' + a envoyé", "Elle me l'a envoyé hier."),
            bld("text", "Type in French: 'He promised it to me!'", "Il me l'a promis", ["il", "me l'", "a", "promis"], [], ["Il me l'a promis"], "me l'a promis", "Il me l'a promis !"),
        ],
        "dialogue": {
            "title": "Waiting on the Report",
            "plays": 2,
            "turns": [
                turn("Directrice", "Vous avez le rapport ?", ["vous", "avez", "le", "rapport"], "Do you have the report?"),
                turn("Claire", "Oui ! Il me l'a envoyé hier et il m'a promis des conseils. Je lui en ai parlé ce matin.", ["Oui", "il", "me l'", "a", "envoyé", "hier", "et", "il", "m'", "a", "promis", "des", "conseils", "Je", "lui", "en", "ai", "parlé"], "Yes! He sent it to me yesterday and promised me advice. I spoke to him about it."),
            ],
            "questions": [
                qst("What does 'me l'a envoyé' mean?", ["Sent it to me", "Gave it to them", "Asked me for it"], 0, "me (to me) + l' (it) + a envoyé."),
                qst("Why does 'lui en' come in that order?", ["lui/leur always precedes y/en", "Random order", "Subjunctive"], 0, "lui always precedes en."),
            ],
        },
        "checkout": {
            "scenario": "Reply concisely using stacked pronouns.",
            "promptEn": "Say: 'The report? She sent it to me yesterday and she promised it to me!'",
            "tokens": ["le", "rapport", "elle", "me l'", "a", "envoyé", "hier", "et", "elle", "me l'", "a", "promis"],
            "distractors": ["te le", "lui en"],
            "accepted": ["Le rapport elle me l'a envoyé hier et elle me l'a promis", "Le rapport ? Elle me l'a envoyé hier et elle me l'a promis !"],
            "sample": "Le rapport ? Elle me l'a envoyé hier et elle me l'a promis !",
            "hint": "me l'a envoyé + me l'a promis",
        },
    },
    {
        "id": "fr-b2-4", "lang": "fr", "level": "B2", "ord": 32,
        "chapter": "DELF B2 · Debate, Synthesis & Formal Register",
        "title": "Nominalization & Passive Register (`La réduction`, `est réduit par`)",
        "subtitle": "Sound executive and journalistic like Le Monde or RFI headlines.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("augmentation", "ohg-mahn-ta-syon", "increase (nom. of augmenter)", "l'augmentation des prix", "augmentation", "vocab", ["l'augmentation", "augmentation"]),
            brk("réduction", "reh-dewk-syon", "reduction (nom. of réduire)", "la réduction des coûts", "réduction", "vocab"),
            brk("décision", "deh-see-zyon", "decision (décider -> décision)", "une décision importante", "décision", "vocab"),
            brk("prise", "preez", "taken (fem. passive of pris!)", "la décision a été prise", "prise", "grammar"),
            brk("été", "eh-teh", "been (a été pris / prise)", "passive past helper", "été", "grammar"),
            brk("par", "par", "by (passive agent)", "fait par l'équipe", "par", "grammar"),
            brk("coûts", "koo", "costs (les coûts)", "silent -ts", "les coûts", "vocab", ["coût", "coûts"]),
            brk("mesure", "muh-zewr", "measure / step (fem.)", "une mesure", "mesure", "vocab"),
            brk("réussi", "reh-ew-see", "succeeded (past participle)", "nous avons réussi", "réussi", "grammar"),
            brk("importante", "an-por-tahnt", "important (fem.)", "mesure importante", "importante", "vocab", ["importante", "importants"]),
            brk("équipe", "eh-keep", "team (l'équipe)", "l'équipe", "l'équipe", "vocab", ["équipe", "l'équipe"]),
        ],
        "blueprint": {
            "headline": "Turning Verb Sentences Into Dense Formal B2 Nouns (Nominalization)",
            "bullets": [
                "DELF B2 essays & news upgrade casual verbs into compact noun phrases: `'On a réduit les coûts'` -> **`La réduction des coûts`** (`-tion` cognates again!).",
                "To keep focus on the **result** rather than who did it, use the **Passive Voice**: `[être] + agreed participle (+ par agent)`: `La décision a été prise par l'équipe` (notice `prise` agrees feminine with `la décision`!).",
            ],
            "contrasts": [
                {"left": "Nous avons pris une décision", "right": "La décision a été prise", "note": "Active vs formal Passive (fem. agreement on prise!)", "audioText": "La décision a été prise par l'équipe."},
                {"left": "augmenter -> l'augmentation", "right": "réduire -> la réduction", "note": "Newspaper headline nominalization", "audioText": "l'augmentation, la réduction des coûts"},
            ],
        },
        "builds": [
            bld("tiles", "The decision was taken by the team.", "La décision a été prise par l'équipe", ["la", "décision", "a", "été", "prise", "par", "l'équipe"], ["pris", "réduction"], ["La décision a été prise par l'équipe"], "fem. décision -> prise", "La décision a été prise par l'équipe."),
            bld("tiles", "The reduction of costs is important.", "La réduction des coûts est importante", ["la", "réduction", "des", "coûts", "est", "important"], ["l'augmentation", "prise"], ["La réduction des coûts est important", "La réduction des coûts est importante"], "replaces 'il faut réduire les coûts'", "La réduction des coûts est importante."),
            bld("tiles", "Thanks to the increase of efforts, we succeeded.", "Grâce à l'augmentation des efforts, nous avons réussi", ["grâce à", "l'augmentation", "des", "efforts", "nous", "avons", "réussi"], ["réduction", "par"], ["Grâce à l'augmentation des efforts nous avons réussi", "Grâce à l'augmentation des efforts, nous avons réussi"], "grâce à + positive outcome", "Grâce à l'augmentation des efforts, nous avons réussi."),
            bld("text", "Type in French: 'The measure was taken yesterday'", "La mesure a été prise hier", ["la", "mesure", "a", "été", "prise", "hier"], [], ["La mesure a été prise hier"], "fem. la mesure -> prise", "La mesure a été prise hier."),
            bld("text", "Type in French: 'The project was finished by the team'", "Le projet a été fini par l'équipe", ["le", "projet", "a", "été", "fini", "par", "l'équipe"], [], ["Le projet a été fini par l'équipe"], "a été + fini + par", "Le projet a été fini par l'équipe."),
        ],
        "dialogue": {
            "title": "Board Briefing",
            "plays": 2,
            "turns": [
                turn("Directrice", "La décision de réduction des coûts a été prise par l'équipe hier.", ["la", "décision", "de", "réduction", "des", "coûts", "a", "été", "prise", "par", "l'équipe", "hier"], "The cost-reduction decision was taken by the team yesterday."),
                turn("Paul", "C'est une mesure importante malgré l'augmentation des coûts.", ["c'est", "une", "mesure", "importante", "malgré", "l'augmentation", "des", "coûts"], "It's an important measure despite cost increases."),
            ],
            "questions": [
                qst("Who made the decision?", ["The board director alone", "The team (par l'équipe)", "The government"], 1, "a été prise par l'équipe."),
                qst("Why does 'prise' end in '-e' here?", ["Agreement with feminine subject 'la décision'", "Subjunctive", "Pronoun"], 0, "Passive participles agree with the subject gender."),
            ],
        },
        "checkout": {
            "scenario": "Summarize a formal policy announcement cleanly.",
            "promptEn": "Say: 'Due to (because of) the increase of costs, the decision of reduction was taken by the team.'",
            "tokens": ["à cause de", "l'augmentation", "des", "coûts", "la", "décision", "de", "réduction", "a", "été", "prise", "par", "l'équipe"],
            "distractors": ["grâce à", "mesure"],
            "accepted": ["À cause de l'augmentation des coûts la décision de réduction a été prise par l'équipe", "À cause de l'augmentation des coûts, la décision de réduction a été prise par l'équipe."],
            "sample": "À cause de l'augmentation des coûts, la décision de réduction a été prise par l'équipe.",
            "hint": "à cause de l'augmentation des coûts + a été prise par l'équipe",
        },
    },
    {
        "id": "fr-b2-5", "lang": "fr", "level": "B2", "ord": 33,
        "chapter": "DELF B2 · Debate, Synthesis & Formal Register",
        "title": "Cleft Emphasis (`Ce qui compte, c'est...`) & `Avoir beau`",
        "subtitle": "Spotlight key ideas in spoken debate and express `'no matter how hard you try'`.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("ce qui", "suh kee", "what / that which (subject)", "Ce qui compte, c'est...", "ce qui", "grammar"),
            brk("ce que", "suh kuh", "what / that which (object)", "Ce que je pense, c'est...", "ce que", "grammar"),
            brk("ce dont", "suh dohn", "what (with DE verb!)", "Ce dont j'ai besoin, c'est...", "ce dont", "grammar"),
            brk("compte", "kohnt", "counts / matters", "ce qui compte", "compte", "vocab"),
            brk("j'ai beau", "zheh boh", "no matter how hard I... / even though", "J'ai beau essayer = try as I might", "j'ai beau", "grammar", ["j'ai beau", "beau"]),
            brk("essayer", "eh-seh-yeh", "to try", "j'ai beau essayer", "essayer", "vocab"),
            brk("qualité", "ka-lee-teh", "quality (fem.)", "la qualité", "la qualité", "vocab"),
            brk("résultat", "reh-zewl-tah", "result (masc.)", "le résultat", "le résultat", "vocab"),
        ],
        "blueprint": {
            "headline": "Putting the Spotlight Where You Want It (`Ce qui / Ce que / Ce dont..., c'est`)",
            "bullets": [
                "To sound genuinely persuasive in DELF B2 debates, frame your main point cleanly: **`Ce qui compte, c'est la qualité`** ('What matters is quality'), **`Ce dont j'ai besoin, c'est de temps`**.",
                "**`Avoir beau + infinitive`** = `'no matter how much X, it doesn't work'`: `J'ai beau travailler, c'est difficile` ('Try as I might to work, it's hard').",
            ],
            "contrasts": [
                {"left": "Ce qui compte", "right": "Ce dont j'ai besoin", "note": "Followed by verb (ce qui) vs DE-phrase (ce dont)", "audioText": "Ce qui compte, c'est la qualité."},
                {"left": "Bien qu'il essaie", "right": "Il a beau essayer", "note": "Two stylish B2 ways to concede effort without result", "audioText": "J'ai beau essayer."},
            ],
        },
        "builds": [
            bld("tiles", "What matters is quality!", "Ce qui compte, c'est la qualité", ["ce qui", "compte", "c'est", "la", "qualité"], ["ce que", "ce dont"], ["Ce qui compte c'est la qualité", "Ce qui compte, c'est la qualité"], "ce qui + verb", "Ce qui compte, c'est la qualité."),
            bld("tiles", "What I need is time.", "Ce dont j'ai besoin, c'est le temps", ["ce dont", "j'", "ai", "besoin", "c'est", "le", "temps"], ["ce qui", "ce que"], ["Ce dont j'ai besoin c'est le temps", "Ce dont j'ai besoin, c'est le temps"], "avoir besoin DE -> ce dont", "Ce dont j'ai besoin, c'est le temps."),
            bld("tiles", "Try as I might to try, I don't understand.", "J'ai beau essayer, je ne comprends pas", ["j'ai beau", "essayer", "Je", "ne", "comprends", "pas"], ["bien que", "malgré"], ["J'ai beau essayer je ne comprends pas", "J'ai beau essayer, je ne comprends pas"], "avoir beau + infinitive", "J'ai beau essayer, je ne comprends pas."),
            bld("text", "Type in French: 'What I think is that it's true'", "Ce que je pense, c'est vrai", ["ce que", "Je", "pense", "c'est", "vrai"], [], ["Ce que je pense c'est vrai", "Ce que je pense, c'est vrai"], "subject je follows -> ce que", "Ce que je pense, c'est vrai."),
            bld("text", "Type in French: 'What is important is the result'", "Ce qui est important, c'est le résultat", ["ce qui", "est", "important", "c'est", "le", "résultat"], [], ["Ce qui est important c'est le résultat", "Ce qui est important, c'est le résultat"], "ce qui est important, c'est...", "Ce qui est important, c'est le résultat."),
        ],
        "dialogue": {
            "title": "Focusing on Outcomes",
            "plays": 2,
            "turns": [
                turn("Ananya", "J'ai beau travailler plus, le résultat est petit.", ["j'ai beau", "travailler", "plus", "le", "résultat", "est", "petit"], "No matter how much more I work, the result is small."),
                turn("Sophie", "Ce qui compte, c'est la qualité, pas le temps ! Ce dont nous avons besoin, c'est une solution.", ["ce qui", "compte", "c'est", "la", "qualité", "pas", "le", "temps", "ce dont", "nous", "avons", "besoin", "c'est", "une", "solution"], "What matters is quality, not time! What we need is a solution."),
            ],
            "questions": [
                qst("What does 'J'ai beau travailler plus' express?", ["Working harder isn't yielding a big result", "She refuses to work", "She loves overtime"], 0, "avoir beau = despite trying hard."),
                qst("What does Sophie highlight with 'Ce qui compte'?", ["Quality matters more than time", "Only speed matters", "Costs"], 0, "Ce qui compte, c'est la qualité, pas le temps."),
            ],
        },
        "checkout": {
            "scenario": "Deliver a persuasive point during a DELF B2 debate.",
            "promptEn": "Say: 'What I think is that what matters is quality, and what we need is a solution.'",
            "tokens": ["ce que", "Je", "pense", "c'est", "que", "ce qui", "compte", "c'est", "la", "qualité", "et", "ce dont", "nous", "avons", "besoin", "c'est", "une", "solution"],
            "distractors": ["j'ai beau", "résultat"],
            "accepted": ["Ce que je pense c'est que ce qui compte c'est la qualité et ce dont nous avons besoin c'est une solution", "Ce que je pense, c'est que ce qui compte, c'est la qualité et ce dont nous avons besoin, c'est une solution."],
            "sample": "Ce que je pense, c'est que ce qui compte, c'est la qualité et ce dont nous avons besoin, c'est une solution.",
            "hint": "ce que je pense + ce qui compte + ce dont nous avons besoin",
        },
    },
    {
        "id": "fr-b2-6", "lang": "fr", "level": "B2", "ord": 34,
        "chapter": "DELF B2 · Debate, Synthesis & Formal Register",
        "title": "Formal Argumentation: `Certes... Néanmoins... En revanche` (DELF B2 Capstone)",
        "subtitle": "Balance thesis, concession, and synthesis in polished B2 debate and essays.",
        "estMin": 9, "ltTracks": [],
        "bricks": [
            brk("certes", "sehrt", "admittedly / certainly (concession opener)", "pairs with néanmoins / mais!", "certes", "vocab"),
            brk("néanmoins", "neh-ahn-mwan", "nevertheless", "formal counter-turn", "néanmoins", "vocab"),
            brk("en revanche", "ahn ruh-vahnsh", "on the other hand (neutral/positive)", "never use 'au contraire' loosely when en revanche fits!", "en revanche", "vocab"),
            brk("en conclusion", "ahn kohn-klew-zyon", "in conclusion", "essay wrap-up", "en conclusion", "vocab"),
            brk("avantage", "ah-vahn-tahzh", "advantage (masc.)", "un avantage", "l'avantage", "vocab", ["avantage", "l'avantage", "avantages"]),
            brk("inconvénient", "an-kohn-veh-nyahn", "drawback (masc.)", "un inconvénient", "l'inconvénient", "vocab", ["inconvénient", "inconvénients"]),
            brk("essentiel", "eh-sahn-syel", "essential", "il est essentiel de / que", "essentiel", "vocab"),
        ],
        "blueprint": {
            "headline": "The 3-Move DELF B2 Argument Frame",
            "bullets": [
                "Move 1 (Concede fairly): **`Certes, il y a des inconvénients...`** ('Admittedly, there are drawbacks...')",
                "Move 2 (Pivot crisply): **`Néanmoins, les avantages sont...`** ('Nevertheless...') or **`En revanche...`** ('On the other hand...')",
                "Move 3 (Synthesize): **`En conclusion, ce qui est essentiel, c'est...`**",
            ],
            "contrasts": [
                {"left": "Certes, c'est cher", "right": "Néanmoins, c'est essentiel", "note": "Balanced two-sided reasoning examiners reward at B2", "audioText": "Certes, c'est cher. Néanmoins, c'est essentiel."},
                {"left": "l'avantage", "right": "l'inconvénient", "note": "Weighing pros & cons in any B2 topic", "audioText": "les avantages et les inconvénients"},
            ],
        },
        "builds": [
            bld("tiles", "Admittedly there are drawbacks; nevertheless, the quality is great.", "Certes il y a des inconvénients, néanmoins la qualité est super", ["certes", "il y a", "des", "inconvénients", "néanmoins", "la", "qualité", "est", "super"], ["en revanche", "avantage"], ["Certes il y a des inconvénients néanmoins la qualité est super", "Certes, il y a des inconvénients, néanmoins la qualité est super"], "certes ... néanmoins", "Certes, il y a des inconvénients, néanmoins la qualité est super."),
            bld("tiles", "On the other hand, there are advantages.", "En revanche, il y a des avantages", ["en revanche", "il y a", "des", "avantages"], ["certes", "inconvénients"], ["En revanche il y a des avantages", "En revanche, il y a des avantages"], "en revanche = on the other hand", "En revanche, il y a des avantages."),
            bld("tiles", "In conclusion, what is essential is the solution.", "En conclusion, ce qui est essentiel, c'est la solution", ["en conclusion", "ce qui", "est", "essentiel", "c'est", "la", "solution"], ["ce que", "résultat"], ["En conclusion ce qui est essentiel c'est la solution", "En conclusion, ce qui est essentiel, c'est la solution"], "en conclusion + ce qui est essentiel", "En conclusion, ce qui est essentiel, c'est la solution."),
            bld("text", "Type in French: 'Although the measure is difficult, it is essential'", "Bien que la mesure soit difficile, elle est essentiel", ["bien que", "la", "mesure", "soit", "difficile", "elle", "est", "essentiel"], [], ["Bien que la mesure soit difficile elle est essentiel", "Bien que la mesure soit difficile, elle est essentielle"], "bien que + soit", "Bien que la mesure soit difficile, elle est essentielle."),
            bld("text", "Type in French: 'Admittedly it is difficult; nevertheless we will succeed'", "Certes c'est difficile, néanmoins nous allons réussir", ["certes", "c'est", "difficile", "néanmoins", "nous", "allons", "réussir"], [], ["Certes c'est difficile néanmoins nous allons réussir", "Certes, c'est difficile, néanmoins nous allons réussir"], "certes + néanmoins", "Certes, c'est difficile, néanmoins nous allons réussir."),
        ],
        "dialogue": {
            "title": "DELF B2 Examiner Synthesis",
            "plays": 2,
            "turns": [
                turn("Examinateur", "Tu as trouvé une solution pour le projet ?", ["tu", "as", "trouvé", "une", "solution", "pour", "le", "projet"], "Did you find a solution for the project?"),
                turn("Candidat", "Certes, le coût est un inconvénient. Néanmoins, en revanche, les avantages sont importants.", ["certes", "le", "coût", "est", "un", "inconvénient", "néanmoins", "en revanche", "les", "avantages", "sont", "importants"], "Admittedly the cost is a drawback. Nevertheless, the advantages are important."),
            ],
            "questions": [
                qst("What two sides does the speaker weigh?", ["Weather and food", "Costs/drawbacks vs advantages", "Trains vs hotels"], 1, "coût/inconvénient vs avantages."),
                qst("Which connector introduces the balanced counter-turn?", ["Néanmoins", "Avant", "Pendant que"], 0, "Néanmoins pivots cleanly after Certes."),
            ],
        },
        "checkout": {
            "scenario": "DELF B2 Oral Capstone: deliver a concise 3-part synthesis.",
            "promptEn": "Say: 'Admittedly there is a drawback; nevertheless, on the other hand, there are advantages. In conclusion, it is essential.'",
            "tokens": ["certes", "il y a", "un", "inconvénient", "néanmoins", "en revanche", "il y a", "des", "avantages", "en conclusion", "c'est", "essentiel"],
            "distractors": ["cependant", "malgré"],
            "accepted": ["Certes il y a un inconvénient néanmoins en revanche il y a des avantages en conclusion c'est essentiel", "Certes, il y a un inconvénient, néanmoins, en revanche, il y a des avantages. En conclusion, c'est essentiel."],
            "sample": "Certes, il y a un inconvénient, néanmoins, en revanche, il y a des avantages. En conclusion, c'est essentiel.",
            "hint": "certes + néanmoins / en revanche + en conclusion",
        },
    },
])


# ==============================================================================
# JAPANESE UPPER LEVELS: N4 (17..22), N3 (23..28), N2 (29..34)
# ==============================================================================

JP_UPPER_UNITS = [
    # --- JLPT N4 ---
    {
        "id": "jp-n4-1", "lang": "jp", "level": "N4", "ord": 17,
        "chapter": "JLPT N4 · Plain Speech, Experience & Conditionals",
        "title": "Plain Speech (`普通形`): Dictionary & `〜ない` Forms",
        "subtitle": "Unlock casual friend speech AND the plain-verb LEGO connector needed for all N4–N2 grammar.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("行く", "いく (iku)", "to go (plain dict.)", "polite 行きます -> plain 行く / 行かない", "いく", "grammar", ["行く", "行かない", "行きませんか"]),
            brk("食べる", "たべる (taberu)", "to eat (plain dict.)", "Ichidan: drop る -> 食べない", "たべる", "grammar", ["食べる", "食べない"]),
            brk("飲む", "のむ (nomu)", "to drink (plain dict.)", "Godan: -む -> -ま + ない = 飲まない", "のむ", "grammar", ["飲む", "飲まない"]),
            brk("見る", "みる (miru)", "to watch / see (plain dict.)", "見る / 見ない", "みる", "grammar", ["見る", "見ない"]),
            brk("買う", "かう (kau)", "to buy (plain dict.)", "exception! -う -> -わ + ない = 買わない", "かう", "grammar", ["買う", "買わない"]),
            brk("する", "する (suru)", "to do (plain dict.)", "irregular: する / しない", "する", "grammar", ["する", "しない"]),
            brk("だ", "da", "is / am (plain of です)", "negative: じゃない", "だ", "grammar", ["だ", "じゃない"]),
            brk("うん", "un", "yeah (casual はい)", "casual yes", "うん", "vocab"),
            brk("ううん", "uun", "nah / no (casual いいえ)", "casual no", "ううん", "vocab"),
        ],
        "blueprint": {
            "headline": "Why Plain Form (`普通形`) Unlocks BOTH Casual Friends & N4–N2 Grammar",
            "bullets": [
                "Polite `〜ます` only sits at the very end of a sentence. Anytime you embed an action inside a bigger sentence (`I think...`, `before...`, `have ever...`), Japanese REQUIRES the **plain form**.",
                "To make `-ない` (plain don't/won't): **Ichidan** (`食べる`, `見る`) drops `る` -> `食べない`. **Godan** (`行く`, `飲む`) slides the last syllable to its **`a`-row + ない** (`iku -> ika + nai = 行かない`, `kau -> kawa + nai = 買わない`!).",
            ],
            "contrasts": [
                {"left": "行きます / 行きません", "right": "行く / 行かない", "note": "Polite vs Casual / Connector plain form", "audioText": "いきます。いく。いかない。"},
                {"left": "食べない", "right": "買わない", "note": "Ichidan drops る vs Godan う turns into わ before ない!", "audioText": "たべない。かわない。"},
            ],
        },
        "builds": [
            bld("tiles", "Do you eat sushi? (casual)", "すしを食べる？", ["すし", "を", "食べる"], ["食べます", "食べない"], ["すしを食べる"], "casual drops です/か — just raise tone!", "すし を 食べる？", {"食べる": "たべる · eat (plain)"}),
            bld("tiles", "Nah, I won't go tomorrow. (casual)", "ううん、あした行かない", ["ううん", "あした", "行かない"], ["うん", "行きません"], ["ううんあした行かない", "ううん、あした行かない"], "iku -> ikana + i", "ううん、あした行かない。", {"行かない": "いかない · won't go"}),
            bld("tiles", "I don't buy expensive coffee. (casual)", "高いコーヒーは買わない", ["高い", "コーヒー", "は", "買わない"], ["買う", "飲まない"], ["高いコーヒーは買わない"], "-う turns into -わ + ない -> 買わない", "高い コーヒー は 買わない。", {"買わない": "かわない · don't buy"}),
            bld("text", "Type in Japanese: 'Tomorrow is Saturday' (casual: ashita wa doyoubi da)", "あしたはどようびだ", ["あした", "は", "どようび", "だ"], [], ["あしたはどようびだ"], "plain です -> だ", "あしたはどようびだ。"),
            bld("text", "Type in Japanese: 'I won't drink beer' (casual: biiru wo nomanai)", "ビールを飲まない", ["ビール", "を", "飲まない"], [], ["ビールを飲まない"], "nomu -> nomanai", "ビールを飲まない。"),
        ],
        "dialogue": {
            "title": "Texting a Friend",
            "plays": 1,
            "turns": [
                turn("ともだち", "きょう、カフェ へ 行く？", ["きょう", "カフェ", "へ", "行く"], "Going to the café today?"),
                turn("あなた", "ううん、きょう は じかん が ありません。あした 行く！", ["ううん", "きょう", "は", "行く"], "Nah, I have no time today. I'll go tomorrow!"),
            ],
            "questions": [
                qst("How do friends ask yes/no questions casually?", ["Add です か", "Raise tone on the plain verb (行く？)", "Use ません"], 1, "Casual questions omit か and use rising intonation on plain form."),
                qst("What is the plain negative of 行く?", ["行くない", "行かない", "行きない"], 1, "k + a + nai = 行かない."),
            ],
        },
        "checkout": {
            "scenario": "Reply casually to a friend inviting you out.",
            "promptEn": "Say (casual): 'Yeah! I eat bread, and I don't drink coffee.'",
            "tokens": ["うん", "パン", "を", "食べる", "コーヒー", "は", "飲まない"],
            "distractors": ["ううん", "買わない"],
            "accepted": ["うん パンを食べる コーヒーは飲まない", "うん、パンを食べる。コーヒーは飲まない。"],
            "sample": "うん、パンを食べる。コーヒーは飲まない。",
            "hint": "うん + パンを食べる + コーヒーは飲まない",
        },
    },
    {
        "id": "jp-n4-2", "lang": "jp", "level": "N4", "ord": 18,
        "chapter": "JLPT N4 · Plain Speech, Experience & Conditionals",
        "title": "Thoughts & Plain Past (`〜と思う`, `〜と言う`, `〜た`)",
        "subtitle": "Express opinions (`I think that...`) and quote what people said using plain past `〜た`.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("行った", "いった (itta)", "went (plain past)", "行って -> 行った! (exact twin of て-form!)", "いった", "grammar", ["行った", "行かなかった"]),
            brk("食べた", "たべた (tabeta)", "ate (plain past)", "食べて -> 食べた!", "たべた", "grammar", ["食べた", "食べなかった"]),
            brk("飲んだ", "のんだ (nonda)", "drank (plain past)", "飲んで -> 飲んだ!", "のんだ", "grammar", ["飲んだ", "飲まなかった"]),
            brk("見た", "みた (mita)", "saw (plain past)", "見て -> 見た", "みた", "grammar"),
            brk("した", "shita", "did (plain past)", "して -> した", "した", "grammar"),
            brk("と思います", "とおもいます (to omoimasu)", "I think that...", "MUST have PLAIN form before と!", "とおもいます", "grammar", ["と思います", "と思う"]),
            brk("と言いました", "といいました (to iimashita)", "said that...", "plain clause + と 言いました", "といいました", "grammar", ["と言いました", "と言う"]),
            brk("ない", "nai", "don't have / isn't (plain of ありません)", "plain negative adj/existence", "ない", "grammar"),
            brk("つもり", "tsumori", "plan / intend to", "行く つもり です", "つもり", "grammar"),
        ],
        "blueprint": {
            "headline": "Already Know `て`-Form? Swap `て -> た` / `で -> だ` = Plain Past Done!",
            "bullets": [
                "Zero new conjugation tables! `食べて -> 食べた`, `飲んで -> 飲んだ`, `行って -> 行った`.",
                "To say **`'I think that...'`** (`〜と思います`) or **`'He said...'`** (`〜と言いました`), put the **plain form** right before **`と`** (`高い と思います` = I think it's expensive — NEVER `高いですと思います`!).",
                "`[plain verb] + つもり です` = `'I intend / plan to...'`.",
            ],
            "contrasts": [
                {"left": "高い と思います", "right": "おいしい と言いました", "note": "Keep です OUT before と — always plain form!", "audioText": "たかいとおもいます。おいしいといいました。"},
                {"left": "行って -> 行った", "right": "飲んで -> 飲んだ", "note": "て-form endings map 1-to-1 to plain past!", "audioText": "いって、いった。のんで、のんだ。"},
            ],
        },
        "builds": [
            bld("tiles", "I think this sushi is delicious.", "これはおいしいと思います", ["これ", "は", "おいしい", "と思います"], ["です", "と言いました"], ["これはおいしいと思います", "これ は おいしい と思います"], "no です before と!", "これ は おいしい と思います。", {"と思います": "とおもいます · think"}),
            bld("tiles", "My friend said he/she drank coffee.", "ともだちはコーヒーを飲んだと言いました", ["ともだち", "は", "コーヒー", "を", "飲んだ", "と言いました"], ["飲みました", "と思います"], ["ともだちはコーヒーを飲んだと言いました"], "plain past 飲んだ before と!", "ともだち は コーヒー を 飲んだ と言いました。", {"飲んだ": "のんだ · drank (plain)"}),
            bld("tiles", "I plan to go to Japan tomorrow.", "あした日本へ行くつもりです", ["あした", "日本", "へ", "行く", "つもり", "です"], ["行った", "行きます"], ["あした日本へ行くつもりです"], "plain dict. 行く + つもり", "あした 日本 へ 行く つもり です。", {"つもり": "plan to"}),
            bld("text", "Type in Japanese: 'I think I won't go' (ikanai to omoimasu)", "行かないと思います", ["行かない", "と思います"], [], ["行かないと思います"], "plain negative 行かない + と", "行かないと思います。", {}),
            bld("text", "Type in Japanese: 'I think yesterday was quiet' (shizuka datta? wait: use い-adj! 'Yesterday sushi was expensive' -> 'I think coffee isn't expensive')", "コーヒーは高くないと思います", ["コーヒー", "は", "高くない", "と思います"], [], ["コーヒーは高くないと思います"], "高くない + と思います", "コーヒーは高くないと思います。", {}),
        ],
        "dialogue": {
            "title": "Weekend Plans & Quotes",
            "plays": 1,
            "turns": [
                turn("A", "ともだち は あした 駅 の カフェ へ 行く と言いました。", ["ともだち", "は", "あした", "駅", "の", "カフェ", "へ", "行く", "と言いました"], "My friend said they're going to the station café tomorrow."),
                turn("B", "そこ は しずか だ と思います か。", ["そこ", "は", "しずか", "だ", "と思います", "か"], "Do you think it's quiet there?"),
                turn("A", "うん、高くない と思います。", ["うん", "高くない", "と思います"], "Yeah, I think it isn't expensive."),
            ],
            "questions": [
                qst("What did Speaker A's friend say?", ["They won't go", "They are going to the station café tomorrow", "It's closed"], 1, "駅 の カフェ へ 行く と言いました。"),
                qst("Notice 'しずか だ と思います' — why is だ there?", ["な-adj and nouns need だ before と", "Because it's past tense", "Casual yes"], 0, "な-adjectives and nouns require plain だ before と."),
            ],
        },
        "checkout": {
            "scenario": "State your plan and an opinion cleanly.",
            "promptEn": "Say: 'I plan to go to Japan. I think sushi is delicious!'",
            "tokens": ["日本", "へ", "行く", "つもり", "です", "すし", "は", "おいしい", "と思います"],
            "distractors": ["行った", "と言いました"],
            "accepted": ["日本へ行くつもりです すしはおいしいと思います", "日本へ行くつもりです。すしはおいしいと思います。"],
            "sample": "日本へ行くつもりです。すしはおいしいと思います。",
            "hint": "行く + つもり です + おいしい + と思います",
        },
    },
    {
        "id": "jp-n4-3", "lang": "jp", "level": "N4", "ord": 19,
        "chapter": "JLPT N4 · Plain Speech, Experience & Conditionals",
        "title": "Experience (`〜たことがある`) & Sampling Actions (`〜たり〜たりする`)",
        "subtitle": "Talk about what you have experienced in life and things you do on weekends.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("ことがあります", "koto ga arimasu", "have done / have experienced (before)", "Plain PAST 〜た + ことがあります!", "ことがあります", "grammar", ["ことがあります", "ことがありません"]),
            brk("たり", "tari", "do things like ~ (non-exhaustive)", "Plain PAST 〜た + り! Pair 2 actions!", "たり", "grammar", ["たり", "食べたり", "飲んだり", "見たり", "行ったり"]),
            brk("します (rep)", "shimasu", "do (anchors 〜たり〜たりする)", "〜たり 〜たり します / しました", "します", "grammar"),
            brk("おもしろい", "omoshiroi", "interesting / fun", "おもしろかった", "おもしろい", "vocab", ["おもしろい", "おもしろかった"]),
            brk("もう", "mou", "already", "もう 食べました", "もう", "vocab"),
            brk("まだ", "mada", "not yet / still", "まだ です", "まだ", "vocab"),
        ],
        "blueprint": {
            "headline": "Plain Past (`〜た`) Powers BOTH Experience AND Activity Lists",
            "bullets": [
                "**`[〜た form] + ことがあります`**: `'I have [done X] before'` (`日本 へ 行った ことがあります` = I've been to Japan). NEVER use present `行く` here!",
                "**`[Action 1〜たり] [Action 2〜たり] します`**: `'do things like X and Y (among other things)'` — take the plain past (`食べた`, `飲んだ`) and stick `り` on the end (`食べたり、飲んだり しました`)!",
            ],
            "contrasts": [
                {"left": "きのう 行きました", "right": "行った ことがあります", "note": "Specific yesterday vs general life experience", "audioText": "きのういきました。いったことがあります。"},
                {"left": "食べたり 飲んだり します", "right": "食べたり 飲んだり しました", "note": "Final します decides present/past for BOTH actions!", "audioText": "たべたり のんだり します。"},
            ],
        },
        "builds": [
            bld("tiles", "I have been to Japan before.", "日本へ行ったことがあります", ["日本", "へ", "行った", "ことがあります"], ["行く", "ことがありません"], ["日本へ行ったことがあります", "日本 へ 行った ことがあります"], "plain past 行った + ことがあります", "日本 へ 行った ことがあります。"),
            bld("tiles", "I have never eaten sushi before.", "すしを食べたことがありません", ["すし", "を", "食べた", "ことがありません"], ["食べる", "ことがあります"], ["すしを食べたことがありません", "すし を 食べた ことがありません"], "食べた + ことがありません", "すし を 食べた ことがありません。"),
            bld("tiles", "On weekends (Saturday) I do things like watch movies and eat at cafés.", "どようびはえいがを見たり、カフェで食べたりします", ["どようび", "は", "えいが", "を", "見たり", "カフェ", "で", "食べたり", "します"], ["見た", "食べて"], ["どようびはえいがを見たりカフェで食べたりします", "どようびはえいがを見たり、カフェで食べたりします"], "見たり + 食べたり + します", "どようびはえいがを見たり、カフェで食べたりします。"),
            bld("text", "Type in Japanese: 'Have you seen this movie before?' (kono -> kore wo mita koto ga arimasu ka)", "これを見たことがありますか", ["これ", "を", "見た", "ことがあります", "か"], [], ["これを見たことがありますか", "これ を 見た ことがあります か"], "見た + ことがあります + か", "これを見たことがありますか？"),
            bld("text", "Type in Japanese: 'Yesterday I drank coffee, went to a shop, etc.' (nomidari ittari shimashita)", "きのうコーヒーを飲んだり、みせへ行ったりしました", ["きのう", "コーヒー", "を", "飲んだり", "みせ", "へ", "行ったり", "しました"], [], ["きのうコーヒーを飲んだりみせへ行ったりしました", "きのうコーヒーを飲んだり、みせへ行ったりしました"], "飲んだり + 行ったり + しました", "きのうコーヒーを飲んだり、みせへ行ったりしました。"),
        ],
        "dialogue": {
            "title": "Travel Experience",
            "plays": 1,
            "turns": [
                turn("A", "日本 へ 行った ことがあります か。", ["日本", "へ", "行った", "ことがあります", "か"], "Have you ever been to Japan?"),
                turn("B", "はい、あります！カフェ で コーヒー を 飲んだり、おいしい すし を 食べたり しました。とても おもしろかった です！", ["はい", "あります", "カフェ", "で", "コーヒー", "を", "飲んだり", "おいしい", "すし", "を", "食べたり", "しました", "とても", "おもしろかった", "です"], "Yes, I have! I drank coffee at cafés, ate delicious sushi, and so on. It was very fun!"),
            ],
            "questions": [
                qst("Has Speaker B been to Japan?", ["No, never", "Yes ('はい、あります')", "Plans to next week"], 1, "Short reply is はい、あります (Yes, I have)."),
                qst("Why did Speaker B use 飲んだり...食べたり?", ["Listing a couple example activities out of many", "Strict chronological order", "Comparison"], 0, "〜たり〜たり lists representative activities."),
            ],
        },
        "checkout": {
            "scenario": "Share your experience and weekend activities.",
            "promptEn": "Say: 'I have eaten sushi before. On Sunday I do things like watch movies and drink tea.'",
            "tokens": ["すし", "を", "食べた", "ことがあります", "にちようび", "えいが", "を", "見たり", "おちゃ", "を", "飲んだり", "します"],
            "distractors": ["食べたり", "行きました"],
            "accepted": ["すしを食べたことがあります にちようびえいがを見たりおちゃを飲んだりします", "すしを食べたことがあります。にちようび、えいがを見たりおちゃを飲んだりします。"],
            "sample": "すしを食べたことがあります。にちようび、えいがを見たりおちゃを飲んだりします。",
            "hint": "食べたことがあります + 見たり...飲んだりします",
        },
    },
    {
        "id": "jp-n4-4", "lang": "jp", "level": "N4", "ord": 20,
        "chapter": "JLPT N4 · Plain Speech, Experience & Conditionals",
        "title": "Potential Form (`話せる / 食べられる`) & Obligation (`〜なければならない`)",
        "subtitle": "Say what you CAN do (marking the ability target with `が`) and what you MUST do.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("話せます", "はなせます (hanasemasu)", "can speak", "話す -> 話せる / 話せます", "はなせます", "grammar", ["話せます", "話せますか", "話せません"]),
            brk("読めます", "よめます (yomemasu)", "can read", "読む -> 読める / 読めます", "よめます", "grammar", ["読めます", "読めません"]),
            brk("食べられます", "たべられます (taberaremasu)", "can eat", "食べる -> 食べられる", "たべられます", "grammar", ["食べられます", "食べられません"]),
            brk("行けます", "いけます (ikemasu)", "can go", "行く -> 行ける / 行けます", "いけます", "grammar", ["行けます", "行けません"]),
            brk("漢字", "かんじ (kanji)", "Kanji characters", "漢字 が 読めます", "かんじ", "kanji"),
            brk("なければなりません", "nakereba narimasen", "must / have to (polite)", "plain 〜ない drop い -> ければなりません!", "なければなりません", "grammar", ["なければなりません", "行かなければなりません", "帰らなければなりません", "飲まなければなりません"]),
            brk("なくてもいいです", "nakutemo ii desu", "don't have to", "no obligation!", "なくてもいいです", "grammar", ["なくてもいいです", "行かなくてもいいです"]),
            brk("すぐ", "sugu", "right away / soon", "すぐ 帰ります", "すぐ", "vocab"),
        ],
        "blueprint": {
            "headline": "Potential (`can`) Shifts Object `を -> が`! · Plain `-ない` Builds Obligation",
            "bullets": [
                "Potential verbs express ability/possibility (`日本語 が 話せます` = I can speak Japanese, `漢字 が 読めます` = I can read Kanji). Notice: capabilities take **`が`**, NOT `を`!",
                "For Godan verbs, shift the final syllable to its **`e`-row** (`iku -> ikeru = 行ける`, `nomu -> nomeru`). For Ichidan (`食べる`), add **`られる`** (`食べられる`).",
                "Obligation: take `〜ない` (`行かない`), drop `-い` -> **`行かなければなりません`** (`I have to go`)!",
            ],
            "contrasts": [
                {"left": "日本語 を 話します", "right": "日本語 が 話せます", "note": "を + speak vs が + CAN speak", "audioText": "にほんごをはなします。にほんごがはなせます。"},
                {"left": "行かなければなりません", "right": "行かなくてもいいです", "note": "must go vs don't have to go", "audioText": "いかなければなりません。いかなくてもいいです。"},
            ],
        },
        "builds": [
            bld("tiles", "I can read Kanji a little.", "漢字がすこし読めます", ["漢字", "が", "すこし", "読めます"], ["を", "読めません"], ["漢字がすこし読めます", "漢字 が すこし 読めます"], "potential takes が!", "漢字 が すこし 読めます。", {"漢字": "かんじ · Kanji", "読めます": "よめます · can read"}),
            bld("tiles", "I cannot eat fish.", "さかなが食べられません", ["さかな", "が", "食べられません"], ["を", "食べません"], ["さかなが食べられません", "さかな が 食べられません"], "食べられる -> negative 食べられません", "さかな が 食べられません。"),
            bld("tiles", "I have to go to the station right away.", "すぐ駅へ行かなければなりません", ["すぐ", "駅", "へ", "行かなければなりません"], ["行かなくてもいいです", "行きたい"], ["すぐ駅へ行かなければなりません", "すぐ 駅 へ 行かなければなりません"], "行かない -> 行かなければなりません", "すぐ 駅 へ 行かなければなりません。"),
            bld("text", "Type in Japanese: 'Can you speak Japanese?' (nihongo ga hanasemasu ka)", "日本語が話せますか", ["日本語", "が", "話せます", "か"], [], ["日本語が話せますか", "日本語 が 話せます か"], "日本語 が 話せます か", "日本語が話せますか？"),
            bld("text", "Type in Japanese: 'Tomorrow you don't have to go' (ashita ikanakutemo ii desu)", "あした行かなくてもいいです", ["あした", "行かなくてもいいです"], [], ["あした行かなくてもいいです"], "行かない -> 行かなくてもいいです", "あした行かなくてもいいです。"),
        ],
        "dialogue": {
            "title": "Schedule Check",
            "plays": 1,
            "turns": [
                turn("A", "あした、かいしゃ へ 行かなければなりません か。", ["あした", "かいしゃ", "へ", "行かなければなりません", "か"], "Do you have to go to the office tomorrow?"),
                turn("B", "いいえ、あした は 行かなくてもいいです！でも、漢字 が まだ 読めません から、すぐ うち へ 帰らなければなりません。", ["いいえ", "あした", "は", "行かなくてもいいです", "でも", "漢字", "が", "まだ", "読めません", "から", "すぐ", "うち", "へ", "帰らなければなりません"], "No, tomorrow I don't have to go! But since I still can't read Kanji, I have to go home right away."),
            ],
            "questions": [
                qst("Does Speaker B have to go to the office tomorrow?", ["Yes, at 3 PM", "No, doesn't have to (行かなくてもいいです)", "Yes, by train"], 1, "あした は 行かなくてもいいです。"),
                qst("What can Speaker B NOT read yet?", ["Katakana", "Kanji (漢字がまだ読めません)", "Menus"], 1, "漢字 が まだ 読めません。"),
            ],
        },
        "checkout": {
            "scenario": "Explain what you can do and what you have to do.",
            "promptEn": "Say: 'I can speak Japanese a little, and I have to go home right away.'",
            "tokens": ["日本語", "が", "すこし", "話せます", "すぐ", "うち", "へ", "帰らなければなりません"],
            "distractors": ["を", "行かなくてもいいです"],
            "accepted": ["日本語がすこし話せます すぐうちへ帰らなければなりません", "日本語がすこし話せます。すぐうちへ帰らなければなりません。"],
            "sample": "日本語がすこし話せます。すぐうちへ帰らなければなりません。",
            "hint": "日本語 が すこし 話せます + すぐ うち へ 帰らなければなりません",
        },
    },
    {
        "id": "jp-n4-5", "lang": "jp", "level": "N4", "ord": 21,
        "chapter": "JLPT N4 · Plain Speech, Experience & Conditionals",
        "title": "The 4 Conditionals Contrasted (`〜たら, 〜ば, 〜と, 〜なら`)",
        "subtitle": "Stop guessing which `'if / when'` to pick in JLPT N4 reading and listening.",
        "estMin": 9, "ltTracks": [],
        "bricks": [
            brk("行ったら", "ittara", "if / when I go (たら conditional)", "Plain past 〜た + ら = universal IF/WHEN!", "いったら", "grammar", ["行ったら", "食べたら", "あったら", "安かったら", "安ければ", "よければ"]),
            brk("と (cond.)", "to", "whenever / automatically happens", "Dictionary form + と -> natural consequence (no commands after と!)", "と", "grammar", ["と"]),
            brk("なら", "nara", "if it's [topic] / speaking of...", "Noun / plain + なら (responds to listener!)", "なら", "grammar"),
            brk("あけます", "akemasu", "open (e.g. door/window)", "あけると", "あけます", "grammar", ["あけます", "あける"]),
            brk("駅 に ついたら", "tsuitara", "when arriving at station", "つきます -> ついたら", "ついたら", "grammar", ["ついたら", "つく"]),
            brk("電話します", "でんわします (denwa shimasu)", "call / phone", "でんわします", "でんわします", "vocab", ["電話します", "電話してください"]),
            brk("あつい (summer)", "atsui", "hot", "reinforce!", "あつい", "vocab"),
        ],
        "blueprint": {
            "headline": "4 Flavors of `'If / When'` — Pick by Situation",
            "bullets": [
                "1. **`〜たら`** (plain past + `ら`): The #1 safe all-rounder for specific one-time future events (`駅 に ついたら、電話してください` = When you reach the station, call me).",
                "2. **`[Dict.] + と`**: Natural / mechanical law (`ここ を あけると、寒い です` = When you open this, it gets cold). NEVER put requests (`ください`) after `と`!",
                "3. **`[Condition]〜ば`** (`安ければ` = if it's cheap): General hypothetical condition.",
                "4. **`[Topic] + なら`**: Advice picking up what the OTHER person just mentioned (`日本 なら、すし が いい です` = If we're talking about Japan...).",
            ],
            "contrasts": [
                {"left": "ついたら 電話してください", "right": "あけると さむい", "note": "One-time future + request (たら) vs automatic consequence (と)", "audioText": "えきについたら、でんわしてください。"},
                {"left": "日本 なら すし", "right": "安ければ 買います", "note": "Topic-picking (なら) vs general condition (ば)", "audioText": "にほんなら、すしがいいです。"},
            ],
        },
        "builds": [
            bld("tiles", "When you arrive at the station, please call me.", "駅についたら、電話してください", ["駅", "に", "ついたら", "電話してください"], ["つく", "と"], ["駅についたら電話してください", "駅についたら、電話してください"], "requests ALWAYS use 〜たら, never 〜と!", "駅 に ついたら、電話してください。", {"ついたら": "ついたら · when arriving"}),
            bld("tiles", "If it's cheap, I want to buy it.", "やすかったら、買いたいです", ["安かったら", "買いたい", "です"], ["なら", "ついたら"], ["安かったら買いたいです", "安かったら、買いたいです"], "Note: let's match brick '安かったら'!", "安かったら、買いたい です。"),
            bld("tiles", "If it's Japan (speaking of Japan), trains are convenient!", "日本なら、でんしゃがべんりです", ["日本", "なら", "でんしゃ", "が", "べんり", "です"], ["と", "行ったら"], ["日本ならでんしゃがべんりです", "日本なら、でんしゃがべんりです"], "responding to topic -> なら", "日本 なら、でんしゃ が べんり です。"),
            bld("text", "Type in Japanese: 'When you eat sushi, drink tea!' -> wait no request with と! 'When I open here, it is cold'", "ここをあけると、さむいです", ["ここ", "を", "あける", "と", "さむい", "です"], [], ["ここをあけるとさむいです", "ここをあけると、さむいです"], "natural cause -> あける と", "ここをあけると、さむいです。"),
            bld("text", "Type in Japanese: 'If you have time, won't you go?' (jikan ga attara ikimasen ka)", "じかんがあったら、行きませんか", ["じかん", "が", "あったら", "行きませんか"], [], ["じかんがあったら行きませんか", "じかんがあったら、行きませんか"], "あった + ら", "じかんがあったら、行きませんか？"),
        ],
        "dialogue": {
            "title": "Meetup Plan",
            "plays": 1,
            "turns": [
                turn("A", "駅 に ついたら、電話してください。", ["駅", "に", "ついたら", "電話してください"], "When you arrive at the station, please call me."),
                turn("B", "はい！おいしい カフェ が あったら、そこ で 飲みましょう。", ["はい", "おいしい", "カフェ", "が", "あったら", "そこ", "で"], "Yes! If there's a tasty café, let's drink there!"),
            ],
            "questions": [
                qst("Why does Speaker A use ついたら instead of つくと?", ["ください (a request) cannot follow 〜と", "It's past tense", "Formal Keigo"], 0, "Requests/commands work with 〜たら, never 〜と."),
                qst("What does あったら mean?", ["If/when there is...", "Because there was", "Even if"], 0, "あった (past of あります) + ら."),
            ],
        },
        "checkout": {
            "scenario": "Give directions and react to a destination topic.",
            "promptEn": "Say: 'If it's Japan, sushi is delicious. When you arrive, please call me!'",
            "tokens": ["日本", "なら", "すし", "が", "おいしい", "です", "ついたら", "電話してください"],
            "distractors": ["あける", "と"],
            "accepted": ["日本ならすしがおいしいです ついたら電話してください", "日本なら、すしがおいしいです。ついたら、電話してください。"],
            "sample": "日本なら、すしがおいしいです。ついたら、電話してください。",
            "hint": "日本なら + ついたら 電話してください",
        },
    },
    {
        "id": "jp-n4-6", "lang": "jp", "level": "N4", "ord": 22,
        "chapter": "JLPT N4 · Plain Speech, Experience & Conditionals",
        "title": "Favors (`〜てくれる / 〜てもらう`), Passive & `〜ので / 〜のに` (N4 Capstone)",
        "subtitle": "Express gratitude for favors, polite reasons (`ので`), and unexpected contrast (`のに`).",
        "estMin": 9, "ltTracks": [],
        "bricks": [
            brk("くれます", "kuremasu", "gives TO me / my side", "never 'I give you'!", "くれます", "grammar", ["くれます", "くれました"]),
            brk("もらいます", "moraimasu", "receives (from someone)", "ともだち に もらいました", "もらいます", "grammar", ["もらいます", "もらいました"]),
            brk("おしえてくれました", "oshiete kuremashita", "kindly taught/told me", "〜て くれた = did for ME!", "おしえてくれました", "grammar", ["おしえてくれました", "おしえてもらいました"]),
            brk("ので", "node", "because (softer, objective)", "polite twin of から", "ので", "grammar"),
            brk("のに", "noni", "even though / despite", "disappointed/surprised contrast!", "のに", "grammar"),
            brk("見られました", "みられました (miraremashita)", "was seen (passive)", "みる -> みられる", "みられました", "grammar"),
            brk("な (before ので/のに)", "na", "connects な-adj/noun to ので/のに", "べんり なので / しずか なのに", "なので", "grammar", ["な", "なので", "なのに"]),
        ],
        "blueprint": {
            "headline": "Who Helped Whom (`くれる` vs `もらう`) & Gentle Reasons (`ので` vs `のに`)",
            "bullets": [
                "When someone does a favor for YOU, attach `〜て くれました` (`ともだち が おしえて くれました` = My friend kindly showed/taught me!). From YOUR angle ('I got them to...'), use `〜て もらいました`.",
                "`〜ので` = polite/soft `'because'`; **`〜のに`** = `'EVEN THOUGH'` with a tone of surprise (`高い のに おいしくない` = Even though it's expensive, it's not delicious!). Note: nouns & `な`-adjs add **`な`** before `ので / のに` (`べんり なので`).",
            ],
            "contrasts": [
                {"left": "べんり なので", "right": "べんり なのに", "note": "Because it's convenient (ので) vs Even though it's convenient (のに)", "audioText": "べんりなので。べんりなのに。"},
                {"left": "おしえて くれました", "right": "おしえて もらいました", "note": "Friend (が) gave me a favor vs I (は) received it from friend (に)", "audioText": "おしえてくれました。おしえてもらいました。"},
            ],
        },
        "builds": [
            bld("tiles", "A friend kindly taught/told me Japanese.", "ともだちが日本語をおしえてくれました", ["ともだち", "が", "日本語", "を", "おしえてくれました"], ["おしえてもらいました", "ので"], ["ともだちが日本語をおしえてくれました"], "subject is friend が -> くれました!", "ともだち が 日本語 を おしえてくれました。"),
            bld("tiles", "Even though this is expensive, it's not delicious.", "これは高いのにおいしくないです", ["これ", "は", "高い", "のに", "おいしくない", "です"], ["ので", "おいしい"], ["これは高いのにおいしくないです", "これは高いのに、おいしくないです"], "unexpected contrast -> のに", "これ は 高い のに、おいしくない です。"),
            bld("tiles", "Because the station is convenient, I go by train.", "駅がべんりなので、でんしゃで行きます", ["駅", "が", "べんり", "なので", "でんしゃ", "で", "行きます"], ["なのに", "から"], ["駅がべんりなのででんしゃで行きます", "駅がべんりなので、でんしゃで行きます"], "な-adj adds な before ので!", "駅 が べんり なので、でんしゃ で 行きます。"),
            bld("text", "Type in Japanese: 'I received a ticket from a friend' (tomodachi ni chiketto wo moraimashita)", "ともだちにチケットをもらいました", ["ともだち", "に", "チケット", "を", "もらいました"], [], ["ともだちにチケットをもらいました"], "received FROM friend -> に + もらいました", "ともだち に チケット を もらいました。"),
            bld("text", "Type in Japanese: 'Even though I don't have time, I went' (jikan ga nai noni ikimashita)", "じかんがないのに、行きました", ["じかん", "が", "ない", "のに", "行きました"], [], ["じかんがないのに行きました", "じかんがないのに、行きました"], "plain ない + のに", "じかんがないのに、行きました。"),
        ],
        "dialogue": {
            "title": "JLPT N4 Review Chat",
            "plays": 1,
            "turns": [
                turn("A", "あした なのに、まだ 漢字 が 読めません。", ["あした", "のに", "まだ", "漢字", "が", "読めません"], "Even though it's tomorrow, I still can't read Kanji."),
                turn("B", "きょう、ともだち が おしえてくれました！", ["きょう", "ともだち", "が", "おしえてくれました"], "Today my friend kindly taught me!"),
            ],
            "questions": [
                qst("Who did the teaching in 'ともだちが教えてくれました'?", ["The speaker", "The friend (ともだちが)", "The station clerk"], 1, "〜てくれました means the subject (ともだち) did the favor for me."),
                qst("Why does べんりなので include な?", ["べんり is a な-adjective", "Past tense marker", "Question particle"], 0, "な-adjectives and nouns require な before ので/のに."),
            ],
        },
        "checkout": {
            "scenario": "JLPT N4 Capstone: thank a friend for helping and note a contrast.",
            "promptEn": "Say: 'Even though I couldn't read Kanji, my friend kindly taught me!'",
            "tokens": ["漢字", "が", "読めません", "のに", "ともだち", "が", "おしえてくれました"],
            "distractors": ["ので", "もらいました"],
            "accepted": ["漢字が読めないのにおしえてくれました", "漢字が読めませんのにともだちがおしえてくれました", "漢字 が 読めません のに ともだち が おしえてくれました"],
            "sample": "漢字が読めないのに、ともだちがおしえてくれました。",
            "hint": "Note: plain before のに!",
        },
    },

    # --- JLPT N3 ---
    {
        "id": "jp-n3-1", "lang": "jp", "level": "N3", "ord": 23,
        "chapter": "JLPT N3 · Spoken Contractions, Deduction & News",
        "title": "Spoken Contractions (`〜ちゃう / 〜てる`) & Regret (`〜てしまう`)",
        "subtitle": "Bridge the gap from textbook N4 Japanese to how real Japanese sounds in conversation.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("てしまいました", "te shimaimashita", "ended up doing / finished completely", "regret or total completion!", "てしまいました", "grammar", ["てしまいました", "食べてしまいました", "忘れてしまいました"]),
            brk("ちゃった", "chatta", "accidentally did / finished (spoken 〜てしまった!)", "てしまった -> ちゃった!", "ちゃった", "grammar", ["ちゃった", "食べちゃった", "忘れちゃった", "飲んじゃった"]),
            brk("てる", "teru", "is doing (spoken 〜ている!)", "drop い in casual speech: 見てる / 食べてる", "てる", "grammar", ["てる", "食べてる", "飲んでる", "見てる"]),
            brk("なきゃ", "nakya", "gotta / have to (spoken 〜なければ!)", "行かなきゃ = gotta go!", "なきゃ", "grammar", ["なきゃ", "行かなきゃ", "帰らなきゃ"]),
            brk("忘れる", "わすれる (wasureru)", "to forget", "忘れてしまいました / 忘れちゃった", "わすれる", "vocab", ["忘れる", "忘れた", "忘れて"]),
            brk("全部", "ぜんぶ (zenbu)", "all / everything", "全部 食べちゃった", "ぜんぶ", "vocab"),
        ],
        "blueprint": {
            "headline": "Why Real Spoken Japanese Sounds Faster Than Genki Textbooks",
            "bullets": [
                "**`〜てしまう`** means `'finished completely'` OR `'oops, accidentally did it!'` (`全部 食べて しまいました` = I ate it all / accidentally ate it all). In everyday speech, **`てしま -> ちゃ`**, **`でしま -> じゃ`**: `食べちゃった`, `飲んじゃった`!",
                "Ongoing **`〜ています / 〜ている`** routinely drops the **`い`** out loud -> **`〜てる`** (`いま コーヒー 飲んでる` = drinking coffee now).",
                "Giant mouthful `〜なければならない` collapses to two crisp syllables: **`〜なきゃ`** (`もう 帰らなきゃ` = Gotta go home!).",
            ],
            "contrasts": [
                {"left": "食べて しまいました", "right": "食べちゃった", "note": "Textbook N4 vs Everyday N3 casual speech", "audioText": "たべてしまいました。たべちゃった。"},
                {"left": "帰らなければなりません", "right": "もう 帰らなきゃ", "note": "Formal obligation vs quick spoken contraction", "audioText": "かえらなければなりません。かえらなきゃ。"},
            ],
        },
        "builds": [
            bld("tiles", "Oops, I ended up eating all the bread! (polite)", "パンを全部食べてしまいました", ["パン", "を", "全部", "食べてしまいました"], ["飲んじゃった", "見てる"], ["パンを全部食べてしまいました"], "全部 = all; てしまいました = ended up", "パン を 全部 食べてしまいました。", {"全部": "ぜんぶ · all"}),
            bld("tiles", "Oops, I forgot my ticket! (casual)", "チケットを忘れちゃった！", ["チケット", "を", "忘れちゃった"], ["忘れる", "なきゃ"], ["チケットを忘れちゃった"], "忘れてしまった -> 忘れちゃった", "チケット を 忘れちゃった！", {"忘れちゃった": "accidentally forgot"}),
            bld("tiles", "I have to go to the station now! (casual)", "いま駅へ行かなきゃ", ["いま", "駅", "へ", "行かなきゃ"], ["帰らなきゃ", "てる"], ["いま駅へ行かなきゃ"], "行かなければ -> 行かなきゃ", "いま 駅 へ 行かなきゃ。", {"行かなきゃ": "gotta go"}),
            bld("text", "Type in Japanese: 'I'm drinking tea right now' (casual contraction: ocha wo nonderu)", "おちゃを飲んでる", ["おちゃ", "を", "飲んでる"], [], ["おちゃを飲んでる"], "飲んでいる -> 飲んでる", "おちゃを飲んでる。"),
            bld("text", "Type in Japanese: 'I'm watching a movie' (casual: eiga wo miteru)", "えいがを見てる", ["えいが", "を", "見てる"], [], ["えいがを見てる"], "見ている -> 見てる", "えいがを見てる。"),
        ],
        "dialogue": {
            "title": "In the Breakroom",
            "plays": 1,
            "turns": [
                turn("A", "あれ、パン は？もう 全部 食べちゃった？", ["パン", "は", "もう", "全部", "食べちゃった"], "Did you already eat all the bread?"),
                turn("B", "うん、おいしかった から 食べちゃった！いま もう 帰らなきゃ！", ["うん", "おいしかった", "から", "食べちゃった", "いま", "もう", "帰らなきゃ"], "Yeah, it was delicious so I ate it all! Gotta go home now!"),
            ],
            "questions": [
                qst("What happened to all the bread?", ["Forgot to buy it", "Speaker B ate it all (食べちゃった)", "Staff took it"], 1, "全部 食べちゃった！"),
                qst("What does 帰らなきゃ shorten?", ["帰らなければなりません (must go home)", "帰りませんか", "帰ったことがある"], 0, "なきゃ = spoken 〜なければなりません."),
            ],
        },
        "checkout": {
            "scenario": "React naturally in casual N3 conversation.",
            "promptEn": "Say (casual): 'Oops, I forgot my money! Now I gotta go home.'",
            "tokens": ["おかね", "を", "忘れちゃった", "いま", "うち", "へ", "帰らなきゃ"],
            "distractors": ["全部", "食べてる"],
            "accepted": ["おかねを忘れちゃった いまうちへ帰らなきゃ", "おかねを忘れちゃった！いまうちへ帰らなきゃ。"],
            "sample": "おかねを忘れちゃった！いまうちへ帰らなきゃ。",
            "hint": "忘れちゃった + 帰らなきゃ",
        },
    },
    {
        "id": "jp-n3-2", "lang": "jp", "level": "N3", "ord": 24,
        "chapter": "JLPT N3 · Spoken Contractions, Deduction & News",
        "title": "Decisions & Gradual Change (`〜ことにする / なる`, `〜ようにする / なる`)",
        "subtitle": "Separate personal choices (`する`) from external decisions/abilities (`なる`).",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("ことにしました", "koto ni shimashita", "decided to (MY choice)", "Verb(plain) + ことにしました", "ことにしました", "grammar", ["ことにしました", "ことにします"]),
            brk("ことになりました", "koto ni narimashita", "it was decided that (not my call)", "company/schedule decision -> なる!", "ことになりました", "grammar", ["ことになりました", "ことになります"]),
            brk("ようになりました", "you ni narimashita", "came to be able to (gradual shift)", "potential/habit shift -> ようになった!", "ようになりました", "grammar", ["ようになりました", "ようになります", "ようになった"]),
            brk("ようにしています", "you ni shite imasu", "try to make a habit of...", "daily effort! e.g. 毎日話すようにしています", "ようにしています", "grammar", ["ようにしています", "ようにします"]),
            brk("読む", "よむ (yomu)", "to read (plain dict.)", "読める / 話せる (can read/speak)", "よむ", "grammar", ["読む", "読める", "話せる", "読みます", "話したい"]),
            brk("東京", "とうきょう (toukyou)", "Tokyo", "東京 へ 行く ことになりました", "とうきょう", "kanji"),
            brk("会社", "かいしゃ (kaisha)", "company", "replaces かいしゃ!", "かいしゃ", "kanji"),
            brk("仕事", "しごと (shigoto)", "work / job", "仕事 で 東京 へ", "しごと", "kanji"),
        ],
        "blueprint": {
            "headline": "`する` = Active Decision/Effort · `なる` = Happened Naturally / Externally",
            "bullets": [
                "**`[Action] + ことにする`** = I consciously made a decision (`毎日 日本語 を 勉強する/話す ことにした`). **`ことになる`** = An outside force (boss, school, rule) decided it (`仕事 で 東京 へ 行く ことになりました` = I'm being transferred to Tokyo!).",
                "**`[Can-do] + ようになる`** tracks **milestone growth** you couldn't do before (`漢字 が 読める ようになりました` = I've become able to read Kanji!). **`〜ようにしている`** = active daily habit effort.",
            ],
            "contrasts": [
                {"left": "行く ことにしました", "right": "行く ことになりました", "note": "I decided to go vs It's been decided I'm going", "audioText": "いくことにしました。いくことになりました。"},
                {"left": "読める ようになりました", "right": "毎日 飲む ようにしています", "note": "Reached new ability (なる) vs practicing daily habit (する)", "audioText": "よめるようになりました。"},
            ],
        },
        "builds": [
            bld("tiles", "I decided to go to Tokyo tomorrow.", "あした東京へ行くことにしました", ["あした", "東京", "へ", "行く", "ことにしました"], ["ことになりました", "ようにしています"], ["あした東京へ行くことにしました"], "personal decision -> ことにしました", "あした 東京 へ 行く ことにしました。", {"東京": "とうきょう · Tokyo"}),
            bld("tiles", "It was decided that I'm going to Japan for work.", "仕事で日本へ行くことになりました", ["仕事", "で", "日本", "へ", "行く", "ことになりました"], ["ことにしました", "ようになりました"], ["仕事で日本へ行くことになりました"], "work/external rule -> ことになりました", "仕事 で 日本 へ 行く ことになりました。", {"仕事": "しごと · work"}),
            bld("tiles", "I have become able to read Kanji!", "漢字が読めるようになりました", ["漢字", "が", "読める", "ようになりました"], ["ようにしています", "ことにします"], ["漢字が読めるようになりました"], "gradual skill shift -> ようになりました", "漢字 が 読める ようになりました。"),
            bld("text", "Type in Japanese: 'I try to drink water every day' (mainichi mizu wo nomu you ni shite imasu)", "まいにち水を飲むようにしています", ["まいにち", "水", "を", "飲む", "ようにしています"], [], ["まいにち水を飲むようにしています"], "daily habit effort -> ようにしています", "まいにち水を飲むようにしています。"),
            bld("text", "Type in Japanese: 'It was decided that we go to the company' (kaisha e iku koto ni narimashita)", "会社へ行くことになりました", ["会社", "へ", "行く", "ことになりました"], [], ["会社へ行くことになりました"], "会社 + へ + 行く + ことになりました", "会社へ行くことになりました。"),
        ],
        "dialogue": {
            "title": "Tokyo Transfer News",
            "plays": 1,
            "turns": [
                turn("A", "仕事 で 東京 へ 行く ことになりました。", ["仕事", "で", "東京", "へ", "行く", "ことになりました"], "It's been decided I'm going to Tokyo for work."),
                turn("B", "すごい です ね！日本語 が もう 話せる ようになりました か。", ["日本語", "が", "もう", "話せる", "ようになりました", "か"], "Have you become able to speak Japanese yet?"),
                turn("A", "すこし 話せる ようになりました。まいにち 読む ようにしています！", ["すこし", "話せる", "ようになりました", "まいにち", "読む", "ようにしています"], "I have become able to speak a little. I try to read every day!"),
            ],
            "questions": [
                qst("Did Speaker A personally apply to go to Tokyo or was it decided by work?", ["External/company assignment (ことになりました)", "Personal vacation choice", "Not going"], 0, "ことになりました signals external/organizational decision."),
                qst("What daily effort is Speaker A making?", ["Trying to read every day (読むようにしています)", "Sleeping early", "Quitting coffee"], 0, "まいにち 読む ようにしています。"),
            ],
        },
        "checkout": {
            "scenario": "Share an external work update and a personal habit goal.",
            "promptEn": "Say: 'I became able to read Kanji, and I decided to go to Tokyo.'",
            "tokens": ["漢字", "が", "読める", "ようになりました", "東京", "へ", "行く", "ことにしました"],
            "distractors": ["ことになりました", "ようにしています"],
            "accepted": ["漢字が読めるようになりました 東京へ行くことにしました", "漢字が読めるようになりました。東京へ行くことにしました。"],
            "sample": "漢字が読めるようになりました。東京へ行くことにしました。",
            "hint": "読める ようになりました + 行く ことにしました",
        },
    },
    {
        "id": "jp-n3-3", "lang": "jp", "level": "N3", "ord": 25,
        "chapter": "JLPT N3 · Spoken Contractions, Deduction & News",
        "title": "Timing & Aspect (`〜ばかり`, `〜ところ`, `〜ながら`, `〜うちに`)",
        "subtitle": "Nail subtle timing: `'just finished'`, `'right in the middle'`, `'while doing'`, and `'before it changes'`.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("ばかり", "bakari", "just finished (feeling fresh!)", "Plain PAST 〜た + ばかり (e.g. ついたばかり)", "ばかり", "grammar", ["ばかり", "ついたばかり", "食べたばかり"]),
            brk("ところ", "tokoro", "about to / in middle of / just finished", "行くところ / 食べているところ / 食べたところ", "ところ", "grammar"),
            brk("ながら", "nagara", "while doing two things at once", "Stem(drop ます) + ながら (same person!)", "ながら", "grammar", ["ながら", "飲みながら", "食べながら", "見ながら"]),
            brk("うちに", "uchi ni", "while still ~ (before state changes!)", "あつい うちに 飲んでください", "うちに", "grammar"),
            brk("さめます", "samemasu", "cools down / gets cold", "さめない うちに", "さめます", "vocab", ["さめます", "さめない"]),
            brk("つく", "tsuku", "arrive (plain dict.)", "ついた ばかり", "つく", "grammar", ["つく", "ついた"]),
        ],
        "blueprint": {
            "headline": "4 Surgical Timing Nuances Tested Every Single JLPT N3 Exam",
            "bullets": [
                "**`〜た ばかり`** = `'just finished'` subjectively (could be 5 minutes or 2 weeks ago!). **`〜た ところ`** = literal seconds ago.",
                "**`[ます-stem] + ながら`**: SAME person doing TWO simultaneous actions (`コーヒー を 飲みながら、漢字 を 見る` = look at Kanji while drinking coffee).",
                "**`〜うちに`**: Do X `'while condition still lasts before it slips away'` (`あつい うちに 食べてください` = Eat while it's still hot!).",
            ],
            "contrasts": [
                {"left": "さめない うちに", "right": "飲みながら", "note": "Before it cools (window!) vs Simultaneous multi-tasking (while)", "audioText": "さめないうちに。のみながら。"},
                {"left": "いま 食べるところ", "right": "いま 食べたばかり", "note": "About to start vs Just finished", "audioText": "たべるところ。たべたばかり。"},
            ],
        },
        "builds": [
            bld("tiles", "Please drink while it is still hot.", "あついうちに飲んでください", ["あつい", "うちに", "飲んで", "ください"], ["ながら", "ばかり"], ["あついうちに飲んでください", "あつい うちに 飲んでください"], "window before cooling -> うちに", "あつい うちに 飲んでください。", {"うちに": "while still"}),
            bld("tiles", "I just arrived at the station!", "いま駅についたばかりです", ["いま", "駅", "に", "ついたばかり", "です"], ["つく", "ところ"], ["いま駅についたばかりです"], "ついた + ばかり", "いま 駅 に ついたばかり です。", {"ついたばかり": "just arrived"}),
            bld("tiles", "I watch movies while drinking coffee.", "コーヒーを飲みながら、えいがを見ます", ["コーヒー", "を", "飲みながら", "えいが", "を", "見ます"], ["うちに", "食べたばかり"], ["コーヒーを飲みながらえいがを見ます", "コーヒーを飲みながら、えいがを見ます"], "飲み(ます) + ながら", "コーヒー を 飲みながら、えいが を 見ます。", {"飲みながら": "while drinking"}),
            bld("text", "Type in Japanese: 'I am about to eat right now' (taberu tokoro desu)", "いま食べるところです", ["いま", "食べる", "ところ", "です"], [], ["いま食べるところです"], "plain dict. 食べる + ところ", "いま食べるところです。"),
            bld("text", "Type in Japanese: 'Wait: before it cools, let's eat' (samenai uchi ni tabemashou)", "さめないうちにたべましょう", ["さめない", "うちに", "たべましょう"], [], ["さめないうちにたべましょう", "さめない うちに たべましょう"], "さめない + うちに", "さめないうちにたべましょう。"),
        ],
        "dialogue": {
            "title": "Fresh Coffee & Just Arrived",
            "plays": 1,
            "turns": [
                turn("A", "いま 駅 に ついたばかり です。コーヒー は まだ です か。", ["いま", "駅", "に", "ついたばかり", "です"], "I just arrived at the station. Haven't you ordered coffee yet?"),
                turn("B", "いま コーヒー を 飲む ところ です！さめない うちに、パン を 食べながら 話しましょう。", ["いま", "コーヒー", "を", "飲む", "ところ", "です", "さめない", "うちに", "パン", "を", "食べながら"], "I'm just about to drink coffee! Before it cools, let's talk while eating bread."),
            ],
            "questions": [
                qst("What just happened for Speaker A?", ["Just arrived at the station", "Already left", "About to sleep"], 0, "ついたばかり です。"),
                qst("Why does Speaker B say さめないうちに?", ["Before it gets cold", "Even though it's cold", "Only after eating"], 0, "さめない (doesn't cool) + うちに (while still warm)."),
            ],
        },
        "checkout": {
            "scenario": "Combine fresh timing and simultaneous action.",
            "promptEn": "Say: 'I just ate, and now while drinking tea I am reading a book... no: watching a movie.'",
            "tokens": ["いま", "食べたばかり", "です", "おちゃ", "を", "飲みながら", "えいが", "を", "見ています"],
            "distractors": ["うちに", "ところ"],
            "accepted": ["いま食べたばかりです おちゃを飲みながらえいがを見ています", "いま食べたばかりです。おちゃを飲みながらえいがを見ています。"],
            "sample": "いま食べたばかりです。おちゃを飲みながらえいがを見ています。",
            "hint": "食べたばかり です + 飲みながら 見ています",
        },
    },
    {
        "id": "jp-n3-4", "lang": "jp", "level": "N3", "ord": 26,
        "chapter": "JLPT N3 · Spoken Contractions, Deduction & News",
        "title": "Deduction & Inference (`〜はずだ`, `〜わけだ`, `〜らしい`)",
        "subtitle": "Distinguish logical certainty (`はず`), realizing why (`わけ`), and hearsay (`らしい`).",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("はずです", "hazu desu", "should be / expected to be (logical)", "based on schedule/evidence -> はず!", "はずです", "grammar", ["はずです", "はずがありません"]),
            brk("わけです", "wake desu", "no wonder / that's why", "connects cause -> obvious conclusion!", "わけです", "grammar", ["わけです", "わけではありません"]),
            brk("らしいです", "rashii desu", "apparently / I heard that", "rumor / indirect report", "らしいです", "grammar"),
            brk("きょうと", "kyouto", "Kyoto", "きょうと", "きょうと", "vocab"),
            brk("閉まっている", "しまっている (shimatte iru)", "is closed", "みせ は 閉まっている", "しまっている", "vocab", ["閉まっている", "閉まっています"]),
            brk("今日", "きょう (kyou)", "today (Kanji!)", "replaces きょう", "きょう", "kanji"),
            brk("来る", "くる (kuru)", "to come (plain dict.)", "来る はずです (expected to come)", "くる", "grammar", ["来る", "来ます"]),
        ],
        "blueprint": {
            "headline": "Three JLPT N3 Ways to Sound Thoughtful Instead of Guessing",
            "bullets": [
                "**`〜はず です`**: `'It MUST / SHOULD be'` based on logic or schedule (`もうすぐ 来る はずです` = The train should arrive any second). Neg: `〜はずがありません` (`No way!`).",
                "**`〜わけ です`**: `'That explains why!'` (`きょう は にちようび だ から、閉まっている わけです` = No wonder it's closed!). Neg: `〜わけではありません` (`It doesn't mean that...`).",
                "**`〜らしい です`**: `'Apparently / I heard...'` from reliable outside info or news.",
            ],
            "contrasts": [
                {"left": "来る はずです", "right": "来る らしいです", "note": "Logical expectation (はず) vs Heard from someone/news (らしい)", "audioText": "くるはずです。くるらしいです。"},
                {"left": "高い わけです", "right": "高い わけではありません", "note": "No wonder it's pricey vs Not necessarily pricey", "audioText": "たかいです。たかいわけではありません。"},
            ],
        },
        "builds": [
            bld("tiles", "The train should arrive soon.", "もうすぐでんしゃが来るはずです", ["もうすぐ", "でんしゃ", "が", "来る", "はずです"], ["らしいです", "わけです"], ["もうすぐでんしゃが来るはずです", "もうすぐ でんしゃ が 来る はずです"], "logical schedule expectation -> 来る はずです", "もうすぐ でんしゃ が 来る はずです。", {"来る": "くる · come", "はずです": "should / expected to"}),
            bld("tiles", "Apparently Kyoto is quiet today.", "今日、きょうとはしずからしいです", ["今日", "きょうと", "は", "しずか", "らしいです"], ["はずがありません", "わけです"], ["今日きょうとはしずからしいです", "今日、きょうとはしずからしいです"], "hearsay -> らしいです", "今日、きょうと は しずか らしいです。", {"今日": "きょう · today", "らしいです": "apparently"}),
            bld("tiles", "No wonder the shop is closed!", "みせが閉まっているわけです", ["みせ", "が", "閉まっている", "わけです"], ["らしいです", "はずがありません"], ["みせが閉まっているわけです"], "logical explanation -> わけです", "みせ が 閉まっている わけです。", {"閉まっている": "is closed", "わけです": "no wonder"}),
            bld("text", "Type in Japanese: 'There is no way it is expensive!' (takai hazu ga arimasen)", "高いはずがありません", ["高い", "はずがありません"], [], ["高いはずがありません"], "はずがありません = no way", "高いはずがありません。"),
            bld("text", "Type in Japanese: 'It does not mean I don't like it' (suki ja nai wake dewa arimasen -> wait use 食べない!)", "食べないわけではありません", ["食べない", "わけではありません"], [], ["食べないわけではありません"], "わけではありません = it's not that...", "食べないわけではありません。"),
        ],
        "dialogue": {
            "title": "Closed Café Mystery",
            "plays": 1,
            "turns": [
                turn("A", "あ、みせ が 閉まっています ね。今日 は おいしい パン が 食べられます か。", ["みせ", "が", "閉まっています", "今日", "は", "パン", "が", "食べられます"], "Oh, the shop is closed. Can we eat delicious bread today?"),
                turn("B", "今日 は にちようび です から、閉まっている わけです。駅 の カフェ は べんり らしいです よ。", ["今日", "は", "にちようび", "から", "閉まっている", "わけです", "駅", "の", "カフェ", "は", "べんり", "らしいです"], "Today is Sunday, so no wonder it's closed. Apparently the station café is convenient!"),
            ],
            "questions": [
                qst("Why does Speaker B say 閉まっているわけです?", ["Because today is Sunday (explains why it's closed)", "Heard on TV", "Wishes it were closed"], 0, "にちようび + わけです = no wonder it's closed."),
                qst("What did Speaker B hear about the station café?", ["Apparently it's convenient (らしいです)", "It's closed", "It's expensive"], 0, "べんり らしいです。"),
            ],
        },
        "checkout": {
            "scenario": "Deduce why something happened and rule out an impossible claim.",
            "promptEn": "Say: 'Because it's Sunday, the shop is closed (no wonder). No way he went to the office!'",
            "tokens": ["今日", "は", "にちようび", "から", "みせ", "が", "閉まっている", "わけです", "会社", "へ", "行った", "はずがありません"],
            "distractors": ["らしいです", "わけではありません"],
            "accepted": ["今日はにちようびだからみせが閉まっているわけです 会社へ行ったはずがありません", "今日にちようびからみせが閉まっているわけです。会社へ行ったはずがありません。"],
            "sample": "今日はにちようびだからみせが閉まっているわけです。会社へ行ったはずがありません。",
            "hint": "閉まっている わけです + 行った はずがありません",
        },
    },
    {
        "id": "jp-n3-5", "lang": "jp", "level": "N3", "ord": 27,
        "chapter": "JLPT N3 · Spoken Contractions, Deduction & News",
        "title": "Essay & News Framing (`〜について`, `〜によって`, `〜に対して`, `〜のおかげで`)",
        "subtitle": "Read NHK News Web Easy headlines and express topic, agency, contrast, and gratitude.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("について", "ni tsuite", "about / regarding", "日本 について 話します", "について", "grammar"),
            brk("によって", "ni yotte", "depending on / by means of", "人 によって ちがいます", "によって", "grammar"),
            brk("に対して", "にたいして (ni taishite)", "toward / in contrast to", "おきゃくさん に対して", "にたいして", "grammar"),
            brk("のおかげで", "no okage de", "thanks to (good outcome!)", "ともだち の おかげで (like French grâce à!)", "のおかげで", "grammar"),
            brk("のせいで", "no sei de", "because of / due to (negative blame!)", "あめ の せいで (like à cause de!)", "のせいで", "grammar"),
            brk("ニュース", "nyuusu", "news", "Katakana!", "ニュース", "vocab"),
            brk("文化", "ぶんか (bunka)", "culture", "日本 の 文化", "ぶんか", "kanji"),
            brk("ちがいます", "chigaimasu", "differs / is different", "人 によって ちがいます", "ちがいます", "vocab", ["ちがいます", "ちがう"]),
        ],
        "blueprint": {
            "headline": "Japanese Twins of `grâce à` vs `à cause de` + News Glue Words",
            "bullets": [
                "**`[Noun] + のおかげで`** = `'Thanks to...'` (ONLY positive results!). **`[Noun] + のせいで`** = `'Because of / blamed on...'` (ONLY negative setbacks!).",
                "News staples you will see in every NHK Easy article: **`〜について`** (about/concerning), **`〜によって`** (`depending on` OR `by [person/method]`), **`〜に対して`** (`toward [audience]` or `in contrast to`).",
            ],
            "contrasts": [
                {"left": "ともだち の おかげで", "right": "じかん が ない せいで", "note": "Positive gratitude (おかげで) vs Negative blame (せいで)", "audioText": "ともだちのおかげで。"},
                {"left": "文化 について", "right": "人 によって ちがう", "note": "Topic 'about culture' vs variation 'depends on the person'", "audioText": "ぶんかについて。ひとによってちがう。"},
            ],
        },
        "builds": [
            bld("tiles", "I saw news about Japanese culture.", "日本の文化についてニュースを見ました", ["日本", "の", "文化", "について", "ニュース", "を", "見ました"], ["によって", "に対して"], ["日本の文化についてニュースを見ました"], "topic + について = about", "日本 の 文化 について ニュース を 見ました。", {"文化": "ぶんか · culture", "について": "about"}),
            bld("tiles", "It differs depending on the person.", "人によってちがいます", ["人", "によって", "ちがいます"], ["について", "に対して"], ["人によってちがいます", "人 によって ちがいます"], "人 + によって + ちがいます", "人 によって ちがいます。", {"によって": "depending on", "ちがいます": "differs"}),
            bld("tiles", "Thanks to my friend, I came to be able to read Kanji!", "ともだちのおかげで、漢字が読めるようになりました", ["ともだち", "のおかげで", "漢字", "が", "読める", "ようになりました"], ["のせいで", "について"], ["ともだちのおかげで漢字が読めるようになりました", "ともだちのおかげで、漢字が読めるようになりました"], "good outcome -> のおかげで", "ともだちのおかげで、漢字が読めるようになりました。", {"のおかげで": "thanks to"}),
            bld("text", "Type in Japanese: 'Because of the work (negative), I am tired? -> I forgot!'", "仕事のせいで、忘れちゃった", ["仕事", "のせいで", "忘れちゃった"], [], ["仕事のせいで忘れちゃった", "仕事のせいで、忘れちゃった"], "negative cause -> のせいで", "仕事のせいで、忘れちゃった。"),
            bld("text", "Type in Japanese: 'In contrast to yesterday, today is cold' (kinou ni taishite kyou wa samui)", "きのうに対して、今日はさむい", ["きのう", "に対して", "今日", "は", "さむい"], [], ["きのうに対して今日はさむい", "きのうに対して、今日はさむい"], "A に対して B = in contrast to A", "きのうに対して、今日はさむい。"),
        ],
        "dialogue": {
            "title": "Cultural Comparison",
            "plays": 1,
            "turns": [
                turn("A", "ニュース で 日本 の 文化 について 見ました！", ["ニュース", "で", "日本", "の", "文化", "について", "見ました"], "I watched news about Japanese culture!"),
                turn("B", "いい です ね！人 によって も ちがいます ね。ともだち の おかげで おもしろかった です。", ["人", "によって", "ちがいます", "ともだち", "のおかげで", "おもしろかった", "です"], "Nice! It differs depending on the person too. Thanks to my friend it was interesting."),
            ],
            "questions": [
                qst("What was the news about?", ["Tokyo trains", "Japanese culture (文化について)", "Coffee prices"], 1, "日本 の 文化 について。"),
                qst("Why did Speaker B say おかげで?", ["Positive result thanks to friend", "Negative complaint", "Time limit"], 0, "のおかげで = thanks to (positive outcome)."),
            ],
        },
        "checkout": {
            "scenario": "Express an N3 comparison and gratitude.",
            "promptEn": "Say: 'Food differs depending on the person. Thanks to my friend, I ate delicious sushi!'",
            "tokens": ["人", "によって", "ちがいます", "ともだち", "のおかげで", "おいしい", "すし", "を", "食べました"],
            "distractors": ["のせいで", "について"],
            "accepted": ["人によってちがいます ともだちのおかげでおいしいすしを食べました", "人によってちがいます。ともだちのおかげでおいしいすしを食べました。"],
            "sample": "人によってちがいます。ともだちのおかげでおいしいすしを食べました。",
            "hint": "人 によって ちがいます + ともだち のおかげで",
        },
    },
    {
        "id": "jp-n3-6", "lang": "jp", "level": "N3", "ord": 28,
        "chapter": "JLPT N3 · Spoken Contractions, Deduction & News",
        "title": "Workplace Keigo: Respectful (`尊敬語`) vs Humble (`謙譲語`) (N3 Capstone)",
        "subtitle": "Elevate others (`いらっしゃる / 召し上がる`) while lowering your own actions (`伺う / いたす`).",
        "estMin": 9, "ltTracks": [],
        "bricks": [
            brk("いらっしゃいます", "irasshaimasu", "is/goes/comes (respectful for THEIR action!)", "尊敬語 for います・行きます・きます!", "いらっしゃいます", "grammar", ["いらっしゃいます", "いらっしゃいましたか"]),
            brk("召し上がります", "めしあがります (meshiagarimasu)", "eats/drinks (respectful for THEIR action!)", "尊敬語 for 食べます・飲みます!", "めしあがります", "grammar", ["召し上がります", "召し上がりましたか"]),
            brk("ご覧になります", "ごらんになります (goran ni narimasu)", "sees/watches (respectful)", "尊敬語 for 見ます!", "ごらんになります", "grammar"),
            brk("伺います", "うかがいます (ukagaimasu)", "ask / visit (HUMBLE for MY action!)", "謙譲語: I humbly visit/ask you!", "うかがいます", "grammar"),
            brk("いたします", "itashimasu", "do (HUMBLE for MY action!)", "謙譲語 for します!", "いたします", "grammar"),
            brk("まいります", "mairimasu", "go / come (HUMBLE for MY action!)", "謙譲語 for 行きます・きます!", "まいります", "grammar"),
            brk("先生", "せんせい (sensei)", "teacher / doctor (Kanji!)", "replaces せんせい!", "せんせい", "kanji"),
            brk("社長", "しゃちょう (shachou)", "company president", "社長 は いらっしゃいます", "しゃちょう", "kanji"),
        ],
        "blueprint": {
            "headline": "The Golden Direction Rule of Keigo (Never Raise Yourself!)",
            "bullets": [
                "**`尊敬語` (Respectful — UP):** Use ONLY when talking about the **customer, teacher, or boss** (`社長 は いらっしゃいます か` = Is the president here?, `すし を 召し上がります か` = Will you eat sushi?). NEVER use `いらっしゃいます` for yourself!",
                "**`謙譲語` (Humble — DOWN):** Use ONLY for **YOUR OWN** actions toward someone higher (`あした 伺います` = I will humbly visit/ask tomorrow, `すぐ いたします` = I'll do it right away).",
            ],
            "contrasts": [
                {"left": "先生 は いらっしゃいます か", "right": "あした まいります", "note": "Elevating teacher (Respectful) vs Lowering yourself (Humble)", "audioText": "せんせいはいらっしゃいますか。あしたまいります。"},
                {"left": "召し上がります か", "right": "いたします", "note": "Customer eats vs Staff executes", "audioText": "めしあがりますか。いたします。"},
            ],
        },
        "builds": [
            bld("tiles", "Is the company president here?", "社長はいらっしゃいますか", ["社長", "は", "いらっしゃいます", "か"], ["まいります", "いたします"], ["社長はいらっしゃいますか", "社長 は いらっしゃいます か"], "raising the president -> いらっしゃいます", "社長 は いらっしゃいます か？", {"社長": "しゃちょう · president"}),
            bld("tiles", "Will the teacher eat sushi?", "先生はすしを召し上がりますか", ["先生", "は", "すし", "を", "召し上がります", "か"], ["伺います", "ご覧になります"], ["先生はすしを召し上がりますか"], "respectful eat -> 召し上がります", "先生 は すし を 召し上がります か？", {"召し上がります": "eats (respectful)"}),
            bld("tiles", "I will visit/ask the company tomorrow (humble).", "あした会社へ伺います", ["あした", "会社", "へ", "伺います"], ["いらっしゃいます", "召し上がります"], ["あした会社へ伺います"], "MY action toward superior -> 伺います", "あした 会社 へ 伺います。", {"伺います": "うかがいます · humbly visit"}),
            bld("text", "Type in Japanese: 'I will do it right away!' (humble: sugu itashimasu)", "すぐいたします", ["すぐ", "いたします"], [], ["すぐいたします"], "humble do -> いたします", "すぐいたします。"),
            bld("text", "Type in Japanese: 'I will come/go tomorrow' (humble: ashita mairimasu)", "あしたまいります", ["あした", "まいります"], [], ["あしたまいります"], "humble go/come -> まいります", "あしたまいります。"),
        ],
        "dialogue": {
            "title": "Executive Office Reception",
            "plays": 1,
            "turns": [
                turn("あなた", "すみません、社長 は いらっしゃいます か。仕事 で あした 伺います。", ["すみません", "社長", "は", "いらっしゃいます", "か", "仕事", "で", "伺います"], "Excuse me, is the president in? I'll humbly visit tomorrow for work."),
                turn("受付", "はい、いらっしゃいます！こちら を ご覧になります か。おちゃ も 召し上がります か。", ["はい", "いらっしゃいます", "ご覧になります", "か", "おちゃ", "も", "召し上がります", "か"], "Yes! Will you have a look at this, and would you care for tea?"),
            ],
            "questions": [
                qst("Why did the visitor ask 'いらっしゃいますか' about the president?", ["Respectful form for someone else's presence", "Humble form for oneself", "Casual slang"], 0, "尊敬語 elevates the listener/VIP."),
                qst("Why did the visitor say '伺います' for themselves?", ["Humble form lowers one's own visit/question", "Past tense", "Mistake"], 0, "謙譲語 lowers one's own action."),
            ],
        },
        "checkout": {
            "scenario": "JLPT N3 Capstone: use both Respectful AND Humble forms in one interaction.",
            "promptEn": "Say: 'Is the teacher here? I will humbly visit tomorrow, and I'll do it right away!'",
            "tokens": ["先生", "は", "いらっしゃいます", "か", "あした", "まいります", "すぐ", "いたします"],
            "distractors": ["召し上がります", "ご覧になります"],
            "accepted": ["先生はいらっしゃいますか あしたまいります すぐいたします", "先生はいらっしゃいますか。あしたまいります。すぐいたします。"],
            "sample": "先生はいらっしゃいますか。あしたまいります。すぐいたします。",
            "hint": "先生 いらっしゃいますか + まいます / いたします",
        },
    },

    # --- JLPT N2 ---
    {
        "id": "jp-n2-1", "lang": "jp", "level": "N2", "ord": 29,
        "chapter": "JLPT N2 · Written Discourse, Nuance & News",
        "title": "Social Constraints (`〜わけにはいかない`, `〜ざるを得ない`, `〜かねる`)",
        "subtitle": "Express diplomatic refusal, unavoidable duty, and moral impossibility.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("わけにはいきません", "wake ni wa ikimasen", "cannot possibly (socially/morally)", "Dict. verb + わけにはいきません", "わけにはいきません", "grammar", ["わけにはいきません", "わけにはいかない"]),
            brk("ざるを得ません", "zaru wo emasen", "have no choice but to...", "〜ない-stem + ざるを得ない! (する -> せざる)", "ざるを得ません", "grammar", ["ざるを得ません", "ざるを得ない", "行かざるを得ない", "行かざるを得ません", "せざるを得ない"]),
            brk("かねます", "kanemasu", "unable to / politely decline to", "ます-stem + かねます (polite business 'no'!)", "かねます", "grammar", ["かねます", "いたしかねます"]),
            brk("中止", "ちゅうし (chuushi)", "cancellation", "中止 せざるを得ない", "ちゅうし", "kanji", ["中止", "中止する"]),
            brk("約束", "やくそく (yakusoku)", "promise / appointment", "約束 を 忘れる わけにはいかない", "やくそく", "kanji"),
            brk("理由", "りゆう (riyuu)", "reason", "理由 が あります", "りゆう", "kanji"),
        ],
        "blueprint": {
            "headline": "3 Ways N2 Japanese Says 'I Can't / Have No Choice' Without Being Rude",
            "bullets": [
                "**`[Dict.] + わけにはいかない`**: `'Even if physically possible, social duty stops me'` (`約束 だ から、行かない わけにはいかない` = Because it's a promise, I can't NOT go!).",
                "**`[ない-stem] + ざるを得ない`**: `'Forced with no choice but to...'` (Watch **`する -> せざるを得ない`**, `行く -> 行かざるを得ない`).",
                "**`[ます-stem] + かねます`**: Ultra-polite business/service way to say `'Sorry, we cannot accommodate that'` (`いたしかねます`).",
            ],
            "contrasts": [
                {"left": "行かない わけにはいかない", "right": "行かざるを得ない", "note": "Duty forbids skipping (social) vs Forced by circumstance (no choice)", "audioText": "いかないわけにはいかない。"},
                {"left": "できません", "right": "いたしかねます", "note": "Plain inability vs crisp N2 professional refusal", "audioText": "いたしかねます。"},
            ],
        },
        "builds": [
            bld("tiles", "Because there is a promise, I cannot forget it.", "約束がありますから、忘れるわけにはいきません", ["約束", "が", "あります", "から", "忘れる", "わけにはいきません"], ["ざるを得ません", "かねます"], ["約束がありますから忘れるわけにはいきません", "約束がありますから、忘れるわけにはいきません"], "social duty -> わけにはいきません", "約束 が あります から、忘れる わけにはいきません。"),
            bld("tiles", "Due to work, we have no choice but to cancel.", "仕事のせいで、中止せざるを得ない", ["仕事", "のせいで", "中止", "せざるを得ない"], ["わけにはいかない", "いたしかねます"], ["仕事のせいで中止せざるを得ない", "仕事のせいで、中止せざるを得ない"], "negative blame のせいで + せざるを得ない", "仕事 のせいで、中止 せざるを得ない。"),
            bld("tiles", "I'm sorry, we cannot do that (polite business refusal).", "すみません、いたしかねます", ["すみません", "いたしかねます"], ["わけにはいきません", "ざるを得ません"], ["すみませんいたしかねます", "すみません、いたしかねます"], "します -> いたし + かねます", "すみません、いたしかねます。"),
            bld("text", "Type in Japanese: 'Because there is a reason, I have no choice but to go'", "理由がありますから、行かざるを得ません", ["理由", "が", "あります", "から", "行かざるを得ません"], [], ["理由がありますから行かざるを得ません", "理由がありますから、行かざるを得ません"], "理由 + から + 行かざるを得ません", "理由がありますから、行かざるを得ません。"),
            bld("text", "Type in Japanese: 'I cannot go (due to promise/social duty)' (iku wake ni wa ikimasen)", "行くわけにはいきません", ["行く", "わけにはいきません"], [], ["行くわけにはいきません"], "行く + わけにはいきません", "行くわけにはいきません。"),
        ],
        "dialogue": {
            "title": "Schedule Conflict",
            "plays": 1,
            "turns": [
                turn("A", "今日 は 約束 が あります から、行かない わけにはいきません。", ["今日", "は", "約束", "が", "あります", "から", "行かない", "わけにはいきません"], "I have a promise today, so I can't miss it."),
                turn("B", "すみません、いたしかねます。仕事 のせいで、中止 せざるを得ない です。", ["すみません", "いたしかねます", "仕事", "のせいで", "中止", "せざるを得ない", "です"], "Sorry, we cannot accommodate that; due to work we must cancel."),
            ],
            "questions": [
                qst("Why does Speaker A say 行かないわけにはいきません?", ["A promise obligates them to go", "The train is free", "Just arrived"], 0, "約束がありますから + わけにはいきません."),
                qst("What does いたしかねます mean?", ["Politely unable to do / decline", "Excited to attend", "Forgot already"], 0, "humble いたし + かねます = cannot do."),
            ],
        },
        "checkout": {
            "scenario": "Handle an unavoidable change politely at JLPT N2 level.",
            "promptEn": "Say: 'Because there is a promise, I cannot forget it. Sorry, I have no choice but to go.'",
            "tokens": ["約束", "が", "あります", "から", "忘れる", "わけにはいきません", "行かざるを得ません"],
            "distractors": ["いたしかねます", "中止"],
            "accepted": ["約束がありますから忘れるわけにはいきません 行かざるを得ません", "約束がありますから、忘れるわけにはいきません。行かざるを得ません。"],
            "sample": "約束がありますから、忘れるわけにはいきません。行かざるを得ません。",
            "hint": "忘れる わけにはいきません + 行かざるを得ません",
        },
    },
    {
        "id": "jp-n2-2", "lang": "jp", "level": "N2", "ord": 30,
        "chapter": "JLPT N2 · Written Discourse, Nuance & News",
        "title": "Conviction (`〜に違いない`) & Formal Concession (`〜にもかかわらず / 〜ものの`)",
        "subtitle": "Express unshakeable certainty and acknowledge facts even though expectations contradict them.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("に違いない", "にちがいない (ni chigainai)", "must be / no doubt that...", "strong personal conviction!", "にちがいない", "grammar", ["に違いない", "に違いありません"]),
            brk("にもかかわらず", "ni mo kakawarazu", "in spite of / despite (written/formal)", "like French malgré / bien que!", "にもかかわらず", "grammar"),
            brk("ものの", "mono no", "although / granted that... (yet...)", "soft essay concession!", "ものの", "grammar"),
            brk("努力", "どりょく (doryoku)", "effort", "努力 した にもかかわらず", "どりょく", "kanji"),
            brk("成功", "せいこう (seikou)", "success", "成功 する に違いない", "せいこう", "kanji", ["成功", "成功した"]),
            brk("問題", "もんだい (mondai)", "problem / issue", "replaces 問題", "もんだい", "kanji"),
            brk("いる", "iru", "is / exists (plain of います・あります)", "駅 に いる / 経験 が ある", "いる", "grammar", ["いる", "ある", "あった"]),
        ],
        "blueprint": {
            "headline": "N2 Logic Upgrades: Conviction + Formal 'Despite' (`にもかかわらず` / `ものの`)",
            "bullets": [
                "**`〜に違いない`**: Literally `'there is no mistake about it'` — expresses strong conviction (`成功 した に違いない` = They definitely succeeded!).",
                "**`[Noun/Plain] + にもかかわらず`**: Formal N2 `'despite / even though'` (`高い にもかかわらず、人が おおい` = Despite being expensive, there are lots of people).",
                "**`[Plain] + ものの`**: Thoughtful `'although X is true (but still Y...)'` — very common in N2 reading passages (`買った ものの、読んでいない` = Although I bought it, I haven't read it).",
            ],
            "contrasts": [
                {"left": "高い のに", "right": "高い にもかかわらず", "note": "Conversational surprise (のに) vs formal essay/news (にもかかわらず)", "audioText": "たかいのに。たかいにもかかわらず。"},
                {"left": "買った ものの", "right": "高い に違いない", "note": "Concession 'although bought...' vs certainty 'no doubt pricey'", "audioText": "かったものの。たかいにちがいない。"},
            ],
        },
        "builds": [
            bld("tiles", "There is no doubt that it will succeed!", "成功するに違いない", ["成功", "する", "に違いない"], ["にもかかわらず", "ものの"], ["成功するに違いない"], "する + に違いない", "成功 する に違いない。"),
            bld("tiles", "In spite of the problem, we decided to go.", "問題にもかかわらず、行くことにしました", ["問題", "にもかかわらず", "行く", "ことにしました"], ["ものの", "に違いない"], ["問題にもかかわらず行くことにしました", "問題にもかかわらず、行くことにしました"], "noun snaps straight onto にもかかわらず!", "問題 にもかかわらず、行く ことにしました。"),
            bld("tiles", "Although I made an effort, I forgot!", "努力したものの、忘れちゃった", ["努力", "した", "ものの", "忘れちゃった"], ["にもかかわらず", "に違いない"], ["努力したものの忘れちゃった", "努力したものの、忘れちゃった"], "plain past + ものの", "努力 した ものの、忘れちゃった。"),
            bld("text", "Type in Japanese: 'Despite being cold, I went to Tokyo'", "さむいにもかかわらず、東京へ行きました", ["さむい", "にもかかわらず", "東京", "へ", "行きました"], [], ["さむいにもかかわらず東京へ行きました", "さむいにもかかわらず、東京へ行きました"], "adj + にもかかわらず", "さむいにもかかわらず、東京へ行きました。"),
            bld("text", "Type in Japanese: 'No doubt he/she is at the station' (eki ni iru ni chigainai)", "駅にいるに違いない", ["駅", "に", "いる", "に違いない"], [], ["駅にいるに違いない"], "plain いる + に違いない", "駅 に いる に違いない。"),
        ],
        "dialogue": {
            "title": "Evaluating Results",
            "plays": 1,
            "turns": [
                turn("A", "努力 した にもかかわらず、中止 する ことに なりました。", ["努力", "した", "にもかかわらず", "中止", "する", "ことになりました"], "Despite making an effort, it was decided to cancel."),
                turn("B", "でも、成功 する に違いありません！", ["でも", "成功", "する", "に違いありません"], "Even so, there is no doubt you will succeed!"),
            ],
            "questions": [
                qst("What happened despite the effort?", ["It succeeded right away", "It was decided to cancel (中止することになりました)", "Everyone went home"], 1, "努力したにもかかわらず、中止することになりました。"),
                qst("What does Speaker B express with に違いありません?", ["Doubt", "Strong conviction of future success", "Question"], 1, "に違いない = no doubt / definitely."),
            ],
        },
        "checkout": {
            "scenario": "Balance an N2 setback with confidence.",
            "promptEn": "Say: 'Although there was a problem, despite that (the problem), it will no doubt succeed!'",
            "tokens": ["問題", "が", "あった", "ものの", "問題", "にもかかわらず", "成功", "する", "に違いない"],
            "distractors": ["わけにはいかない", "せざるを得ない"],
            "accepted": ["問題があったものの問題にもかかわらず成功するに違いない", "問題があったものの、問題にもかかわらず、成功するに違いない。"],
            "sample": "問題があったものの、問題にもかかわらず、成功するに違いない。",
        },
    },
    {
        "id": "jp-n2-3", "lang": "jp", "level": "N2", "ord": 31,
        "chapter": "JLPT N2 · Written Discourse, Nuance & News",
        "title": "Dual Perspectives (`〜一方で` / `〜反面`) & Two Sides of a Coin",
        "subtitle": "Compare pros and cons neutrally (`On one hand... while on the other hand...`).",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("一方で", "いっぽうで (ippou de)", "on the other hand / while", "compares two independent facts OR two sides", "いっぽうで", "grammar"),
            brk("反面", "はんめん (hanmen)", "while on the flip side...", "positive vs negative flip side of ONE thing!", "はんめん", "grammar"),
            brk("べんり (Kanji: 便利)", "べんり (benri)", "convenient", "replaces べんり!", "べんり", "kanji", ["便利", "便利な"]),
            brk("生活", "せいかつ (seikatsu)", "daily life / living", "東京 の 生活", "せいかつ", "kanji"),
            brk("増える", "ふえる (fueru)", "to increase (intrans.)", "人が 増えている", "ふえる", "vocab", ["増える", "増えている", "増えた"]),
            brk("減る", "へる (heru)", "to decrease (intrans.)", "時間が 減る", "へる", "vocab", ["減る", "減っている", "減った"]),
        ],
        "blueprint": {
            "headline": "`一方で` (Comparing Sides) vs `反面` (Flip Side of the SAME Coin)",
            "bullets": [
                "**`〜一方で`**: Links two contrasting situations or balanced traits (`仕事 が おおい 一方で、時間 が 減っている` = While work increases, free time decreases).",
                "**`〜反面`**: Strictly highlights BOTH a positive AND negative side of the **same subject** (`東京 の 生活 は 便利 な 反面、高い です` = Life in Tokyo is convenient, while on the flip side expensive).",
                "Pair with `増える` (increase) and `減る` (decrease) to handle 50% of N2 graphs and news essays!",
            ],
            "contrasts": [
                {"left": "便利な 反面、高い", "right": "仕事が増える 一方で、時間が減る", "note": "Two sides of ONE thing (反面) vs two trends side by side (一方で)", "audioText": "べんりなはんめん、たかい。"},
                {"left": "増えている", "right": "減っている", "note": "is increasing vs is decreasing (key news pair)", "audioText": "ふえている。へっている。"},
            ],
        },
        "builds": [
            bld("tiles", "Tokyo life is convenient; on the flip side, it's expensive.", "東京の生活は便利な反面、高いです", ["東京", "の", "生活", "は", "便利な", "反面", "高い", "です"], ["一方で", "増える"], ["東京の生活は便利な反面高いです", "東京の生活は便利な反面、高いです"], "pros + cons of same noun -> 反面", "東京 の 生活 は 便利な 反面、高い です。"),
            bld("tiles", "Work is increasing, while on the other hand time is decreasing.", "仕事が増えている一方で、じかんが減っている", ["仕事", "が", "増えている", "一方で", "じかん", "が", "減っている"], ["反面", "増えた"], ["仕事が増えている一方でじかんが減っている", "仕事が増えている一方で、じかんが減っている"], "contrast two parallel trends -> 一方で", "仕事 が 増えている 一方で、じかん が 減っている。"),
            bld("tiles", "Although it increased, costs didn't rise -> Success increased while problems decreased.", "成功が増えた一方で、問題が減った", ["成功", "が", "増えた", "一方で", "問題", "が", "減った"], ["反面", "増えている"], ["成功が増えた一方で問題が減った", "成功が増えた一方で、問題が減った"], "two balanced past trends", "成功 が 増えた 一方で、問題 が 減った。"),
            bld("text", "Type in Japanese: 'Kanji is interesting; on the flip side, it is difficult (Wait use expensive/no time: convenient vs few time? -> It is fun (おもしろい) on flip side takes time -> 高い)'", "東京は おもしろい 反面、高い", ["東京", "は", "おもしろい", "反面", "高い"], [], ["東京はおもしろい反面高い", "東京はおもしろい反面、高い"], "pros + flip side cons -> 反面", "東京はおもしろい反面、高い。"),
            bld("text", "Type in Japanese: 'People in Kyoto are increasing' (kyouto wa hito ga fuete iru)", "きょうとは人が増えている", ["きょうと", "は", "人", "が", "増えている"], [], ["きょうとは人が増えている"], "増えている = is increasing", "きょうとは人が増えている。"),
        ],
        "dialogue": {
            "title": "City vs Quiet Life",
            "plays": 1,
            "turns": [
                turn("A", "東京 の 生活 は 便利 な 反面、高い です ね。", ["東京", "の", "生活", "は", "便利な", "反面", "高い", "です"], "Tokyo life is convenient, though on the flip side expensive."),
                turn("B", "そう です ね。仕事 が 増えている 一方で、じかん が 減っている。", ["仕事", "が", "増えている", "一方で", "じかん", "が", "減っている"], "Yes. Work is increasing, while time is decreasing."),
            ],
            "questions": [
                qst("Why did Speaker A use 反面 for Tokyo life?", ["Describing two opposite aspects (convenience vs cost) of the same life", "Quoting news", "Past regret"], 0, "反面 contrasts pros and cons of one subject."),
                qst("What is happening to free time according to Speaker B?", ["Increasing", "Decreasing (減っている)", "Staying the same"], 1, "じかん が 減っている。"),
            ],
        },
        "checkout": {
            "scenario": "Weigh two sides of a modern trend like a JLPT N2 essay.",
            "promptEn": "Say: 'Tokyo life is convenient; on the flip side, work is increasing while time is decreasing.'",
            "tokens": ["東京", "の", "生活", "は", "便利な", "反面", "仕事", "が", "増えている", "一方で", "じかん", "が", "減っている"],
            "distractors": ["増えた", "減った"],
            "accepted": ["東京の生活は便利な反面仕事が増えている一方でじかんが減っている", "東京の生活は便利な反面、仕事が増えている一方で、じかんが減っている。"],
            "sample": "東京の生活は便利な反面、仕事が増えている一方で、じかんが減っている。",
            "hint": "便利な 反面 + 仕事が増えている 一方で じかんが減っている",
        },
    },
    {
        "id": "jp-n2-4", "lang": "jp", "level": "N2", "ord": 32,
        "chapter": "JLPT N2 · Written Discourse, Nuance & News",
        "title": "Scope, Triggers & Sequence (`〜をはじめ`, `〜を中心に`, `〜をきっかけに`, `〜次第`)",
        "subtitle": "Organize complex reports cleanly around key examples, turning points, and next steps.",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("をはじめ", "wo hajime", "starting with / including (top example)", "東京 をはじめ、日本 の 文化", "をはじめ", "grammar"),
            brk("を中心に", "wo chuushin ni", "centered around / focusing on", "駅 を中心に", "をちゅうしんに", "grammar"),
            brk("をきっかけに", "wo kikkake ni", "triggered by / prompted by (turning point)", "ニュース をきっかけに", "をきっかけに", "grammar"),
            brk("次第", "しだい (shidai)", "as soon as ~ / depends on", "決まり 次第 / あなた 次第", "しだい", "grammar", ["次第", "わかり次第"]),
            brk("決まる", "きまる (kimaru)", "to be decided", "決まり 次第 = as soon as decided", "きまる", "vocab", ["決まる", "決まり"]),
            brk("世界中", "せかいじゅう (sekaijuu)", "all over the world", "世界中 の 人", "せかいじゅう", "kanji"),
        ],
        "blueprint": {
            "headline": "4 N2 Structural Prepositions That Anchor Articles & Reports",
            "bullets": [
                "**`[Top Example] + をはじめ`**: `'Starting with X (as the prime example)...'` (`東京 をはじめ、世界中の 人 が 知っている/来る`).",
                "**`〜を中心に`**: `'Centered around / mainly focused on'` (`駅 を中心に みせ が 増えている`).",
                "**`〜をきっかけに`**: `'Ever since [turning point event]...'` (`日本 へ 行った こと をきっかけに` = prompted by going to Japan...).",
                "**`[ます-stem] + 次第`**: Formal `'AS SOON AS [it's known/decided], I'll act'` (`分かり次第 / 決まり 次第` — business email essential!).",
            ],
            "contrasts": [
                {"left": "駅 を中心に", "right": "東京 をはじめ", "note": "Centered spatially/topically vs Leading representative example", "audioText": "えきをちゅうしんに。とうきょうをはじめ。"},
                {"left": "決まり 次第", "right": "をきっかけに", "note": "As soon as decided (forward) vs Turning point (past trigger)", "audioText": "きまりしだい。をきっかけに。"},
            ],
        },
        "builds": [
            bld("tiles", "Starting with Tokyo, people around the world come to Japan.", "東京をはじめ、世界中の人が日本へきます", ["東京", "をはじめ", "世界中", "の", "人", "が", "日本", "へ", "きます"], ["を中心に", "をきっかけに"], ["東京をはじめ世界中の人が日本へきます", "東京をはじめ、世界中の人が日本へきます"], "prime example -> をはじめ", "東京 をはじめ、世界中 の 人 が 日本 へ きます。", {"をはじめ": "starting with", "世界中": "around the world"}),
            bld("tiles", "Shops are increasing centered around the station.", "駅を中心にみせが増えている", ["駅", "を中心に", "みせ", "が", "増えている"], ["をはじめ", "をきっかけに"], ["駅を中心にみせが増えている"], "hub -> を中心に", "駅 を中心に みせ が 増えている。", {"を中心に": "centered around"}),
            bld("tiles", "Prompted by the news, I started studying Japanese culture.", "ニュースをきっかけに、日本の文化について読むようになりました", ["ニュース", "をきっかけに", "日本", "の", "文化", "について", "読む", "ようになりました"], ["をはじめ", "次第"], ["ニュースをきっかけに日本の文化について読むようになりました", "ニュースをきっかけに、日本の文化について読むようになりました"], "turning point -> をきっかけに", "ニュース をきっかけに、日本 の 文化 について 読む ようになりました。", {"をきっかけに": "prompted by"}),
            bld("text", "Type in Japanese: 'As soon as the time is decided, please call me' (jikan ga kimari shidai denwa shite kudasai)", "じかんが決まり次第、電話してください", ["じかん", "が", "決まり", "次第", "電話してください"], [], ["じかんが決まり次第電話してください", "じかんが決まり次第、電話してください"], "ます-stem 決まり + 次第", "じかんが決まり次第、電話してください。", {"決まり": "きまり · is decided", "次第": "as soon as"}),
            bld("text", "Type in Japanese: 'Starting with Kyoto, Japanese culture is fun' (kyouto wo hajime)", "きょうとをはじめ、日本の文化はおもしろい", ["きょうと", "をはじめ", "日本", "の", "文化", "は", "おもしろい"], [], ["きょうとをはじめ日本の文化はおもしろい", "きょうとをはじめ、日本の文化はおもしろい"], "きょうと + をはじめ", "きょうとをはじめ、日本の文化はおもしろい。"),
        ],
        "dialogue": {
            "title": "Store Launch Briefing",
            "plays": 1,
            "turns": [
                turn("A", "東京 をはじめ、世界中の 人 が すし を 食べます ね。いま、駅 を中心に あたらしい みせ が 増えている。", ["東京", "をはじめ", "世界中", "の", "人", "が", "すし", "を", "食べます", "駅", "を中心に", "あたらしい", "みせ", "が", "増えている"], "Starting with Tokyo, people everywhere eat sushi, and new shops are growing around the station."),
                turn("B", "はい！じかん が 決まり 次第、すぐ 電話してください。", ["はい", "じかん", "が", "決まり", "次第", "すぐ", "電話してください"], "Yes! As soon as the time is decided, please call right away."),
            ],
            "questions": [
                qst("Where are the new shops increasing?", ["Centered around the station (駅を中心に)", "Only at the airport", "Nowhere"], 0, "駅 を中心に あたらしい みせ が 増えている。"),
                qst("When should Speaker A call?", ["As soon as the time is decided (決まり次第)", "Never", "Before Sunday"], 0, "決まり 次第 = as soon as decided."),
            ],
        },
        "checkout": {
            "scenario": "Write a concise business status update.",
            "promptEn": "Say: 'Centered around Tokyo, shops are increasing. As soon as it's decided, I'll call.'",
            "tokens": ["東京", "を中心に", "みせ", "が", "増えている", "決まり", "次第", "電話します"],
            "distractors": ["をはじめ", "をきっかけに"],
            "accepted": ["東京を中心にみせが増えている 決まり次第電話します", "東京を中心にみせが増えている。決まり次第、電話します。"],
            "sample": "東京を中心にみせが増えている。決まり次第、電話します。",
            "hint": "を中心に + 決まり 次第 電話します",
        },
    },
    {
        "id": "jp-n2-5", "lang": "jp", "level": "N2", "ord": 33,
        "chapter": "JLPT N2 · Written Discourse, Nuance & News",
        "title": "Emphasis & Deep Cause (`〜からこそ`, `〜あまり`, `〜ことから`)",
        "subtitle": "Spotlight exact causes (`Precisely because...`, `So much X that...`, `From the fact that...`).",
        "estMin": 8, "ltTracks": [],
        "bricks": [
            brk("からこそ", "kara koso", "precisely because!", "strong emphasis on the true reason", "からこそ", "grammar"),
            brk("あまり", "amari", "so much ~ that (unexpected result!)", "Plain/の + あまり", "あまり", "grammar"),
            brk("ことから", "koto kara", "from the fact that ~ (how a name/idea came)", "〜た ことから", "ことから", "grammar"),
            brk("大切", "たいせつ (taisetsu)", "important / precious", "大切 だ からこそ", "たいせつ", "kanji", ["大切", "大切な"]),
            brk("経験", "けいけん (keiken)", "experience", "日本 の 経験", "けいけん", "kanji"),
            brk("うれしい", "ureshii", "happy / glad", "うれしい あまり", "うれしい", "vocab"),
        ],
        "blueprint": {
            "headline": "Three Ways N2 Explains WHY With Precision",
            "bullets": [
                "**`〜からこそ`**: `'PRECISELY BECAUSE...'` — takes `から` and pins a spotlight on it (`難しい からこそ、おもしろい` = It's interesting *precisely because* it's hard!).",
                "**`〜あまり`**: `'Because of EXTREME emotion/effort, X happened unexpectedly'` (`うれしい あまり、言葉 が でない` / `忙しい あまり、忘れちゃった`).",
                "**`〜ことから`**: `'Judging from / originating from the fact that...'` (very common in cultural origins and news).",
            ],
            "contrasts": [
                {"left": "高い から 買わない", "right": "大切 だ からこそ 買う", "note": "Plain reason vs Emphatic 'precisely because it's precious!'", "audioText": "たいせつだからこそ。"},
                {"left": "仕事 が おおい あまり", "right": "見た ことから", "note": "Excessive state leading to slip-up vs observable evidence/origin", "audioText": "しごとがおおいあまり。"},
            ],
        },
        "builds": [
            bld("tiles", "Precisely because it's precious, it is interesting!", "大切だからこそ、おもしろい", ["大切", "だ", "からこそ", "おもしろい"], ["あまり", "ことから"], ["大切だからこそおもしろい", "大切だからこそ、おもしろい"], "nouns/な-adjs can add だ before からこそ", "大切 だ からこそ、おもしろい。"),
            bld("tiles", "I was so happy that I ate all the sushi!", "うれしいあまり、すしを全部食べちゃった", ["うれしい", "あまり", "すし", "を", "全部", "食べちゃった"], ["からこそ", "ことから"], ["うれしいあまりすしを全部食べちゃった", "うれしいあまり、すしを全部食べちゃった"], "extreme feeling -> あまり", "うれしい あまり、すし を 全部 食べちゃった。"),
            bld("tiles", "From the fact that I have experience in Japan, I decided to go.", "日本の経験があることから、行くことにしました", ["日本", "の", "経験", "が", "ある", "ことから", "行く", "ことにしました"], ["あまり", "からこそ"], ["日本の経験があることから行くことにしました", "日本の経験があることから、行くことにしました"], "origin/reason -> ことから", "日本 の 経験 が ある ことから、行く ことにしました。"),
            bld("text", "Type in Japanese: 'Precisely because I want to speak, I read every day'", "話したいからこそ、まいにち読みます", ["話したい", "からこそ", "まいにち", "読みます"], [], ["話したいからこそまいにち読みます", "話したいからこそ、まいにち読みます"], "want to + からこそ", "話したいからこそ、まいにち読みます。"),
            bld("text", "Type in Japanese: 'Precisely because I have no time, I hurry? -> use: Precisely because it is convenient, people increase'", "便利だからこそ、人が増えている", ["便利", "だ", "からこそ", "人", "が", "増えている"], [], ["便利だからこそ人が増えている", "便利だからこそ、人が増えている", "便利だからこそ人が増えている"], "便利だからこそ!", "便利だからこそ、人が増えている。"),
        ],
        "dialogue": {
            "title": "Why Keep Learning",
            "plays": 1,
            "turns": [
                turn("A", "仕事 で じかん が ない からこそ、まいにち の すこし の 経験 が 大切 だ と思います。", ["仕事", "で", "じかん", "が", "ない", "からこそ", "まいにち", "の", "すこし", "の", "経験", "が", "大切", "だ", "と思います"], "Precisely because we lack time with work, small daily experience is important."),
                turn("B", "はい！漢字 が 読める ようになった ことから、ニュース も うれしい あまり 全部 見ました！", ["漢字", "が", "読める", "ようになった", "ことから", "ニュース", "も", "うれしい", "あまり", "全部", "見ました"], "Yes! From becoming able to read Kanji, I was so glad I watched all the news!"),
            ],
            "questions": [
                qst("Why does Speaker A say small daily experience matters?", ["Precisely because time is scarce (ないからこそ)", "Because work is easy", "No reason"], 0, "じかん が ない からこそ。"),
                qst("What does うれしいあまり describe?", ["Feeling so happy it drove watching all the news", "Sadness", "Time limit"], 0, "あまり = to the point of excess."),
            ],
        },
        "checkout": {
            "scenario": "State a clear thesis explaining motivation with `からこそ`.",
            "promptEn": "Say: 'Precisely because it is an important experience, I decided to go to Japan.'",
            "tokens": ["大切な", "経験", "だ", "からこそ", "日本", "へ", "行く", "ことにしました"],
            "distractors": ["あまり", "ことから"],
            "accepted": ["大切な経験だからこそ日本へ行くことにしました", "大切な経験だからこそ、日本へ行くことにしました。"],
            "sample": "大切な経験だからこそ、日本へ行くことにしました。",
            "hint": "大切な 経験 だ からこそ + 行く ことにしました",
        },
    },
    {
        "id": "jp-n2-6", "lang": "jp", "level": "N2", "ord": 34,
        "chapter": "JLPT N2 · Written Discourse, Nuance & News",
        "title": "Formal Written Style (`である体`) & Editorial Synthesis (JLPT N2 Capstone)",
        "subtitle": "Read and write crisp newspaper editorials and reports (`である`, `と思われる`, `必要がある`).",
        "estMin": 9, "ltTracks": [],
        "bricks": [
            brk("である", "de aru", "is / am / are (formal essay & news style!)", "written/editorial twin of です / だ", "である", "grammar"),
            brk("必要がある", "ひつようがある (hitsuyou ga aru)", "there is a need to / must", "essay version of 〜なければ!", "ひつようがある", "grammar", ["必要がある", "必要があります"]),
            brk("と思われる", "とおもわれる (to omowareru)", "it is thought that (objective passive!)", "impersonal essay opinion", "とおもわれる", "grammar"),
            brk("社会", "しゃかい (shakai)", "society", "日本の社会", "しゃかい", "kanji"),
            brk("意見", "いけん (iken)", "opinion", "私の意見", "いけん", "kanji"),
            brk("これから", "korekara", "from now on / in the future", "これからの社会", "これから", "vocab"),
        ],
        "blueprint": {
            "headline": "Why Newspapers Sound Different From Speech (`である` + Passive Thinking)",
            "bullets": [
                "In newspapers, essays, and N2 reading comprehension, authors switch `です / だ` -> **`である`**, and prefer objective passive **`〜と思われる`** ('it is considered that...') over personal `と思います`.",
                "Instead of casual `しなければならない`, formal texts write **`[Verb] + 必要がある`** ('there is a need to...').",
                "Congrats — finishing this unit completes the entire **Zero-Assumption Stage 0 -> DELF B2 / JLPT N2** ladder!",
            ],
            "contrasts": [
                {"left": "大切 です / だ", "right": "大切 である", "note": "Spoken polite/casual vs Formal newspaper/essay style", "audioText": "たいせつである。"},
                {"left": "行かなければなりません", "right": "行く 必要がある", "note": "Personal obligation vs objective societal need", "audioText": "いくひつようがある。"},
            ],
        },
        "builds": [
            bld("tiles", "Daily life experience is important (formal essay style).", "生活の経験は大切である", ["生活", "の", "経験", "は", "大切", "である"], ["だ", "です"], ["生活の経験は大切である"], "essay copula -> である", "生活 の 経験 は 大切 である。"),
            bld("tiles", "There is a need to read Japanese news.", "日本のニュースを読む必要がある", ["日本", "の", "ニュース", "を", "読む", "必要がある"], ["読める", "ことになりました"], ["日本のニュースを読む必要がある"], "dict. verb + 必要がある", "日本 の ニュース を 読む 必要がある。"),
            bld("tiles", "It is thought that problems will decrease from now on.", "これから問題が減ると思われる", ["これから", "問題", "が", "減る", "と思われる"], ["と思います", "である"], ["これから問題が減ると思われる"], "objective essay voice -> と思われる", "これから 問題 が 減る と思われる。"),
            bld("text", "Type in Japanese: 'In society, opinions differ depending on the person' (essay style: shakai de wa hito ni yotte iken ga chigau)", "社会では人によって意見がちがう", ["社会", "で", "は", "人", "によって", "意見", "が", "ちがう"], [], ["社会では人によって意見がちがう"], "社会 + で + は + 人 によって 意見 が ちがう", "社会では人によって意見がちがう。"),
            bld("text", "Type in Japanese: 'This is a big problem for society' (kore wa shakai no ookii mondai de aru)", "これは社会の大きい問題である", ["これ", "は", "社会", "の", "大きい", "問題", "である"], [], ["これは社会の大きい問題である"], "問題 + である", "これは社会の大きい問題である。"),
        ],
        "dialogue": {
            "title": "N2 Reading Club Synthesis",
            "plays": 1,
            "turns": [
                turn("A", "これから の 社会 に対して、意見 が あります ね。", ["これから", "の", "社会", "に対して", "意見", "が", "あります"], "People have opinions toward future society."),
                turn("B", "東京 をはじめ、仕事 が 増えている 一方で、生活 に 努力 する 必要がある と思われる。", ["東京", "をはじめ", "仕事", "が", "増えている", "一方で", "生活", "に", "努力", "する", "必要がある", "と思われる"], "Starting with Tokyo, while work is increasing, it is thought there is a need to make an effort in life."),
            ],
            "questions": [
                qst("What does 必要がある express in an essay?", ["There is a need to / should", "Already finished", "Impossible"], 0, "dict. verb + 必要がある."),
                qst("Why does an article end with と思われる instead of と思います?", ["Objective, impersonal journalistic stance", "Casual slang", "Respectful Keigo"], 0, "〜と思われる avoids personal 'I think' in essays."),
            ],
        },
        "checkout": {
            "scenario": "JLPT N2 Capstone: compose a clean formal editorial conclusion.",
            "promptEn": "Say (formal style): 'Culture is important. From now on, there is a need to understand... read Japanese news, and society will no doubt succeed!'",
            "tokens": ["文化", "は", "大切", "である", "これから", "日本", "の", "ニュース", "を", "読む", "必要がある", "社会", "は", "成功", "する", "に違いない"],
            "distractors": ["だ", "わけにはいかない"],
            "accepted": ["文化は大切である これから日本のニュースを読む必要がある 社会は成功するに違いない", "文化は大切である。これから日本のニュースを読む必要がある。社会は成功するに違いない。"],
            "sample": "文化は大切である。これから日本のニュースを読む必要がある。社会は成功するに違いない。",
            "hint": "大切 である + 読む 必要がある + 成功 する に違いない",
        },
    },
]
