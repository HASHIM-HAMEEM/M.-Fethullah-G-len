#!/usr/bin/env python3
"""
Universal multi-book offline library database builder for M. Fethullah Gülen's Arabic works.

Reads books/manifest.json and ingests every book whose .docx or .txt manuscript is present
(either explicitly specified via `source_file` or auto-discovered as books/<slug>.docx or
books/<slug>.txt). Outputs a compact, read-only SQLite + FTS5 database bundled in
app/src/main/assets/databases/book.db.

Usage:
    python3 scripts/build_library_db.py
"""

from __future__ import annotations

import argparse
import json
import re
import sqlite3
import sys
import time
from dataclasses import dataclass
from pathlib import Path
from typing import List, Optional, Tuple

# Reuse proven Darun-Nil PUA cleaning, Arabic normalizer, and Al-Noor segmenter
SCRIPT_DIR = Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPT_DIR))
from build_book_db import (  # noqa: E402
    ChapterSpec,
    PartSpec,
    classify_block,
    extract_paragraphs_from_docx,
    extract_paragraphs_from_txt,
    normalize_arabic_search,
    segment_al_noor_book,
)

GENERIC_PART_RE = re.compile(
    r"^(?:القسم|الجزء|الباب|المبحث)\s+(?:الأول|الثاني|الثالث|الرابع|الخامس|السادس|السابع|الثامن|التاسع|العاشر|\d+)"
)
GENERIC_CHAPTER_RE = re.compile(
    r"^(?:الفصل|المقال|الدرس|مقدمة|تقديم|تمهيد|خاتمة|Chapter|Part|Section)\b",
    re.IGNORECASE,
)


@dataclass
class IngestedBook:
    book_cfg: dict
    is_available: bool
    parts: List[PartSpec]
    chapters: List[ChapterSpec]


def segment_generic_book(book_cfg: dict, paras: List[str]) -> Tuple[List[PartSpec], List[ChapterSpec]]:
    """
    Clean general-purpose Arabic/English segmenter for any new .docx or .txt book.
    Detects multi-part books (القسم/الجزء/الباب) and chapter boundaries (الفصل/المقال/تقديم/خاتمة),
    or groups long flat texts into readable chapters automatically.
    """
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

    default_part_id = add_part("الكتاب", book_cfg["title_ar"])
    current_part_id = default_part_id
    current_chapter: Optional[ChapterSpec] = None

    for p in paras:
        if len(p) <= 90 and GENERIC_PART_RE.match(p):
            # If the default part is still empty, rename it instead of leaving an empty part
            if len(parts) == 1 and not chapters:
                parts[0] = PartSpec(id=1, label=p.split(":")[0].strip()[:24], title=p)
                current_part_id = 1
            else:
                current_part_id = add_part(p.split(":")[0].strip()[:24], p)
            current_chapter = None
            continue

        if len(p) <= 105 and GENERIC_CHAPTER_RE.match(p) and not p.endswith("."):
            current_chapter = start_chapter(current_part_id, p)
            continue

        if current_chapter is None:
            current_chapter = start_chapter(current_part_id, parts[current_part_id - 1].title)
        current_chapter.paragraphs.append(("body", p))

    # Drop any empty chapters or parts
    chapters = [ch for ch in chapters if ch.paragraphs]
    if not chapters and paras:
        ch = ChapterSpec(id=1, part_id=1, title=book_cfg["title_ar"], paragraphs=[("body", p) for p in paras])
        chapters = [ch]

    used_part_ids = {ch.part_id for ch in chapters}
    parts = [pt for pt in parts if pt.id in used_part_ids]

    # Classify semantic block types (Quran verses, subheadings, dividers, signatures)
    for ch in chapters:
        total = len(ch.paragraphs)
        ch.paragraphs = [
            (classify_block(txt, idx, total), txt)
            for idx, (_, txt) in enumerate(ch.paragraphs)
        ]

    return parts, chapters


def segment_api_json_book(book_cfg: dict, json_path: Path) -> Tuple[List[PartSpec], List[ChapterSpec]]:
    """
    Ingest a verified gulenarabic.com WP REST API JSON manuscript into PartSpec & ChapterSpec,
    preserving author part structure and classifying semantic paragraph blocks (Quran verses,
    subheadings, dividers, signatures).
    """
    data = json.loads(json_path.read_text(encoding="utf-8"))
    raw_chapters = data.get("chapters", [])
    parts: List[PartSpec] = []
    chapters: List[ChapterSpec] = []

    part_lookup: dict[str, int] = {}

    def get_or_create_part(part_title: str) -> int:
        clean_title = (part_title or "").strip()
        if not clean_title:
            clean_title = book_cfg["title_ar"]
        if clean_title in part_lookup:
            return part_lookup[clean_title]
        pid = len(parts) + 1
        label = clean_title.split(":")[0].strip()[:26] if clean_title != book_cfg["title_ar"] else "الكتاب"
        parts.append(PartSpec(id=pid, label=label, title=clean_title))
        part_lookup[clean_title] = pid
        return pid

    for ch in raw_chapters:
        raw_paras = [p.strip() for p in ch.get("paragraphs", []) if p and p.strip()]
        if not raw_paras:
            continue
        pid = get_or_create_part(ch.get("part", ""))
        total = len(raw_paras)
        typed_paras = [(classify_block(txt, idx, total), txt) for idx, txt in enumerate(raw_paras)]
        ch_title = (ch.get("title") or "").strip() or f"الفصل {len(chapters) + 1}"
        chapters.append(
            ChapterSpec(
                id=len(chapters) + 1,
                part_id=pid,
                title=ch_title,
                paragraphs=typed_paras,
            )
        )

    return parts, chapters


def resolve_source_file(manifest_dir: Path, book_cfg: dict) -> Optional[Path]:
    explicit = book_cfg.get("source_file")
    if explicit:
        candidate = (manifest_dir / explicit).resolve()
        if candidate.exists():
            return candidate

    slug = book_cfg["slug"]
    api_json = (manifest_dir / "api_books" / f"{slug}.json").resolve()
    if api_json.exists():
        return api_json

    for ext in (".docx", ".txt"):
        auto = (manifest_dir / f"{slug}{ext}").resolve()
        if auto.exists():
            return auto
    return None


def ingest_book(manifest_dir: Path, book_cfg: dict) -> IngestedBook:
    source_path = resolve_source_file(manifest_dir, book_cfg)
    if source_path is None:
        return IngestedBook(book_cfg=book_cfg, is_available=False, parts=[], chapters=[])

    print(f"  Ingesting [{book_cfg['id']:02d}] {book_cfg['title_ar']} <- {source_path.name}")
    if source_path.suffix.lower() == ".json":
        parts, chapters = segment_api_json_book(book_cfg, source_path)
        if not chapters:
            return IngestedBook(book_cfg=book_cfg, is_available=False, parts=[], chapters=[])
        return IngestedBook(book_cfg=book_cfg, is_available=True, parts=parts, chapters=chapters)

    if source_path.suffix.lower() == ".docx":
        paras = extract_paragraphs_from_docx(source_path)
    else:
        paras = extract_paragraphs_from_txt(source_path)

    if book_cfg["slug"] == "al_noor_al_khalid":
        _, parts, chapters = segment_al_noor_book(paras)
    else:
        parts, chapters = segment_generic_book(book_cfg, paras)

    return IngestedBook(book_cfg=book_cfg, is_available=True, parts=parts, chapters=chapters)


def build_library_sqlite(manifest: dict, ingested_books: List[IngestedBook], output_path: Path) -> None:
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

        CREATE TABLE library_meta (
            key TEXT PRIMARY KEY NOT NULL,
            value TEXT NOT NULL
        );

        CREATE TABLE categories (
            id INTEGER PRIMARY KEY NOT NULL,
            slug TEXT NOT NULL UNIQUE,
            sort_order INTEGER NOT NULL,
            title_ar TEXT NOT NULL,
            title_en TEXT NOT NULL
        );

        CREATE TABLE books (
            id INTEGER PRIMARY KEY NOT NULL,
            slug TEXT NOT NULL UNIQUE,
            category_id INTEGER NOT NULL REFERENCES categories(id),
            series_slug TEXT NOT NULL DEFAULT '',
            series_title_ar TEXT NOT NULL DEFAULT '',
            series_title_en TEXT NOT NULL DEFAULT '',
            volume_number INTEGER NOT NULL DEFAULT 0,
            sort_order INTEGER NOT NULL,
            title_ar TEXT NOT NULL,
            title_en TEXT NOT NULL,
            subtitle_ar TEXT NOT NULL DEFAULT '',
            author_ar TEXT NOT NULL,
            author_en TEXT NOT NULL,
            description_ar TEXT NOT NULL DEFAULT '',
            description_en TEXT NOT NULL DEFAULT '',
            is_available INTEGER NOT NULL DEFAULT 0,
            total_parts INTEGER NOT NULL DEFAULT 0,
            total_chapters INTEGER NOT NULL DEFAULT 0,
            total_paragraphs INTEGER NOT NULL DEFAULT 0,
            total_words INTEGER NOT NULL DEFAULT 0,
            total_reading_minutes INTEGER NOT NULL DEFAULT 0
        );

        CREATE TABLE parts (
            id INTEGER PRIMARY KEY NOT NULL,
            book_id INTEGER NOT NULL REFERENCES books(id),
            sort_order INTEGER NOT NULL,
            label TEXT NOT NULL,
            title TEXT NOT NULL
        );

        CREATE TABLE chapters (
            id INTEGER PRIMARY KEY NOT NULL,
            book_id INTEGER NOT NULL REFERENCES books(id),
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
            book_id INTEGER NOT NULL REFERENCES books(id),
            chapter_id INTEGER NOT NULL REFERENCES chapters(id),
            order_in_chapter INTEGER NOT NULL,
            block_type TEXT NOT NULL,
            text TEXT NOT NULL,
            normalized_text TEXT NOT NULL,
            word_count INTEGER NOT NULL
        );

        CREATE INDEX idx_books_cat_order ON books(category_id, sort_order);
        CREATE INDEX idx_parts_book_order ON parts(book_id, sort_order);
        CREATE INDEX idx_chapters_book_order ON chapters(book_id, sort_order);
        CREATE INDEX idx_chapters_part_order ON chapters(part_id, sort_order);
        CREATE INDEX idx_paragraphs_chapter_order ON paragraphs(chapter_id, order_in_chapter);
        CREATE INDEX idx_paragraphs_book ON paragraphs(book_id);

        CREATE VIRTUAL TABLE paragraphs_fts USING fts5(
            normalized_text,
            content='paragraphs',
            content_rowid='id',
            tokenize='unicode61 remove_diacritics 0'
        );
        """
    )

    author_ar = manifest["author_ar"]
    author_en = manifest["author_en"]

    for cat in manifest["categories"]:
        cur.execute(
            "INSERT INTO categories(id, slug, sort_order, title_ar, title_en) VALUES (?, ?, ?, ?, ?)",
            (cat["id"], cat["slug"], cat["sort_order"], cat["title_ar"], cat["title_en"]),
        )

    global_part_id = 0
    global_chapter_id = 0
    global_para_id = 0
    available_count = 0
    total_library_words = 0

    for item in ingested_books:
        cfg = item.book_cfg
        book_id = cfg["id"]

        if not item.is_available:
            cur.execute(
                """
                INSERT INTO books(
                    id, slug, category_id, series_slug, series_title_ar, series_title_en,
                    volume_number, sort_order, title_ar, title_en, subtitle_ar,
                    author_ar, author_en, description_ar, description_en, is_available
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0)
                """,
                (
                    book_id,
                    cfg["slug"],
                    cfg["category_id"],
                    cfg.get("series_slug", ""),
                    cfg.get("series_title_ar", ""),
                    cfg.get("series_title_en", ""),
                    cfg.get("volume_number", 0),
                    cfg["sort_order"],
                    cfg["title_ar"],
                    cfg["title_en"],
                    cfg.get("subtitle_ar", ""),
                    author_ar,
                    author_en,
                    cfg.get("description_ar", ""),
                    cfg.get("description_en", ""),
                ),
            )
            continue

        available_count += 1
        # Map local part_id -> globally unique part_id
        part_id_map = {}
        for sort_idx, pt in enumerate(item.parts, start=1):
            global_part_id += 1
            part_id_map[pt.id] = global_part_id
            cur.execute(
                "INSERT INTO parts(id, book_id, sort_order, label, title) VALUES (?, ?, ?, ?, ?)",
                (global_part_id, book_id, sort_idx, pt.label, pt.title),
            )

        book_words = 0
        book_minutes = 0
        book_paras = 0

        for ch_sort_idx, ch in enumerate(item.chapters, start=1):
            global_chapter_id += 1
            mapped_part_id = part_id_map[ch.part_id]
            ch_words = sum(len(txt.split()) for _, txt in ch.paragraphs)
            ch_minutes = max(1, round(ch_words / 190.0))
            first_para_id = global_para_id + 1

            cur.execute(
                """
                INSERT INTO chapters(
                    id, book_id, part_id, sort_order, title,
                    word_count, reading_minutes, paragraph_count, first_paragraph_id
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    global_chapter_id,
                    book_id,
                    mapped_part_id,
                    ch_sort_idx,
                    ch.title,
                    ch_words,
                    ch_minutes,
                    len(ch.paragraphs),
                    first_para_id,
                ),
            )

            for order_idx, (btype, txt) in enumerate(ch.paragraphs):
                global_para_id += 1
                wcount = len(txt.split())
                norm = normalize_arabic_search(txt)
                cur.execute(
                    """
                    INSERT INTO paragraphs(
                        id, book_id, chapter_id, order_in_chapter,
                        block_type, text, normalized_text, word_count
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    (global_para_id, book_id, global_chapter_id, order_idx, btype, txt, norm, wcount),
                )

            book_words += ch_words
            book_minutes += ch_minutes
            book_paras += len(ch.paragraphs)

        total_library_words += book_words
        cur.execute(
            """
            INSERT INTO books(
                id, slug, category_id, series_slug, series_title_ar, series_title_en,
                volume_number, sort_order, title_ar, title_en, subtitle_ar,
                author_ar, author_en, description_ar, description_en,
                is_available, total_parts, total_chapters, total_paragraphs,
                total_words, total_reading_minutes
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, ?, ?, ?, ?, ?)
            """,
            (
                book_id,
                cfg["slug"],
                cfg["category_id"],
                cfg.get("series_slug", ""),
                cfg.get("series_title_ar", ""),
                cfg.get("series_title_en", ""),
                cfg.get("volume_number", 0),
                cfg["sort_order"],
                cfg["title_ar"],
                cfg["title_en"],
                cfg.get("subtitle_ar", ""),
                author_ar,
                author_en,
                cfg.get("description_ar", ""),
                cfg.get("description_en", ""),
                len(item.parts),
                len(item.chapters),
                book_paras,
                book_words,
                book_minutes,
            ),
        )

    # Populate & optimize FTS5 index across all books
    cur.execute("INSERT INTO paragraphs_fts(paragraphs_fts) VALUES('rebuild')")
    cur.execute("INSERT INTO paragraphs_fts(paragraphs_fts) VALUES('optimize')")

    meta_rows = {
        "schema_version": "2",
        "author_ar": author_ar,
        "author_en": author_en,
        "source_site": manifest.get("source_site", "https://gulenarabic.com"),
        "total_books": str(len(ingested_books)),
        "available_books": str(available_count),
        "total_words": str(total_library_words),
    }
    for k, v in meta_rows.items():
        cur.execute("INSERT INTO library_meta(key, value) VALUES (?, ?)", (k, v))

    conn.commit()
    cur.execute("VACUUM")
    cur.execute("ANALYZE")
    conn.close()


def main() -> None:
    parser = argparse.ArgumentParser(description="Build multi-book SQLite + FTS5 library database")
    parser.add_argument(
        "--manifest",
        default=str(SCRIPT_DIR.parent / "books" / "manifest.json"),
        help="Path to books/manifest.json",
    )
    parser.add_argument(
        "--output",
        default=str(SCRIPT_DIR.parent / "app" / "src" / "main" / "assets" / "databases" / "book.db"),
        help="Output SQLite path",
    )
    args = parser.parse_args()

    manifest_path = Path(args.manifest).resolve()
    output_path = Path(args.output).resolve()

    t0 = time.perf_counter()
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    print(f"Building multi-book library from {manifest_path.name} ({len(manifest['books'])} catalog entries)...")

    ingested = [ingest_book(manifest_path.parent, cfg) for cfg in manifest["books"]]
    build_library_sqlite(manifest, ingested, output_path)

    # Quick sanity verification
    conn = sqlite3.connect(str(output_path))
    cur = conn.cursor()
    t_q = time.perf_counter()
    hits = cur.execute(
        "SELECT count(*) FROM paragraphs_fts WHERE paragraphs_fts MATCH 'الله'"
    ).fetchone()[0]
    q_ms = (time.perf_counter() - t_q) * 1000.0
    total_books = cur.execute("SELECT count(*) FROM books").fetchone()[0]
    avail_books = cur.execute("SELECT count(*) FROM books WHERE is_available = 1").fetchone()[0]
    total_ch = cur.execute("SELECT count(*) FROM chapters").fetchone()[0]
    total_p = cur.execute("SELECT count(*) FROM paragraphs").fetchone()[0]
    conn.close()

    size_mb = output_path.stat().st_size / (1024 * 1024)
    print(
        f"Done in {time.perf_counter() - t0:.2f}s -> {output_path.name} ({size_mb:.2f} MB)\n"
        f"  Catalog: {total_books} books ({avail_books} available offline), {total_ch} chapters, {total_p} paragraphs\n"
        f"  FTS5 check ('الله'): {hits} matches in {q_ms:.2f} ms"
    )


if __name__ == "__main__":
    main()
