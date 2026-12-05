package com.alnoor.bookapp.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alnoor.bookapp.domain.model.BookSummary
import com.alnoor.bookapp.domain.model.CloudEdition
import com.alnoor.bookapp.domain.model.isRtlLanguageCode
import com.alnoor.bookapp.domain.model.languageDisplayName
import com.alnoor.bookapp.ui.theme.EditorialSerifFontFamily
import com.alnoor.bookapp.ui.theme.LiteraryArabicFontFamily
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Thread-safe in-memory LRU cache of decoded lightweight WebP copperplate covers
 * (480x720, ~25 KB each on disk). Keeps scrolling completely jank-free.
 */
private object BookCoverAssetCache {
    private val cache = object : LruCache<String, ImageBitmap>(64) {}

    fun get(key: String): ImageBitmap? = synchronized(cache) { cache.get(key) }

    fun load(context: Context, slug: String, remoteUrl: String? = null): ImageBitmap? {
        val cacheKey = remoteUrl?.takeIf { it.isNotBlank() } ?: slug
        get(cacheKey)?.let { return it }

        val remoteFileName = remoteUrl
            ?.substringAfterLast('/')
            ?.substringBefore('?')
            ?.takeIf { it.endsWith(".webp") || it.endsWith(".png") || it.endsWith(".jpg") }
        val candidateAssets = buildList {
            if (remoteFileName != null) add("covers/$remoteFileName")
            add("covers/$slug.webp")
        }.distinct()

        for (assetPath in candidateAssets) {
            val bundled = runCatching {
                context.assets.open(assetPath).use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()
            if (bundled != null) {
                synchronized(cache) { cache.put(cacheKey, bundled) }
                return bundled
            }
        }

        if (!remoteUrl.isNullOrBlank()) {
            val diskDir = File(context.cacheDir, "cloud_covers").apply { mkdirs() }
            val safeName = (remoteFileName ?: "$slug.webp").replace(Regex("[^A-Za-z0-9._-]"), "_")
            val diskFile = File(diskDir, safeName)

            val fromDisk = if (diskFile.exists() && diskFile.length() > 128L) {
                runCatching { BitmapFactory.decodeFile(diskFile.absolutePath)?.asImageBitmap() }.getOrNull()
            } else {
                null
            }
            if (fromDisk != null) {
                synchronized(cache) { cache.put(cacheKey, fromDisk) }
                return fromDisk
            }

            val fromNet = runCatching {
                val conn = (URL(remoteUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    requestMethod = "GET"
                }
                try {
                    if (conn.responseCode in 200..299) {
                        val bytes = conn.inputStream.use { it.readBytes() }
                        if (bytes.size > 128) {
                            runCatching { diskFile.writeBytes(bytes) }
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                        } else null
                    } else null
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
            if (fromNet != null) {
                synchronized(cache) { cache.put(cacheKey, fromNet) }
                return fromNet
            }
        }

        return null
    }
}

private val DarkEtchingColorFilter: ColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -0.938f, 0f, 0f, 0f, 252.5f,
            0f, -0.938f, 0f, 0f, 252.5f,
            0f, 0f, -0.930f, 0f, 253.5f,
            0f, 0f, 0f, 1f, 0f,
        )
    )
)

private fun bookHardcoverShape(isRtl: Boolean, compact: Boolean, heroMode: Boolean): RoundedCornerShape {
    // Authentic printed hardcover corners: tight spine corner (1.5-2dp), refined fore-edge (3-6dp)
    val spine = if (compact) 1.5.dp else 2.dp
    val fore = if (heroMode) 6.dp else if (compact) 3.dp else 5.dp
    return if (isRtl) {
        RoundedCornerShape(topStart = fore, bottomStart = fore, topEnd = spine, bottomEnd = spine)
    } else {
        RoundedCornerShape(topStart = spine, bottomStart = spine, topEnd = fore, bottomEnd = fore)
    }
}

/**
 * Authentic Printed Hardcover Thumbnail (aspect 0.68, crisp 2dp/5dp book corners, subtle spine bevel,
 * zero decorative stickers defacing the copperplate engraving).
 */
@Composable
fun QafBookCoverThumbnail(
    book: BookSummary,
    modifier: Modifier = Modifier,
    progressFraction: Float = 0f,
    heroMode: Boolean = false,
    compact: Boolean = false,
) {
    val context = LocalContext.current
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current

    val cachedInitial = BookCoverAssetCache.get(book.slug)
    val coverBitmap by produceState<ImageBitmap?>(
        initialValue = cachedInitial,
        key1 = book.slug,
    ) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                BookCoverAssetCache.load(context.applicationContext, book.slug)
            }
        }
    }

    val coverShape = bookHardcoverShape(isRtl = true, compact = compact, heroMode = heroMode)
    val paperBg = if (palette.isDark) Color(0xFF15151B) else Color(0xFFFCFBF8)
    val borderColor = if (palette.isDark) Color(0xFF2E2E3A) else Color(0xFFDAD8D0)
    val inkPrimary = if (palette.isDark) Color(0xFFECEAE4) else Color(0xFF141418)

    val shadowDp = when {
        heroMode && !palette.isDark -> 10.dp
        heroMode -> 6.dp
        !compact && !palette.isDark -> 4.dp
        else -> 1.5.dp
    }

    Box(
        modifier = modifier
            .aspectRatio(0.68f)
            .shadow(
                elevation = shadowDp,
                shape = coverShape,
                ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.45f else 0.14f),
                spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.50f else 0.20f),
            )
            .clip(coverShape)
            .background(paperBg)
            .border(0.75.dp, borderColor, coverShape),
    ) {
        if (coverBitmap != null) {
            Image(
                bitmap = coverBitmap!!,
                contentDescription = if (strings.isEnglish) book.titleEn else book.titleAr,
                contentScale = ContentScale.Crop,
                colorFilter = if (palette.isDark) DarkEtchingColorFilter else null,
                alpha = if (book.isAvailable) 1f else 0.72f,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = book.titleAr,
                    style = TextStyle(
                        fontFamily = LiteraryArabicFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (heroMode) 17.sp else if (compact) 9.sp else 13.sp,
                        lineHeight = if (heroMode) 25.sp else if (compact) 13.sp else 19.sp,
                        color = inkPrimary,
                        textAlign = TextAlign.Center,
                        textDirection = TextDirection.Rtl,
                    ),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        HardcoverSpineCrease(isRtl = true, compact = compact, isDark = palette.isDark)

        if (book.isAvailable && progressFraction > 0.01f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(borderColor.copy(alpha = 0.7f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .height(2.5.dp)
                        .background(inkPrimary),
                )
            }
        }
    }
}

/**
 * Authentic Printed Hardcover Thumbnail for any [CloudEdition]:
 * - Crisp printed book silhouette (`0.68f` octavo proportion, `2dp` spine / `5dp` fore-edge corners).
 * - Bespoke copperplate engraving displayed completely unobstructed (zero corner stickers).
 * - Refined Penguin/Folio typographic book jacket for editions without custom artwork
 *   (warm linen tone, top architectural rule, Serif/Amiri title — zero card-inside-card boxes).
 */
@Composable
fun CloudEditionCoverThumbnail(
    edition: CloudEdition,
    modifier: Modifier = Modifier,
    heroMode: Boolean = false,
    compact: Boolean = false,
) {
    val context = LocalContext.current
    val palette = LocalEditorialPalette.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current

    val cacheKey = edition.coverUrl ?: edition.bookSlug
    val cachedInitial = BookCoverAssetCache.get(cacheKey)
    val coverBitmap by produceState<ImageBitmap?>(
        initialValue = cachedInitial,
        key1 = cacheKey,
    ) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                BookCoverAssetCache.load(
                    context = context.applicationContext,
                    slug = edition.bookSlug,
                    remoteUrl = edition.coverUrl,
                )
            }
        }
    }

    val isRtlBook = isRtlLanguageCode(edition.language)
    val coverShape = bookHardcoverShape(isRtl = isRtlBook, compact = compact, heroMode = heroMode)
    val hasArt = coverBitmap != null

    // Distinct warm paper for art plates vs refined stone-linen cloth for typographic jackets
    val coverBg = when {
        palette.isDark && hasArt -> Color(0xFF14141A)
        palette.isDark -> Color(0xFF1A1A22)
        hasArt -> Color(0xFFFCFBF8)
        else -> Color(0xFFF1EEE6)
    }
    val borderColor = if (palette.isDark) Color(0xFF2E2E3B) else Color(0xFFD5D2C8)
    val inkPrimary = if (palette.isDark) Color(0xFFF0EEE8) else Color(0xFF141418)
    val inkMuted = if (palette.isDark) Color(0xFF9696A4) else Color(0xFF605E58)

    val shadowDp = when {
        heroMode && !palette.isDark -> 10.dp
        heroMode -> 6.dp
        !compact && !palette.isDark -> 4.dp
        else -> 1.5.dp
    }

    Box(
        modifier = modifier
            .aspectRatio(0.68f)
            .shadow(
                elevation = shadowDp,
                shape = coverShape,
                ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.45f else 0.14f),
                spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.50f else 0.20f),
            )
            .clip(coverShape)
            .background(coverBg)
            .border(0.75.dp, borderColor, coverShape),
    ) {
        if (coverBitmap != null) {
            Image(
                bitmap = coverBitmap!!,
                contentDescription = edition.title,
                contentScale = ContentScale.Crop,
                colorFilter = if (palette.isDark) DarkEtchingColorFilter else null,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // Classic print-press cloth jacket (no nested boxes — pure typographic hierarchy)
            val spinePad = if (compact) 7.dp else 13.dp
            val forePad = if (compact) 5.dp else 10.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (isRtlBook) forePad else spinePad,
                        end = if (isRtlBook) spinePad else forePad,
                        top = if (compact) 6.dp else 12.dp,
                        bottom = if (compact) 6.dp else 11.dp,
                    ),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = if (isRtlBook) Alignment.End else Alignment.Start,
            ) {
                // Fine editorial publisher rule at top of jacket
                Column(
                    verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp),
                    horizontalAlignment = if (isRtlBook) Alignment.End else Alignment.Start,
                ) {
                    Box(
                        modifier = Modifier
                            .width(if (compact) 12.dp else 22.dp)
                            .height(if (compact) 1.dp else 1.5.dp)
                            .background(inkPrimary.copy(alpha = 0.7f)),
                    )
                    Text(
                        text = edition.title,
                        style = TextStyle(
                            fontFamily = if (isRtlBook) LiteraryArabicFontFamily else EditorialSerifFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (heroMode) 15.sp else if (compact) 8.5.sp else 12.sp,
                            lineHeight = if (heroMode) 20.sp else if (compact) 11.sp else 16.sp,
                            color = inkPrimary,
                            textAlign = if (isRtlBook) TextAlign.Right else TextAlign.Left,
                            textDirection = if (isRtlBook) TextDirection.Rtl else TextDirection.Ltr,
                        ),
                        maxLines = if (compact) 3 else 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (!compact) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        horizontalAlignment = if (isRtlBook) Alignment.End else Alignment.Start,
                    ) {
                        Text(
                            text = "M. F. Gülen",
                            fontFamily = uiFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 8.5.sp,
                            color = inkMuted,
                            maxLines = 1,
                        )
                        Text(
                            text = languageDisplayName(edition.language, strings.isEnglish),
                            fontFamily = uiFont,
                            fontSize = 8.sp,
                            color = inkMuted.copy(alpha = 0.78f),
                            maxLines = 1,
                        )
                    }
                } else {
                    Spacer(Modifier.height(1.dp))
                }
            }
        }

        HardcoverSpineCrease(isRtl = isRtlBook, compact = compact, isDark = palette.isDark)
    }
}

@Composable
private fun HardcoverSpineCrease(
    isRtl: Boolean,
    compact: Boolean,
    isDark: Boolean,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val inset = (if (compact) 3.5.dp else 6.5.dp).toPx()
        val spineX = if (isRtl) size.width - inset else inset
        val grooveW = (if (compact) 2.5.dp else 4.dp).toPx()

        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Black.copy(alpha = if (isDark) 0.28f else 0.085f),
                    Color.White.copy(alpha = if (isDark) 0.07f else 0.30f),
                    Color.Transparent,
                ),
                startX = spineX - grooveW,
                endX = spineX + grooveW,
            ),
            topLeft = Offset(spineX - grooveW, 0f),
            size = Size(grooveW * 2f, size.height),
        )
    }
}
