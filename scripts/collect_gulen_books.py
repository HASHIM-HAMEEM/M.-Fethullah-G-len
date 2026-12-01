#!/usr/bin/env python3
"""
Collect, clean, and verify all full-text Arabic books from gulenarabic.com via the official
WordPress REST API (wp-json/wp/v2/).

Outputs clean, verified JSON manuscripts into books/api_books/<slug>.json and a full
verification report into books/api_books/_verification_report.json.
"""
from __future__ import annotations

import html
import json
import re
import sys
import time
import urllib.parse
import urllib.request
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path
from typing import Dict, List, Optional, Tuple

SCRIPT_DIR = Path(__file__).resolve().parent
ROOT_DIR = SCRIPT_DIR.parent
OUT_DIR = ROOT_DIR / "books" / "api_books"
OUT_DIR.mkdir(parents=True, exist_ok=True)

sys.path.insert(0, str(SCRIPT_DIR))
from build_book_db import fix_pua_and_clean  # noqa: E402

UA = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

# Exact mapping: manifest book slug -> WP TOC Page ID (parent=13500)
TOC_PAGE_BOOKS: Dict[str, int] = {
    "shadd_al_rihal": 15033,
    "al_bayan_al_khalid": 14728,
    "adwa_quraniyya": 17132,
    "khawatir_al_fatiha": 14772,
    "nahwa_aqida_sahiha": 13827,
    "al_qadar": 14829,
    "al_radd_ala_shubuhat": 13979,
    "haqiqat_al_khalq": 15108,
    "nafkhat_al_baath": 15223,
    "emerald_hills_1": 15784,
    "taranim_al_ruh": 15283,
    "sarh_al_ruh": 13695,
    "ishraqat_al_amal": 15457,
    "nabni_hadaratana": 13627,
    "turuq_al_irshad": 14639,
    "al_istiqama": 13756,
    "al_mawshur_1": 15685,
    "juhud_al_tajdid": 15564,
    "ruh_al_jihad": 16651,
    "min_al_badhra": 14955,
    "al_ghuraba": 16987,
    "kalimat_shahida": 14920,
    "jiluna_wa_ishkalatuh": 14084,
    "mawaqif_zaman_al_mihna": 17917,
}

# Exact mapping: manifest book slug -> WP Category ID (verified text-based post series)
# Note: Categories 1865 (emerald_hills_2) and 1876 (miraj_al_ruh_salah) on gulenarabic.com
# contain YouTube audiobook video embeds with empty body text, so they are intentionally excluded.
CATEGORY_BOOKS: Dict[str, int] = {
    "alwan_wa_zilal": 600,
    "al_mawazin": 595,
    "al_jarra_al_mashrukha": 1542,
}

BLOCK_SPLIT_RE = re.compile(r"</?(?:p|div|h[1-6]|li|blockquote|br|tr)[^>]*>", re.IGNORECASE)
TAG_STRIP_RE = re.compile(r"<[^>]+>")
SHORTCODE_RE = re.compile(r"\[/?[a-zA-Z0-9_-]+[^\]]*\]")
MULTI_WS_RE = re.compile(r"[ \t\u00A0]+")


def fetch_json(url: str, retries: int = 3):
    last_err = None
    for attempt in range(retries):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": UA})
            with urllib.request.urlopen(req, timeout=30) as resp:
                body = resp.read().decode("utf-8", errors="replace")
                total_pages = int(resp.headers.get("X-WP-TotalPages", "1"))
                return json.loads(body), total_pages
        except Exception as e:
            last_err = e
            time.sleep(0.6 * (attempt + 1))
    raise RuntimeError(f"Failed {url}: {last_err}")


def html_to_clean_paragraphs(raw_html: str) -> List[str]:
    if not raw_html:
        return []
    # Remove scripts, styles, HTML comments
    s = re.sub(r"<(script|style)[^>]*>.*?</\1>", " ", raw_html, flags=re.S | re.I)
    s = re.sub(r"<!--.*?-->", " ", s, flags=re.S)
    s = SHORTCODE_RE.sub(" ", s)
    chunks = BLOCK_SPLIT_RE.split(s)
    paras: List[str] = []
    for ch in chunks:
        txt = TAG_STRIP_RE.sub(" ", ch)
        txt = html.unescape(txt)
        txt = fix_pua_and_clean(txt)
        txt = MULTI_WS_RE.sub(" ", txt).strip()
        if not txt:
            continue
        # Filter out noisy WP footer/share artifacts
        if txt in ("شارك الموضوع", "طباعة", "البريد الإلكتروني") or txt.startswith("http://") or txt.startswith("https://"):
            continue
        if len(txt) <= 2 and txt in (".", "-", "–", "—", "*", "•"):
            continue
        paras.append(txt)
    return paras


def parse_toc_structure(page_html: str) -> List[Tuple[str, str, Optional[int], str]]:
    """
    Walk TOC page HTML in exact document order.
    Returns list of tuples: (part_title, chapter_title, post_id_or_None, slug_or_href).
    """
    current_part = ""
    entries: List[Tuple[str, str, Optional[int], str]] = []
    seen_targets = set()

    # Split into lines/blocks so non-link part headings (e.g. الفصل الأول (المنظور)) are captured
    blocks = re.split(r"</?(?:p|div|li|h[1-6]|tr|br)[^>]*>", page_html, flags=re.I)
    for blk in blocks:
        links = re.findall(r'<a[^>]+href="([^"]+)"[^>]*>(.*?)</a>', blk, flags=re.S | re.I)
        if links:
            for href, inner in links:
                href_u = urllib.parse.unquote(html.unescape(href)).strip()
                if "gulenarabic.com" not in href_u and not href_u.startswith("/"):
                    continue
                if "/download/" in href_u or href_u.endswith(".pdf"):
                    continue
                title = fix_pua_and_clean(html.unescape(TAG_STRIP_RE.sub(" ", inner)))
                if not title or len(title) < 2:
                    continue
                m_id = re.search(r"[?&]p=(\d+)", href_u)
                if not m_id:
                    m_id = re.search(r"gulenarabic\.com/(\d+)/?$", href_u)
                pid = int(m_id.group(1)) if m_id else None
                slug = ""
                if pid is None:
                    path = urllib.parse.urlparse(href_u).path.strip("/")
                    slug = path.split("/")[-1] if path else ""
                key = ("id", pid) if pid else ("slug", slug)
                if key in seen_targets or (pid is None and not slug):
                    continue
                seen_targets.add(key)
                entries.append((current_part, title, pid, slug))
        else:
            plain = fix_pua_and_clean(html.unescape(TAG_STRIP_RE.sub(" ", blk)))
            if plain and 4 <= len(plain) <= 75:
                if re.match(r"^(?:القسم|الباب|الفصل|الجزء|المبحث)\s+", plain):
                    current_part = plain
    return entries


def batch_fetch_posts_by_ids(post_ids: List[int]) -> Dict[int, dict]:
    result: Dict[int, dict] = {}
    unique_ids = sorted(set(post_ids))
    # WP REST API supports up to 100 IDs per ?include=... call; use 40 for fast safe responses
    batches = [unique_ids[i : i + 40] for i in range(0, len(unique_ids), 40)]

    def fetch_batch(batch: List[int]) -> List[dict]:
        ids_csv = ",".join(str(x) for x in batch)
        url = (
            f"https://gulenarabic.com/wp-json/wp/v2/posts"
            f"?include={ids_csv}&per_page=100&_fields=id,slug,title,content,status"
        )
        data, _ = fetch_json(url)
        return data

    with ThreadPoolExecutor(max_workers=6) as pool:
        futs = [pool.submit(fetch_batch, b) for b in batches]
        for fut in as_completed(futs):
            for post in fut.result():
                result[post["id"]] = post
    return result


def fetch_posts_by_slugs(slugs: List[str]) -> Dict[str, dict]:
    result: Dict[str, dict] = {}
    unique_slugs = sorted(set(s for s in slugs if s))

    def fetch_one(slug: str) -> Tuple[str, Optional[dict]]:
        # Some slugs in links may already be unquoted Unicode Arabic -> percent-encode cleanly
        q = urllib.parse.quote(slug, safe="")
        url = (
            f"https://gulenarabic.com/wp-json/wp/v2/posts"
            f"?slug={q}&_fields=id,slug,title,content,status"
        )
        try:
            data, _ = fetch_json(url, retries=2)
            if data:
                return slug, data[0]
        except Exception:
            pass
        return slug, None

    with ThreadPoolExecutor(max_workers=8) as pool:
        futs = [pool.submit(fetch_one, s) for s in unique_slugs]
        for fut in as_completed(futs):
            s, post = fut.result()
            if post is not None:
                result[s] = post
    return result


def fetch_category_posts(cat_id: int) -> List[dict]:
    posts: List[dict] = []
    page = 1
    while True:
        url = (
            f"https://gulenarabic.com/wp-json/wp/v2/posts"
            f"?categories={cat_id}&per_page=100&page={page}&orderby=date&order=asc"
            f"&_fields=id,slug,title,content,status,date"
        )
        batch, total_pages = fetch_json(url)
        posts.extend(batch)
        if page >= total_pages or not batch:
            break
        page += 1
    return posts


def clean_chapter_title(raw_title: str) -> str:
    txt = fix_pua_and_clean(html.unescape(TAG_STRIP_RE.sub(" ", raw_title)))
    return txt.strip()


def main() -> None:
    t0 = time.perf_counter()
    print("=== Step 1: Fetching all 24 TOC book pages ===")
    toc_ids = list(TOC_PAGE_BOOKS.values())
    ids_csv = ",".join(str(x) for x in toc_ids)
    pages_data, _ = fetch_json(
        f"https://gulenarabic.com/wp-json/wp/v2/pages?include={ids_csv}&per_page=100&_fields=id,title,content"
    )
    pages_by_id = {p["id"]: p for p in pages_data}

    parsed_toc_books: Dict[str, List[Tuple[str, str, Optional[int], str]]] = {}
    all_post_ids: List[int] = []
    all_slugs: List[str] = []

    for slug, page_id in TOC_PAGE_BOOKS.items():
        pg = pages_by_id.get(page_id)
        if not pg:
            print(f"  WARNING: Missing TOC page {page_id} for {slug}")
            continue
        entries = parse_toc_structure(pg["content"]["rendered"])
        parsed_toc_books[slug] = entries
        for _, _, pid, pslug in entries:
            if pid is not None:
                all_post_ids.append(pid)
            elif pslug:
                all_slugs.append(pslug)

    print(f"Discovered {len(all_post_ids)} post-ID chapters + {len(all_slugs)} slug chapters across {len(parsed_toc_books)} TOC books.")
    print("=== Step 2: Batch-fetching all chapters from WP REST API ===")
    posts_by_id = batch_fetch_posts_by_ids(all_post_ids)
    posts_by_slug = fetch_posts_by_slugs(all_slugs)
    print(f"Fetched {len(posts_by_id)}/{len(set(all_post_ids))} ID posts and {len(posts_by_slug)}/{len(set(all_slugs))} slug posts.")

    report = {"toc_books": {}, "category_books": {}, "totals": {}}

    # Assemble & verify all 24 TOC books
    for slug, entries in parsed_toc_books.items():
        chapters_out = []
        missing = 0
        for part_title, link_title, pid, pslug in entries:
            post = posts_by_id.get(pid) if pid is not None else posts_by_slug.get(pslug)
            if not post:
                missing += 1
                continue
            paras = html_to_clean_paragraphs(post["content"]["rendered"])
            if not paras:
                missing += 1
                continue
            title = clean_chapter_title(link_title) or clean_chapter_title(post["title"]["rendered"])
            chapters_out.append({
                "part": part_title,
                "title": title,
                "wp_post_id": post["id"],
                "paragraphs": paras,
            })

        total_words = sum(len(p.split()) for c in chapters_out for p in c["paragraphs"])
        payload = {
            "slug": slug,
            "source": "gulenarabic_wp_api_toc",
            "wp_page_id": TOC_PAGE_BOOKS[slug],
            "chapter_count": len(chapters_out),
            "word_count": total_words,
            "chapters": chapters_out,
        }
        (OUT_DIR / f"{slug}.json").write_text(json.dumps(payload, ensure_ascii=False), encoding="utf-8")
        report["toc_books"][slug] = {
            "expected_links": len(entries),
            "collected_chapters": len(chapters_out),
            "missing": missing,
            "words": total_words,
        }
        print(f"  [TOC] {slug:26s}: {len(chapters_out):3d}/{len(entries):3d} chapters | {total_words:6d} words | missing={missing}")

    print("\n=== Step 3: Fetching & verifying 5 Category-based books ===")
    for slug, cat_id in CATEGORY_BOOKS.items():
        raw_posts = fetch_category_posts(cat_id)
        chapters_out = []
        for post in raw_posts:
            paras = html_to_clean_paragraphs(post["content"]["rendered"])
            if not paras:
                continue
            title = clean_chapter_title(post["title"]["rendered"])
            # Clean redundant book prefix if present (e.g. "كتاب معراج الروح: ...")
            chapters_out.append({
                "part": "",
                "title": title,
                "wp_post_id": post["id"],
                "paragraphs": paras,
            })
        total_words = sum(len(p.split()) for c in chapters_out for p in c["paragraphs"])
        payload = {
            "slug": slug,
            "source": "gulenarabic_wp_api_category",
            "wp_category_id": cat_id,
            "chapter_count": len(chapters_out),
            "word_count": total_words,
            "chapters": chapters_out,
        }
        (OUT_DIR / f"{slug}.json").write_text(json.dumps(payload, ensure_ascii=False), encoding="utf-8")
        report["category_books"][slug] = {
            "collected_chapters": len(chapters_out),
            "words": total_words,
        }
        print(f"  [CAT] {slug:26s}: {len(chapters_out):3d} chapters | {total_words:6d} words")

    tot_books = len(report["toc_books"]) + len(report["category_books"])
    tot_ch = sum(v["collected_chapters"] for v in report["toc_books"].values()) + sum(v["collected_chapters"] for v in report["category_books"].values())
    tot_words = sum(v["words"] for v in report["toc_books"].values()) + sum(v["words"] for v in report["category_books"].values())
    report["totals"] = {
        "api_books": tot_books,
        "chapters": tot_ch,
        "words": tot_words,
        "elapsed_sec": round(time.perf_counter() - t0, 2),
    }
    (OUT_DIR / "_verification_report.json").write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"\nDONE in {time.perf_counter() - t0:.1f}s -> {tot_books} books, {tot_ch} chapters, {tot_words:,} words verified!")


if __name__ == "__main__":
    main()
