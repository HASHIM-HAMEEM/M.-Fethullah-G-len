#!/usr/bin/env python3
"""
Build-time book ingestion pipeline for Al-Noor Al-Khalid (النور الخالد).

Converts a .docx or .txt manuscript into a compact, read-only SQLite database
with an FTS5 full-text search index (diacritic- and hamza-normalized Arabic)
bundled directly in app/src/main/assets/databases/book.db.

Usage:
    python3 scripts/build_book_db.py \
        --input "النور الخالد 22-11-2017.docx" \
        --output "app/src/main/assets/databases/book.db"
"""

from __future__ import annotations

import argparse
import os
import re
import sqlite3
import sys
import unicodedata
import zipfile
import xml.etree.ElementTree as ET
from dataclasses import dataclass
from pathlib import Path
from typing import List, Tuple

# Private Use Area characters used by legacy "Darun-Nil" Word font.
# In Latin words (e.g. www.da\uf072alnile.com, Kei\uf074h, \uf074oron\uf074o),
# the publisher's font mapping accidentally replaced ASCII letters (low byte).
LATIN_PUA_FALLBACK = {
    "\uf072": "r",
    "\uf074": "t",
    "\uf075": "u",
    "\uf079": "y",
    "\uf049": "I",
}

ARABIC_PUA_REPLACEMENTS = {
    "\uf072": "ﷺ",                 # صلى الله عليه وسلم
    "\uf074": "رضي الله عنه",      # رضي الله عنه
    "\uf075": "عليه السلام",       # عليه السلام
    "\uf079": "رضي الله عنهم",     # رضي الله عنهم / عنهما
    "\uf049": "ﷻ",                 # جل جلاله
    "\uf025": " ۝ ",               # فاصل الآيات القرآنية
    # Additional AGA/Darun-Nil honorific & Quranic glyphs found in gulenarabic.com corpus
    "\uf024": " ۝ ",               # فاصل الآيات القرآنية
    "\uf023": " ۝ ",               # فاصل الآيات القرآنية
    "\uf0a0": " ۝ ",               # فاصل الآيات القرآنية
    "\uf0a8": "﴿",                 # قوس بداية الآية القرآنية
    "\uf0a7": "﴾",                 # قوس نهاية الآية القرآنية
    "\uf09b": "ﷺ",                 # صلى الله عليه وسلم
    "\uf055": "ﷻ",                 # جل جلاله / عز وجل
    "\uf059": "ﷻ",                 # جل جلاله / عز وجل
    "\uf09f": "ﷻ",                 # جل جلاله
    "\uf095": "ﷻ",                 # جل جلاله
    "\uf096": "ﷻ",                 # جل جلاله
    "\uf09d": "عليه السلام",       # عليه السلام
    "\uf08a": "عليهما السلام",     # عليهما السلام
    "\uf08b": "عليهم السلام",      # عليهم السلام
    "\uf09c": "رضي الله عنه",      # رضي الله عنه
    "\uf085": "رضي الله عنها",     # رضي الله عنها
    "\uf083": "رضي الله عنهما",    # رضي الله عنهما
    "\uf084": "رضي الله عنهم",     # رضي الله عنهم
    "\uf089": "رحمه الله",         # رحمه الله
    "\uf081": "رحمه الله",         # رحمه الله
    "\uf088": "رحمهم الله",        # رحمهم الله
}

# Arabic diacritics & tatweel for FTS5 search normalization (must stay 1:1 with Kotlin ArabicNormalizer)
ARABIC_DIACRITICS_RE = re.compile(
    r"[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06DC\u06DF-\u06E4\u06E7\u06E8\u06EA-\u06ED\u0640]"
)
MULTI_SPACE_RE = re.compile(r"[ \t\u00A0]+")

# Subheading patterns inside chapters
SUBHEADING_RE = re.compile(
    r"^(?:[أابجدهـوزحطيكلمنسعفقصرتثخذضظغ][\u0640]*\s*[-–\.\)]\s+|"
    r"(?:أولاً|ثانياً|ثالثاً|رابعاً|خامساً|سادساً|سابعاً|ثامناً|تاسعاً|عاشراً)\s*[:\-]|"
    r"\d+\s*[\)\.]\s+)"
)


@dataclass
class PartSpec:
    id: int
    label: str
    title: str


@dataclass
class ChapterSpec:
    id: int
    part_id: int
    title: str
    paragraphs: List[Tuple[str, str]]  # (block_type, text)


def normalize_arabic_search(text: str) -> str:
    """Normalize Arabic text so searches match regardless of harakat, hamzas, or teh marbuta."""
    # Expand common ligatures for searchability
    s = (
        text.replace("ﷺ", " صلى الله عليه وسلم ")
        .replace("ﷻ", " جل جلاله ")
        .replace("اللّٰه", "الله")
    )
    s = re.sub(r"(?<![\u0621-\u064A])لله", "الله", s)
    s = ARABIC_DIACRITICS_RE.sub("", s)
    trans = str.maketrans({
        "أ": "ا",
        "إ": "ا",
        "آ": "ا",
        "ٱ": "ا",
        "ة": "ه",
        "ى": "ي",
        "ؤ": "و",
        "ئ": "ي",
        "ك": "ك",
        "ـ": "",
    })
    s = s.translate(trans)
    # Strip punctuation except Arabic/Latin letters and digits
    s = re.sub(r"[^\w\s\u0600-\u06FF]", " ", s)
    s = MULTI_SPACE_RE.sub(" ", s).strip().lower()
    return s


def fix_pua_and_clean(raw: str) -> str:
    """Fix Darun-Nil PUA ligatures (preserving accidental Latin hits) and clean artifacts."""
    chars = list(raw)
    n = len(chars)
    out: List[str] = []

    def is_latin_char(ch: str) -> bool:
        return ("A" <= ch <= "Z") or ("a" <= ch <= "z")

    for i, ch in enumerate(chars):
        if ch in ARABIC_PUA_REPLACEMENTS:
            prev_ch = chars[i - 1] if i > 0 else ""
            next_ch = chars[i + 1] if i + 1 < n else ""
            if (is_latin_char(prev_ch) or is_latin_char(next_ch)) and ch in LATIN_PUA_FALLBACK:
                out.append(LATIN_PUA_FALLBACK[ch])
            else:
                out.append(ARABIC_PUA_REPLACEMENTS[ch])
        else:
            out.append(ch)

    text = "".join(out)
    # Fix publisher typo in Part 3 title: "لا مثيل لرسول اللّٰه e"
    text = text.replace("لرسول اللّٰه e", "لرسول الله ﷺ").replace("لرسول الله e", "لرسول الله ﷺ")
    # Fix subtle publisher typo in colophon ("DADALNİLE" -> "DAR AL-NILE" kept faithful, fix double spaces)
    # Remove stray empty footnote parentheses left from Word export: "()" or " () "
    text = re.sub(r"\s*\(\s*\)\s*", " ", text)
    # Normalize "اللّٰه" (dagger alif) -> standard "الله" for cleaner Android font rendering
    text = text.replace("اللّٰه", "الله").replace("لِلّٰهِ", "لِلَّهِ").replace("بِاللّٰهِ", "بِاللهِ")
    # Remove zero-width / stray control chars except standard spaces
    text = text.replace("\ufeff", "").replace("\u200b", "")
    # Tidy spacing before Arabic/Latin punctuation
    text = MULTI_SPACE_RE.sub(" ", text).strip()
    text = re.sub(r"\s+([،؛؟:\.!])", r"\1", text)
    return text


def extract_paragraphs_from_docx(docx_path: Path) -> List[str]:
    with zipfile.ZipFile(docx_path) as zf:
        root = ET.fromstring(zf.read("word/document.xml"))
    ns = {"w": "http://schemas.openxmlformats.org/wordprocessingml/2006/main"}
    body = root.find("w:body", ns)
    if body is None:
        raise ValueError("Invalid docx: missing w:body")
    paras: List[str] = []
    for child in body:
        if child.tag.endswith("}p"):
            raw = "".join(t.text or "" for t in child.findall(".//w:t", ns)).strip()
            if raw:
                cleaned = fix_pua_and_clean(raw)
                if cleaned:
                    paras.append(cleaned)
    return paras


def extract_paragraphs_from_txt(txt_path: Path) -> List[str]:
    content = txt_path.read_text(encoding="utf-8")
    paras: List[str] = []
    for line in content.splitlines():
        cleaned = fix_pua_and_clean(line.strip())
        if cleaned:
            paras.append(cleaned)
    return paras


def classify_block(text: str, index_in_chapter: int, total_in_chapter: int) -> str:
    """Classify paragraph into semantic editorial block types."""
    stripped = text.strip()
    if stripped in ("* * *", "***", "---", "•••"):
        return "divider"

    # Pure Quranic verse block (starts with ﴿ or mostly inside ﴿...﴾)
    if stripped.startswith("﴿") and "﴾" in stripped and len(stripped) < 900:
        return "quran"

    # Signature lines at the end of prefaces
    if index_in_chapter >= total_in_chapter - 4 and len(stripped) <= 48 and not stripped.endswith("."):
        if any(
            k in stripped
            for k in ("الدكتور", "أورخان", "اورخان", "القاهرة", "القـاهـرة", "إسطنبول", "1424هـ", "1418هـ", "2003", "تم كتاب")
        ):
            return "signature"

    # Subheadings inside chapters (short, structured, not ending with a full stop)
    if len(stripped) <= 95 and not stripped.endswith(".") and not stripped.endswith("»") and not stripped.startswith("«"):
        if SUBHEADING_RE.match(stripped):
            # Exclude numbered full-sentence items like "1. يجب ألا تكون..."
            if len(stripped) <= 75 and "،" not in stripped:
                return "subheading"
        elif (
            len(stripped) <= 60
            and not stripped.endswith(":")
            and not stripped.endswith("؟")
            and "،" not in stripped
            and ".." not in stripped
            and not re.match(r"^(يقول|يروي|روى|جاء|ينقل|وعن|عن|قال)", stripped)
            and stripped.count(" ") <= 8
            and not stripped.startswith("(")
        ):
            # Standalone short title lines like "الصدق عند رسولنا ﷺ", "الأمانة عند رسولنا ﷺ"
            if any(
                w in stripped
                for w in (
                    "عند رسولنا",
                    "الخلاصة",
                    "تمهيد",
                    "خاتمة",
                    "الفصل",
                    "الباب",
                    "تعريف",
                    "أهمية",
                    "مكانة",
                    "أهداف",
                    "نتائج",
                    "صفات",
                    "شروط",
                )
            ):
                return "subheading"

    return "body"


def segment_al_noor_book(paras: List[str]) -> Tuple[dict, List[PartSpec], List[ChapterSpec]]:
    """
    Segment the manuscript into clean Parts and Chapters.
    Works specifically and deterministically for 'النور الخالد' while also falling back
    gracefully for arbitrary Arabic/English .txt/.docx manuscripts.
    """
    meta = {
        "title": "النور الخالد",
        "subtitle": "محمد ﷺ مفخرة الإنسانية",
        "author": "محمد فتح الله كولن",
        "translator": "أورخان محمد علي",
        "publisher": "دار النيل للطباعة والنشر",
        "edition": "الطبعة الأولى — 1427هـ / 2006م",
        "original_title": "Sonsuz Nur",
        "language": "ar",
    }

    parts: List[PartSpec] = []
    chapters: List[ChapterSpec] = []

    def add_part(label: str, title: str) -> int:
        pid = len(parts) + 1
        parts.append(PartSpec(id=pid, label=label, title=title))
        return pid

    def start_chapter(part_id: int, title: str) -> ChapterSpec:
        ch = ChapterSpec(id=len(chapters) + 1, part_id=part_id, title=title, paragraphs=[])
        chapters.append(ch)
        return ch

    # Detect whether this is the Al-Noor manuscript (has القسم الأول .. القسم الخامس + ملحق)
    has_qism = any(p == "القسم الأول" for p in paras)

    if not has_qism:
        # Generic fallback for any other .txt / .docx book
        pid = add_part("الكتاب", meta["title"])
        current = start_chapter(pid, "الفصل الأول")
        for p in paras:
            if len(p) <= 80 and re.match(r"^(الفصل|الباب|Chapter|Part)\b", p, re.IGNORECASE):
                if current.paragraphs:
                    current = start_chapter(pid, p)
                else:
                    current.title = p
            else:
                current.paragraphs.append(("body", p))
        return meta, parts, chapters

    # Structured parser for النور الخالد
    p_intro = add_part("المقدمات", "التقديم والمقدمات")
    current_part_id = p_intro
    current_chapter: ChapterSpec | None = None

    i = 0
    n = len(paras)

    # Skip initial publisher front-matter up to "بين يدي سيرة المصطفى ﷺ" (index ~24)
    # and store a clean colophon chapter or start directly with prefaces?
    # Let's keep a neat "بطاقة الكتاب" section only if user wants it, OR start cleanly at "بين يدي سيرة المصطفى ﷺ"
    # so Chapter 1 is immediately inspiring literary reading (and colophon info lives in Book Info / About!).
    while i < n and not paras[i].startswith("بين يدي سيرة المصطفى"):
        i += 1

    while i < n:
        p = paras[i]

        # 1. Major Part headers: القسم الأول..الخامس or ملحق
        if p in ("القسم الأول", "القسم الثاني", "القسم الثالث", "القسم الرابع", "القسم الخامس"):
            label = p
            title_lines = []
            i += 1
            # Gather 1-2 subtitle lines immediately following "القسم ..." until الباب/الفصل/تمهيد
            while i < n and len(paras[i]) <= 55 and not re.match(r"^(الباب|الفصل|تمهيد)\b", paras[i]):
                title_lines.append(paras[i])
                i += 1
            part_title = " ".join(title_lines) if title_lines else label
            current_part_id = add_part(label, part_title)
            current_chapter = None
            continue

        if p == "ملحق":
            label = "الملحق"
            title_lines = []
            i += 1
            while i < n and len(paras[i]) <= 55 and paras[i] != "المقدمة":
                title_lines.append(paras[i])
                i += 1
            part_title = " ".join(title_lines) if title_lines else "السنة النبوية تقييدها ومكانتها"
            current_part_id = add_part(label, part_title)
            current_chapter = None
            continue

        # 2. References section at the end
        if p == "المصادر" and i > n - 120:
            current_part_id = add_part("المراجع", "المصادر والمراجع")
            current_chapter = start_chapter(current_part_id, "المصادر والمراجع")
            i += 1
            continue

        # 3. Preface / Chapter boundaries
        if (
            p.startswith("بين يدي سيرة المصطفى")
            or p in ("مقدمة المترجم", "مقدمة المؤلف", "المقدمة", "المدخل", "تمهيد")
            or (len(p) <= 105 and re.match(r"^(الباب|الفصل)\s+", p))
        ):
            # Special case: "الباب الثالث: صفات الأنبياء ومكانتها من سيد الأصفياء" immediately precedes "الفصل الأول: الصدق"
            if (
                p.startswith("الباب الثالث: صفات الأنبياء")
                and i + 1 < n
                and paras[i + 1].startswith("الفصل الأول:")
            ):
                # Create a dedicated sub-part label or prefix chapter title cleanly
                current_part_id = add_part("الباب الثالث", "صفات الأنبياء ومكانتها من سيد الأصفياء")
                i += 1
                continue

            chapter_title = p
            if chapter_title == "تمهيد":
                chapter_title = "تمهيد: مبادئ القيادة الناجحة"
            elif chapter_title == "المقدمة":
                chapter_title = "مقدمة: علم الحديث ومكانة السنة"
            elif chapter_title == "المدخل":
                chapter_title = "المدخل: نور السنة النبوية"

            current_chapter = start_chapter(current_part_id, chapter_title)
            i += 1
            continue

        # 4. Regular paragraph inside current chapter
        if current_chapter is None:
            current_chapter = start_chapter(current_part_id, parts[-1].title)
        current_chapter.paragraphs.append(("body", p))
        i += 1

    # Post-classify semantic block types inside each chapter
    for ch in chapters:
        total = len(ch.paragraphs)
        classified: List[Tuple[str, str]] = []
        for idx, (_, txt) in enumerate(ch.paragraphs):
            btype = classify_block(txt, idx, total)
            classified.append((btype, txt))
        ch.paragraphs = classified

    return meta, parts, chapters


def build_sqlite_db(
    meta: dict, parts: List[PartSpec], chapters: List[ChapterSpec], output_path: Path
) -> None:
    output_path.parent.mkdir(parents=True, exist_ok=True)
    if output_path.exists():
        output_path.unlink()

    conn = sqlite3.connect(str(output_path))
    cur = conn.cursor()

    cur.executescript(
        """
        PRAGMA page_size = 4096;
        PRAGMA journal_mode = DELETE;
        PRAGMA encoding = 'UTF-8';

        CREATE TABLE book_meta (
            key TEXT PRIMARY KEY NOT NULL,
            value TEXT NOT NULL
        );

        CREATE TABLE parts (
            id INTEGER PRIMARY KEY NOT NULL,
            sort_order INTEGER NOT NULL,
            label TEXT NOT NULL,
            title TEXT NOT NULL
        );

        CREATE TABLE chapters (
            id INTEGER PRIMARY KEY NOT NULL,
            part_id INTEGER NOT NULL REFERENCES parts(id),
            sort_order INTEGER NOT NULL,
            title TEXT NOT NULL,
            word_count INTEGER NOT NULL,
            reading_minutes INTEGER NOT NULL,
            paragraph_count INTEGER NOT NULL,
            first_paragraph_id INTEGER NOT NULL
        );

        CREATE TABLE paragraphs (
            id INTEGER PRIMARY KEY NOT NULL,
            chapter_id INTEGER NOT NULL REFERENCES chapters(id),
            order_in_chapter INTEGER NOT NULL,
            block_type TEXT NOT NULL,
            text TEXT NOT NULL,
            search_text TEXT NOT NULL,
            word_count INTEGER NOT NULL
        );

        CREATE INDEX idx_chapters_part ON chapters(part_id, sort_order);
        CREATE INDEX idx_paragraphs_chapter ON paragraphs(chapter_id, order_in_chapter);

        CREATE VIRTUAL TABLE paragraphs_fts USING fts5(
            search_text,
            content='paragraphs',
            content_rowid='id',
            tokenize='unicode61 remove_diacritics 2'
        );
        """
    )

    for part in parts:
        cur.execute(
            "INSERT INTO parts (id, sort_order, label, title) VALUES (?, ?, ?, ?)",
            (part.id, part.id, part.label, part.title),
        )

    para_id = 0
    total_words = 0
    total_paragraphs = 0
    WORDS_PER_MINUTE = 190  # Comfortable reflective Arabic literary reading pace

    for ch in chapters:
        first_pid = para_id + 1
        ch_words = 0
        for order_idx, (btype, txt) in enumerate(ch.paragraphs):
            para_id += 1
            wc = len(txt.split())
            ch_words += wc
            search_txt = normalize_arabic_search(txt)
            cur.execute(
                """
                INSERT INTO paragraphs (id, chapter_id, order_in_chapter, block_type, text, search_text, word_count)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                (para_id, ch.id, order_idx, btype, txt, search_txt, wc),
            )
        reading_mins = max(1, round(ch_words / WORDS_PER_MINUTE))
        total_words += ch_words
        total_paragraphs += len(ch.paragraphs)
        cur.execute(
            """
            INSERT INTO chapters (id, part_id, sort_order, title, word_count, reading_minutes, paragraph_count, first_paragraph_id)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """,
            (ch.id, ch.part_id, ch.id, ch.title, ch_words, reading_mins, len(ch.paragraphs), first_pid),
        )

    # Populate FTS5 index from content table
    cur.execute("INSERT INTO paragraphs_fts(paragraphs_fts) VALUES('rebuild');")

    # Store metadata
    meta["total_words"] = str(total_words)
    meta["total_chapters"] = str(len(chapters))
    meta["total_parts"] = str(len(parts))
    meta["total_paragraphs"] = str(total_paragraphs)
    meta["total_reading_minutes"] = str(max(1, round(total_words / WORDS_PER_MINUTE)))
    meta["schema_version"] = "1"

    for k, v in meta.items():
        cur.execute("INSERT INTO book_meta (key, value) VALUES (?, ?)", (k, v))

    conn.commit()
    cur.execute("INSERT INTO paragraphs_fts(paragraphs_fts) VALUES('optimize');")
    conn.commit()
    cur.execute("ANALYZE;")
    cur.execute("VACUUM;")
    conn.close()


def verify_db(db_path: Path) -> None:
    conn = sqlite3.connect(str(db_path))
    cur = conn.cursor()
    meta = dict(cur.execute("SELECT key, value FROM book_meta").fetchall())
    pua_left = cur.execute(
        "SELECT COUNT(*) FROM paragraphs WHERE text GLOB '*[\ue000-\uf8ff]*'"
    ).fetchone()[0]
    block_counts = cur.execute(
        "SELECT block_type, COUNT(*) FROM paragraphs GROUP BY block_type"
    ).fetchall()

    # Test FTS5 search speed & accuracy (unvocalized query)
    import time
    t0 = time.perf_counter()
    q = normalize_arabic_search("النور الخالد")
    fts_hits = cur.execute(
        """
        SELECT p.id, c.title, substr(p.text, 1, 70)
        FROM paragraphs_fts f
        JOIN paragraphs p ON p.id = f.rowid
        JOIN chapters c ON c.id = p.chapter_id
        WHERE paragraphs_fts MATCH ?
        LIMIT 5
        """,
        (q,),
    ).fetchall()
    dt_ms = (time.perf_counter() - t0) * 1000

    size_mb = db_path.stat().st_size / (1024 * 1024)
    print(f"✅ Built {db_path} ({size_mb:.2f} MB)")
    print(f"   Book: {meta['title']} — {meta['author']}")
    print(f"   Parts: {meta['total_parts']} | Chapters: {meta['total_chapters']} | Paragraphs: {meta['total_paragraphs']} | Words: {meta['total_words']}")
    print(f"   Block types: {dict(block_counts)}")
    print(f"   Remaining PUA glyphs: {pua_left}")
    print(f"   FTS5 test ('النور الخالد'): {len(fts_hits)} hits in {dt_ms:.2f} ms")
    print("\n   Parts & Chapters:")
    for pid, plabel, ptitle in cur.execute("SELECT id, label, title FROM parts ORDER BY sort_order").fetchall():
        print(f"   [{pid}] {plabel}: {ptitle}")
        for cid, ctitle, mins, pc in cur.execute(
            "SELECT id, title, reading_minutes, paragraph_count FROM chapters WHERE part_id=? ORDER BY sort_order",
            (pid,),
        ).fetchall():
            print(f"       ({cid:2d}) {ctitle} — {mins} د ({pc} فقرة)")
    conn.close()


def main() -> None:
    parser = argparse.ArgumentParser(description="Build offline SQLite FTS5 book database.")
    parser.add_argument("--input", required=True, help="Path to .docx or .txt manuscript")
    parser.add_argument("--output", required=True, help="Path to output SQLite book.db")
    args = parser.parse_args()

    in_path = Path(args.input)
    out_path = Path(args.output)
    if not in_path.exists():
        print(f"Error: Input file not found: {in_path}", file=sys.stderr)
        sys.exit(1)

    if in_path.suffix.lower() == ".docx":
        paras = extract_paragraphs_from_docx(in_path)
    else:
        paras = extract_paragraphs_from_txt(in_path)

    meta, parts, chapters = segment_al_noor_book(paras)
    build_sqlite_db(meta, parts, chapters, out_path)
    verify_db(out_path)


if __name__ == "__main__":
    main()
