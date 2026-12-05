import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "@supabase/supabase-js";
import postgres from "postgres";

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SUPABASE_SERVICE_ROLE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const SUPABASE_ANON_KEY = Deno.env.get("SUPABASE_ANON_KEY") ?? "";
const SUPABASE_DB_URL = Deno.env.get("SUPABASE_DB_URL") ?? "";
const PUBLISHABLE_KEY = "sb_publishable_UM7nXcKJrkk0Si4QcASKFA_a1sEic0Y";
const AUDIO_BUCKET = "gulen-audio-03773673c659";
const SIGNED_URL_TTL_SECONDS = 900; // 15 minutes

const corsHeaders: Record<string, string> = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
};

const adminClient = createClient(SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY, {
  auth: { persistSession: false, autoRefreshToken: false },
});

const sql = postgres(SUPABASE_DB_URL, {
  prepare: false,
  max: 4,
  idle_timeout: 20,
  connect_timeout: 10,
});

function json(body: unknown, status = 200): Response {
  return new Response(
    JSON.stringify(body, (_k, v) => (typeof v === "bigint" ? Number(v) : v)),
    {
      status,
      headers: {
        ...corsHeaders,
        "Content-Type": "application/json; charset=utf-8",
        "Cache-Control": "no-store",
      },
    },
  );
}

function buildPublicCoverUrl(bucket: string | null, path: string | null): string | null {
  if (!bucket || !path) return null;
  return `${SUPABASE_URL}/storage/v1/object/public/${bucket}/${path}`;
}

function inferMimeType(path: string): string {
  const lower = path.toLowerCase();
  if (lower.endsWith(".ogg") || lower.endsWith(".opus")) return "audio/ogg";
  if (lower.endsWith(".mp3")) return "audio/mpeg";
  if (lower.endsWith(".wav")) return "audio/wav";
  if (lower.endsWith(".m4a")) return "audio/mp4";
  return "application/octet-stream";
}

function validateAppClient(req: Request): boolean {
  const apiKey = (req.headers.get("apikey") ?? "").trim();
  if (!apiKey) return false;
  if (apiKey === PUBLISHABLE_KEY) return true;
  if (SUPABASE_ANON_KEY && apiKey === SUPABASE_ANON_KEY) return true;
  return false;
}

function extractRoutePath(url: URL): string {
  // Incoming pathname on Supabase Edge Functions is typically /library-api/... or /functions/v1/library-api/...
  const raw = url.pathname;
  const marker = "/library-api";
  const idx = raw.indexOf(marker);
  if (idx >= 0) {
    const rest = raw.slice(idx + marker.length);
    return rest.length === 0 ? "/" : rest;
  }
  return raw || "/";
}

async function handleCatalog(url: URL): Promise<Response> {
  const page = Math.max(1, Number.parseInt(url.searchParams.get("page") ?? "1", 10) || 1);
  const pageSize = Math.min(100, Math.max(1, Number.parseInt(url.searchParams.get("pageSize") ?? "24", 10) || 24));
  const language = (url.searchParams.get("language") ?? "").trim().toLowerCase();
  const hasAudio = url.searchParams.get("hasAudio") === "true";
  const q = (url.searchParams.get("q") ?? "").trim();
  const offset = (page - 1) * pageSize;

  const hasQuery = q.length > 0;
  const likePattern = hasQuery ? `%${q}%` : "";

  const [countRow] = await sql`
    SELECT count(*)::int AS total
    FROM gulen_library_03773673c659.book_catalog bc
    WHERE (${language === ""} OR (${language === "other"} AND bc.language NOT IN ('ar', 'tr')) OR bc.language = ${language})
      AND (${!hasAudio} OR bc.linked_audio_count > 0)
      AND (${!hasQuery} OR bc.title ILIKE ${likePattern} OR COALESCE(bc.alternate_title, '') ILIKE ${likePattern} OR bc.book_slug ILIKE ${likePattern})
  `;

  const rows = await sql`
    SELECT
      bc.edition_id,
      bc.book_slug,
      bc.title,
      bc.alternate_title,
      bc.author_name,
      bc.language,
      bc.kind,
      bc.volume,
      bc.publication_month,
      bc.isbn,
      bc.source_url,
      bc.section_count::int AS section_count,
      bc.text_count::int AS text_count,
      bc.linked_audio_count::int AS linked_audio_count,
      ec.cover_bucket,
      ec.cover_path
    FROM gulen_library_03773673c659.book_catalog bc
    LEFT JOIN public.edition_covers ec ON ec.book_slug = bc.book_slug
    WHERE (${language === ""} OR (${language === "other"} AND bc.language NOT IN ('ar', 'tr')) OR bc.language = ${language})
      AND (${!hasAudio} OR bc.linked_audio_count > 0)
      AND (${!hasQuery} OR bc.title ILIKE ${likePattern} OR COALESCE(bc.alternate_title, '') ILIKE ${likePattern} OR bc.book_slug ILIKE ${likePattern})
    ORDER BY
      (bc.linked_audio_count > 0) DESC,
      bc.linked_audio_count DESC,
      bc.edition_id ASC
    LIMIT ${pageSize} OFFSET ${offset}
  `;

  const facetRows = await sql`
    SELECT
      language,
      count(*)::int AS total,
      count(*) FILTER (WHERE linked_audio_count > 0)::int AS with_audio
    FROM gulen_library_03773673c659.book_catalog
    GROUP BY language
    ORDER BY total DESC
  `;

  const total = Number(countRow?.total ?? 0);
  const items = rows.map((r) => ({
    editionId: Number(r.edition_id),
    bookSlug: r.book_slug,
    title: r.title,
    alternateTitle: r.alternate_title,
    authorName: r.author_name,
    language: r.language,
    kind: r.kind,
    volume: r.volume != null ? Number(r.volume) : null,
    publicationMonth: r.publication_month,
    isbn: r.isbn,
    sourceUrl: r.source_url,
    sectionCount: Number(r.section_count),
    textCount: Number(r.text_count),
    linkedAudioCount: Number(r.linked_audio_count),
    coverUrl: buildPublicCoverUrl(r.cover_bucket, r.cover_path),
  }));

  const languageCounts: Record<string, number> = {};
  let totalAll = 0;
  let audioBookCount = 0;
  for (const f of facetRows) {
    const cnt = Number(f.total);
    languageCounts[String(f.language)] = cnt;
    totalAll += cnt;
    audioBookCount += Number(f.with_audio);
  }

  return json({
    items,
    page,
    pageSize,
    total,
    hasMore: offset + items.length < total,
    totalCatalogBooks: totalAll,
    audioBookCount,
    languageCounts,
  });
}

async function handleEditionSections(editionId: number): Promise<Response> {
  const [edition] = await sql`
    SELECT
      bc.edition_id,
      bc.book_slug,
      bc.title,
      bc.alternate_title,
      bc.author_name,
      bc.language,
      bc.kind,
      bc.volume,
      bc.publication_month,
      bc.isbn,
      bc.source_url,
      bc.section_count::int AS section_count,
      bc.text_count::int AS text_count,
      bc.linked_audio_count::int AS linked_audio_count,
      ec.cover_bucket,
      ec.cover_path
    FROM gulen_library_03773673c659.book_catalog bc
    LEFT JOIN public.edition_covers ec ON ec.book_slug = bc.book_slug
    WHERE bc.edition_id = ${editionId}
    LIMIT 1
  `;

  if (!edition) {
    return json({ error: "Edition not found" }, 404);
  }

  const sections = await sql`
    WITH audio_stats AS (
      SELECT
        chapter_id,
        count(*)::int AS audio_count,
        bool_or(passage_timed_to_uploaded_audio) AS has_timed_passage
      FROM gulen_library_03773673c659.book_audio_links
      WHERE edition_id = ${editionId} AND chapter_id IS NOT NULL
      GROUP BY chapter_id
    )
    SELECT
      s.id,
      s.edition_id,
      s.position,
      s.title,
      s.kind,
      s.part_title,
      s.publication_month,
      s.source_url,
      COALESCE(a.audio_count, 0)::int AS audio_count,
      COALESCE(a.has_timed_passage, false) AS has_timed_passage
    FROM gulen_library_03773673c659.sections s
    LEFT JOIN audio_stats a ON a.chapter_id = s.id
    WHERE s.edition_id = ${editionId}
    ORDER BY s.position ASC, s.id ASC
  `;

  return json({
    edition: {
      editionId: Number(edition.edition_id),
      bookSlug: edition.book_slug,
      title: edition.title,
      alternateTitle: edition.alternate_title,
      authorName: edition.author_name,
      language: edition.language,
      kind: edition.kind,
      volume: edition.volume != null ? Number(edition.volume) : null,
      publicationMonth: edition.publication_month,
      isbn: edition.isbn,
      sourceUrl: edition.source_url,
      sectionCount: Number(edition.section_count),
      textCount: Number(edition.text_count),
      linkedAudioCount: Number(edition.linked_audio_count),
      coverUrl: buildPublicCoverUrl(edition.cover_bucket, edition.cover_path),
    },
    sections: sections.map((s) => ({
      id: Number(s.id),
      editionId: Number(s.edition_id),
      position: Number(s.position),
      title: s.title,
      kind: s.kind,
      partTitle: s.part_title,
      publicationMonth: s.publication_month,
      sourceUrl: s.source_url,
      audioCount: Number(s.audio_count),
      hasTimedPassage: Boolean(s.has_timed_passage),
    })),
  });
}

function mapAudioLinkRow(row: Record<string, unknown>) {
  return {
    editionId: Number(row.edition_id),
    bookSlug: row.book_slug,
    bookTitle: row.book_title,
    bookLanguage: row.book_language,
    bookVolume: row.book_volume != null ? Number(row.book_volume) : null,
    chapterId: row.chapter_id != null ? Number(row.chapter_id) : null,
    chapterPosition: row.chapter_position != null ? Number(row.chapter_position) : null,
    chapterTitle: row.chapter_title,
    paragraphPosition: row.paragraph_position != null ? Number(row.paragraph_position) : null,
    relationship: row.relationship,
    linkedPassage: row.linked_passage,
    passageSourceUrl: row.passage_source_url,
    recordingId: row.recording_id,
    recordingTitle: row.recording_title,
    audioLanguage: row.audio_language ? String(row.audio_language) : null,
    speaker: row.speaker,
    recordingSourceUrl: row.recording_source_url,
    mediaCoverage: row.media_coverage,
    audioDurationMs: row.audio_duration_ms != null ? Number(row.audio_duration_ms) : null,
    sourceStartMs: row.source_start_ms != null ? Number(row.source_start_ms) : null,
    sourceEndMs: row.source_end_ms != null ? Number(row.source_end_ms) : null,
    localStartMs: row.local_start_ms != null ? Number(row.local_start_ms) : null,
    localEndMs: row.local_end_ms != null ? Number(row.local_end_ms) : null,
    passageTimedToUploadedAudio: Boolean(row.passage_timed_to_uploaded_audio),
  };
}

function mapExternalLinkRow(row: Record<string, unknown>) {
  return {
    editionId: Number(row.edition_id),
    bookSlug: row.book_slug,
    bookTitle: row.book_title,
    language: row.language,
    chapterId: row.chapter_id != null ? Number(row.chapter_id) : null,
    chapterPosition: row.chapter_position != null ? Number(row.chapter_position) : null,
    chapterTitle: row.chapter_title,
    recordingId: row.recording_id,
    recordingTitle: row.recording_title,
    publisher: row.publisher,
    recordingSourceUrl: row.recording_source_url,
    mediaCoverage: row.media_coverage,
    reuseStatus: row.reuse_status,
    relationship: row.relationship,
    note: row.note,
  };
}

async function handleSectionTexts(sectionId: number): Promise<Response> {
  const [section] = await sql`
    SELECT s.id, s.edition_id, s.position, s.title, s.kind, s.part_title, s.source_url, e.language, e.slug AS book_slug, e.title AS book_title
    FROM gulen_library_03773673c659.sections s
    JOIN gulen_library_03773673c659.editions e ON e.id = s.edition_id
    WHERE s.id = ${sectionId}
    LIMIT 1
  `;

  if (!section) {
    return json({ error: "Section not found" }, 404);
  }

  const texts = await sql`
    SELECT id, section_id, position, kind, text
    FROM gulen_library_03773673c659.texts
    WHERE section_id = ${sectionId}
    ORDER BY position ASC, id ASC
  `;

  const audioLinks = await sql`
    SELECT
      l.edition_id, l.book_slug, l.book_title, l.book_language, l.book_volume,
      l.chapter_id, l.chapter_position, l.chapter_title, l.paragraph_position,
      l.relationship, l.linked_passage, l.passage_source_url,
      l.recording_id, l.recording_title, r.language AS audio_language,
      l.speaker, l.recording_source_url,
      l.media_coverage, l.audio_duration_ms,
      l.source_start_ms, l.source_end_ms, l.local_start_ms, l.local_end_ms,
      l.passage_timed_to_uploaded_audio
    FROM gulen_library_03773673c659.book_audio_links l
    LEFT JOIN gulen_library_03773673c659.recordings r ON r.recording_id = l.recording_id
    WHERE l.edition_id = ${Number(section.edition_id)} AND l.chapter_id = ${sectionId}
    ORDER BY
      (CASE WHEN COALESCE(l.media_coverage, '') ILIKE '%excerpt%' THEN 1 ELSE 0 END) ASC,
      l.recording_id ASC,
      l.local_start_ms ASC NULLS LAST
  `;

  const externalLinks = await sql`
    SELECT
      edition_id, book_slug, book_title, language,
      chapter_id, chapter_position, chapter_title,
      recording_id, recording_title, publisher, recording_source_url,
      media_coverage, reuse_status, relationship, note
    FROM gulen_library_03773673c659.book_external_audio_links
    WHERE edition_id = ${Number(section.edition_id)} AND chapter_id = ${sectionId}
    ORDER BY recording_id ASC
  `;

  const verifiedWindows = await sql`
    SELECT
      recording_id,
      review_kind,
      audio_start_ms,
      audio_end_ms,
      status,
      NULLIF(COALESCE(details->>'first_text_id', details->'match'->>'first_text_id'), '')::bigint AS first_text_id,
      NULLIF(COALESCE(details->>'last_text_id', details->'match'->>'last_text_id'), '')::bigint AS last_text_id,
      NULLIF(COALESCE(details->>'first_paragraph_token', details->'match'->>'first_paragraph_token'), '')::int AS first_token,
      NULLIF(COALESCE(details->>'last_paragraph_token', details->'match'->>'last_paragraph_token'), '')::int AS last_token,
      NULLIF(COALESCE(details->>'matched_term_share', details->'match'->>'matched_term_share'), '')::double precision AS matched_term_share
    FROM gulen_library_03773673c659.recording_text_verification
    WHERE chapter_id = ${sectionId}
      AND status IN ('verified_passage', 'verified_parallel_passage', 'verified_source_passage', 'partial_text_match')
      AND COALESCE(details->>'first_text_id', details->'match'->>'first_text_id') IS NOT NULL
    ORDER BY recording_id ASC, audio_start_ms ASC
  `;

  return json({
    section: {
      id: Number(section.id),
      editionId: Number(section.edition_id),
      position: Number(section.position),
      title: section.title,
      kind: section.kind,
      partTitle: section.part_title,
      sourceUrl: section.source_url,
      language: section.language,
      bookSlug: section.book_slug,
      bookTitle: section.book_title,
    },
    texts: texts.map((t) => ({
      id: Number(t.id),
      sectionId: Number(t.section_id),
      position: Number(t.position),
      kind: t.kind,
      text: t.text,
    })),
    audioLinks: audioLinks.map((r) => mapAudioLinkRow(r as Record<string, unknown>)),
    externalAudioLinks: externalLinks.map((r) => mapExternalLinkRow(r as Record<string, unknown>)),
    verifiedWindows: verifiedWindows.map((w) => ({
      recordingId: String(w.recording_id),
      reviewKind: String(w.review_kind),
      audioStartMs: Number(w.audio_start_ms),
      audioEndMs: Number(w.audio_end_ms),
      status: String(w.status),
      firstTextId: w.first_text_id != null ? Number(w.first_text_id) : null,
      lastTextId: w.last_text_id != null ? Number(w.last_text_id) : null,
      firstToken: w.first_token != null ? Number(w.first_token) : null,
      lastToken: w.last_token != null ? Number(w.last_token) : null,
      matchedTermShare: w.matched_term_share != null ? Number(w.matched_term_share) : null,
    })),
  });
}

async function handleEditionAudio(editionId: number, url: URL): Promise<Response> {
  const chapterIdParam = url.searchParams.get("chapterId");
  const chapterId = chapterIdParam ? Number.parseInt(chapterIdParam, 10) : null;

  const links = chapterId != null && Number.isFinite(chapterId)
    ? await sql`
        SELECT
          l.edition_id, l.book_slug, l.book_title, l.book_language, l.book_volume,
          l.chapter_id, l.chapter_position, l.chapter_title, l.paragraph_position,
          l.relationship, l.linked_passage, l.passage_source_url,
          l.recording_id, l.recording_title, r.language AS audio_language,
          l.speaker, l.recording_source_url,
          l.media_coverage, l.audio_duration_ms,
          l.source_start_ms, l.source_end_ms, l.local_start_ms, l.local_end_ms,
          l.passage_timed_to_uploaded_audio
        FROM gulen_library_03773673c659.book_audio_links l
        LEFT JOIN gulen_library_03773673c659.recordings r ON r.recording_id = l.recording_id
        WHERE l.edition_id = ${editionId} AND l.chapter_id = ${chapterId}
        ORDER BY
          (CASE WHEN COALESCE(l.media_coverage, '') ILIKE '%excerpt%' THEN 1 ELSE 0 END) ASC,
          l.recording_id ASC,
          l.local_start_ms ASC NULLS LAST
      `
    : await sql`
        SELECT
          l.edition_id, l.book_slug, l.book_title, l.book_language, l.book_volume,
          l.chapter_id, l.chapter_position, l.chapter_title, l.paragraph_position,
          l.relationship, l.linked_passage, l.passage_source_url,
          l.recording_id, l.recording_title, r.language AS audio_language,
          l.speaker, l.recording_source_url,
          l.media_coverage, l.audio_duration_ms,
          l.source_start_ms, l.source_end_ms, l.local_start_ms, l.local_end_ms,
          l.passage_timed_to_uploaded_audio
        FROM gulen_library_03773673c659.book_audio_links l
        LEFT JOIN gulen_library_03773673c659.recordings r ON r.recording_id = l.recording_id
        WHERE l.edition_id = ${editionId}
        ORDER BY l.chapter_position ASC NULLS FIRST, l.recording_id ASC, l.local_start_ms ASC NULLS LAST
      `;

  const external = chapterId != null && Number.isFinite(chapterId)
    ? await sql`
        SELECT
          edition_id, book_slug, book_title, language,
          chapter_id, chapter_position, chapter_title,
          recording_id, recording_title, publisher, recording_source_url,
          media_coverage, reuse_status, relationship, note
        FROM gulen_library_03773673c659.book_external_audio_links
        WHERE edition_id = ${editionId} AND chapter_id = ${chapterId}
        ORDER BY recording_id ASC
      `
    : await sql`
        SELECT
          edition_id, book_slug, book_title, language,
          chapter_id, chapter_position, chapter_title,
          recording_id, recording_title, publisher, recording_source_url,
          media_coverage, reuse_status, relationship, note
        FROM gulen_library_03773673c659.book_external_audio_links
        WHERE edition_id = ${editionId}
        ORDER BY chapter_position ASC NULLS FIRST, recording_id ASC
      `;

  const mapped = links.map((r) => mapAudioLinkRow(r as Record<string, unknown>));
  return json({
    editionId,
    chapterId,
    playableLinks: mapped,
    bookLevelLinks: mapped.filter((l) => l.chapterId === null),
    chapterLinks: mapped.filter((l) => l.chapterId !== null),
    externalReferences: external.map((r) => mapExternalLinkRow(r as Record<string, unknown>)),
  });
}

async function handlePlaylists(): Promise<Response> {
  const rows = await sql`
    SELECT
      recording_id,
      collection_id,
      collection_title,
      collection_coverage,
      title,
      related_work,
      language,
      narrator,
      credit_role,
      publisher,
      source_volume,
      source_track,
      source_archive_item,
      source_page_url,
      source_media_url,
      source_format,
      audio_transform,
      edition_match,
      match_evidence,
      track_coverage,
      reuse_status,
      reuse_evidence,
      duration_ms
    FROM gulen_library_03773673c659.audiobook_playlist_tracks
    ORDER BY collection_id ASC, source_volume ASC, source_track ASC, recording_id ASC
  `;

  const groups = new Map<string, {
    collectionId: string;
    collectionTitle: string;
    collectionCoverage: string;
    language: string | null;
    narrators: Set<string>;
    publisher: string | null;
    relatedWork: string | null;
    totalDurationMs: number;
    tracks: unknown[];
  }>();

  for (const r of rows) {
    const cid = String(r.collection_id);
    let group = groups.get(cid);
    if (!group) {
      group = {
        collectionId: cid,
        collectionTitle: String(r.collection_title ?? cid),
        collectionCoverage: String(r.collection_coverage ?? ""),
        language: r.language ? String(r.language) : null,
        narrators: new Set<string>(),
        publisher: r.publisher ? String(r.publisher) : null,
        relatedWork: r.related_work ? String(r.related_work) : null,
        totalDurationMs: 0,
        tracks: [],
      };
      groups.set(cid, group);
    }
    if (r.narrator) group.narrators.add(String(r.narrator));
    const dur = r.duration_ms != null ? Number(r.duration_ms) : 0;
    group.totalDurationMs += dur;
    group.tracks.push({
      recordingId: String(r.recording_id),
      collectionId: cid,
      title: String(r.title ?? ""),
      relatedWork: r.related_work ? String(r.related_work) : null,
      language: r.language ? String(r.language) : null,
      narrator: r.narrator ? String(r.narrator) : null,
      creditRole: r.credit_role ? String(r.credit_role) : null,
      publisher: r.publisher ? String(r.publisher) : null,
      sourceVolume: Number(r.source_volume ?? 1),
      sourceTrack: Number(r.source_track ?? 0),
      sourceArchiveItem: r.source_archive_item ? String(r.source_archive_item) : null,
      sourcePageUrl: r.source_page_url ? String(r.source_page_url) : null,
      sourceMediaUrl: r.source_media_url ? String(r.source_media_url) : null,
      sourceFormat: r.source_format ? String(r.source_format) : null,
      audioTransform: r.audio_transform ? String(r.audio_transform) : null,
      editionMatch: r.edition_match ? String(r.edition_match) : null,
      matchEvidence: r.match_evidence ? String(r.match_evidence) : null,
      trackCoverage: String(r.track_coverage ?? ""),
      reuseStatus: r.reuse_status ? String(r.reuse_status) : null,
      reuseEvidence: r.reuse_evidence ? String(r.reuse_evidence) : null,
      durationMs: dur,
    });
  }

  const playlists = Array.from(groups.values())
    .map((g) => ({
      collectionId: g.collectionId,
      collectionTitle: g.collectionTitle,
      collectionCoverage: g.collectionCoverage,
      language: g.language,
      narrator: g.narrators.size > 0 ? Array.from(g.narrators).join(", ") : null,
      publisher: g.publisher,
      relatedWork: g.relatedWork,
      trackCount: g.tracks.length,
      totalDurationMs: g.totalDurationMs,
      tracks: g.tracks,
    }))
    .sort((a, b) => b.trackCount - a.trackCount);

  return json({ playlists });
}

function normalizeSearchQuery(raw: string): string {
  return raw
    .normalize("NFKC")
    .replace(/[\u064B-\u065F\u0670\u0640]/g, "")
    .replace(/[أإآٱ]/g, "ا")
    .replace(/[ىئ]/g, "ي")
    .replace(/ة/g, "ه")
    .replace(/ؤ/g, "و")
    .replace(/\s+/g, " ")
    .trim();
}

async function handleAudioLinksIndex(url: URL): Promise<Response> {
  const timedOnly = url.searchParams.get("timedOnly") === "true";
  const limit = Math.min(200, Math.max(1, Number.parseInt(url.searchParams.get("limit") ?? "120", 10) || 120));

  const rows = await sql`
    SELECT
      l.edition_id, l.book_slug, l.book_title, l.book_language, l.book_volume,
      l.chapter_id, l.chapter_position, l.chapter_title, l.paragraph_position,
      l.relationship, l.linked_passage, l.passage_source_url,
      l.recording_id, l.recording_title, r.language AS audio_language,
      l.speaker, l.recording_source_url,
      l.media_coverage, l.audio_duration_ms,
      l.source_start_ms, l.source_end_ms, l.local_start_ms, l.local_end_ms,
      l.passage_timed_to_uploaded_audio
    FROM gulen_library_03773673c659.book_audio_links l
    LEFT JOIN gulen_library_03773673c659.recordings r ON r.recording_id = l.recording_id
    WHERE (${!timedOnly} OR l.passage_timed_to_uploaded_audio = true)
    ORDER BY
      l.passage_timed_to_uploaded_audio DESC,
      l.edition_id ASC,
      l.chapter_position ASC NULLS LAST,
      l.local_start_ms ASC NULLS LAST
    LIMIT ${limit}
  `;

  return json({
    links: rows.map((r) => mapAudioLinkRow(r as Record<string, unknown>)),
  });
}

async function handleSearch(url: URL): Promise<Response> {
  const rawQuery = (url.searchParams.get("q") ?? "").trim();
  const q = normalizeSearchQuery(rawQuery);
  if (q.length < 2) {
    return json({ query: rawQuery, results: [] });
  }
  const editionIdParam = url.searchParams.get("editionId");
  const parsedEditionId = editionIdParam ? Number.parseInt(editionIdParam, 10) : NaN;
  const hasEditionFilter = Number.isFinite(parsedEditionId);
  const editionFilterId = hasEditionFilter ? parsedEditionId : -1;
  const limit = Math.min(80, Math.max(1, Number.parseInt(url.searchParams.get("limit") ?? "40", 10) || 40));

  // Primary: GIN full-text index on texts.search_text
  let rows = await sql`
    SELECT
      e.id AS edition_id,
      e.slug AS book_slug,
      e.title AS book_title,
      e.language,
      s.id AS section_id,
      s.position AS section_position,
      s.title AS section_title,
      t.id AS text_id,
      t.position AS text_position,
      t.text
    FROM gulen_library_03773673c659.texts t
    JOIN gulen_library_03773673c659.sections s ON s.id = t.section_id
    JOIN gulen_library_03773673c659.editions e ON e.id = s.edition_id
    WHERE to_tsvector('simple', t.search_text) @@ plainto_tsquery('simple', ${q})
      AND (${!hasEditionFilter} OR e.id = ${editionFilterId})
    ORDER BY e.id ASC, s.position ASC, t.position ASC
    LIMIT ${limit}
  `;

  // Fallback for Arabic prefixes / partial stems when full-text yields few results
  if (rows.length < 8) {
    const likePattern = `%${q.replace(/[%_\\]/g, "\\$&")}%`;
    const fallbackRows = await sql`
      SELECT
        e.id AS edition_id,
        e.slug AS book_slug,
        e.title AS book_title,
        e.language,
        s.id AS section_id,
        s.position AS section_position,
        s.title AS section_title,
        t.id AS text_id,
        t.position AS text_position,
        t.text
      FROM gulen_library_03773673c659.texts t
      JOIN gulen_library_03773673c659.sections s ON s.id = t.section_id
      JOIN gulen_library_03773673c659.editions e ON e.id = s.edition_id
      WHERE t.search_text ILIKE ${likePattern} ESCAPE '\'
        AND (${!hasEditionFilter} OR e.id = ${editionFilterId})
      ORDER BY e.id ASC, s.position ASC, t.position ASC
      LIMIT ${limit}
    `;
    const seen = new Set(rows.map((r) => Number(r.text_id)));
    for (const r of fallbackRows) {
      if (!seen.has(Number(r.text_id)) && rows.length < limit) {
        rows.push(r);
        seen.add(Number(r.text_id));
      }
    }
  }

  return json({
    query: q,
    results: rows.map((r) => ({
      editionId: Number(r.edition_id),
      bookSlug: r.book_slug,
      bookTitle: r.book_title,
      language: r.language,
      sectionId: Number(r.section_id),
      sectionPosition: Number(r.section_position),
      sectionTitle: r.section_title,
      textId: Number(r.text_id),
      textPosition: Number(r.text_position),
      text: r.text,
    })),
  });
}

async function handleSignAudio(req: Request): Promise<Response> {
  if (req.method !== "POST") {
    return json({ error: "Method not allowed" }, 405);
  }

  let body: { recordingId?: unknown } = {};
  try {
    body = await req.json();
  } catch {
    return json({ error: "Invalid JSON body" }, 400);
  }

  const recordingId = typeof body.recordingId === "string" ? body.recordingId.trim() : "";
  if (!recordingId || recordingId.length > 200) {
    return json({ error: "recordingId is required" }, 400);
  }

  // Strictly resolve stored path from catalog — never trust client-supplied paths
  const [rec] = await sql`
    SELECT
      recording_id,
      title,
      local_audio_path,
      local_duration_ms,
      media_coverage,
      language,
      speaker
    FROM gulen_library_03773673c659.recordings
    WHERE recording_id = ${recordingId}
      AND local_audio_path IS NOT NULL
      AND length(trim(local_audio_path)) > 0
    LIMIT 1
  `;

  if (!rec || !rec.local_audio_path) {
    return json({ error: "Recording not found or not available in storage" }, 404);
  }

  const storagePath = String(rec.local_audio_path).replace(/^\/+/, "");
  const { data: signed, error: signError } = await adminClient.storage
    .from(AUDIO_BUCKET)
    .createSignedUrl(storagePath, SIGNED_URL_TTL_SECONDS);

  if (signError || !signed?.signedUrl) {
    console.error("Storage signing failed for", recordingId, signError?.message);
    return json({ error: "Could not sign audio object" }, 502);
  }

  const expiresAtEpochMs = Date.now() + SIGNED_URL_TTL_SECONDS * 1000;
  return json({
    recordingId: String(rec.recording_id),
    title: String(rec.title ?? ""),
    signedUrl: signed.signedUrl,
    expiresInSeconds: SIGNED_URL_TTL_SECONDS,
    expiresAtEpochMs,
    durationMs: rec.local_duration_ms != null ? Number(rec.local_duration_ms) : null,
    mimeType: inferMimeType(storagePath),
    mediaCoverage: rec.media_coverage ? String(rec.media_coverage) : null,
  });
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  if (!validateAppClient(req)) {
    return json({ error: "Valid client API key required" }, 401);
  }

  try {
    const url = new URL(req.url);
    const route = extractRoutePath(url);

    if (req.method === "GET" && (route === "/catalog" || route === "/")) {
      return await handleCatalog(url);
    }

    const sectionsMatch = route.match(/^\/editions\/(\d+)\/sections$/);
    if (req.method === "GET" && sectionsMatch) {
      return await handleEditionSections(Number.parseInt(sectionsMatch[1], 10));
    }

    const editionAudioMatch = route.match(/^\/editions\/(\d+)\/audio$/);
    if (req.method === "GET" && editionAudioMatch) {
      return await handleEditionAudio(Number.parseInt(editionAudioMatch[1], 10), url);
    }

    const sectionTextsMatch = route.match(/^\/sections\/(\d+)\/texts$/);
    if (req.method === "GET" && sectionTextsMatch) {
      return await handleSectionTexts(Number.parseInt(sectionTextsMatch[1], 10));
    }

    if (req.method === "GET" && route === "/playlists") {
      return await handlePlaylists();
    }

    if (req.method === "GET" && route === "/audio-links") {
      return await handleAudioLinksIndex(url);
    }

    if (req.method === "GET" && route === "/search") {
      return await handleSearch(url);
    }

    if (req.method === "POST" && route === "/audio/sign") {
      return await handleSignAudio(req);
    }

    return json({ error: "Not found", route }, 404);
  } catch (err) {
    console.error("library-api error:", err);
    return json({ error: "Internal server error" }, 500);
  }
});
