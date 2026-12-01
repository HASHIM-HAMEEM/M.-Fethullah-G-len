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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import com.alnoor.bookapp.ui.theme.LiteraryArabicFontFamily
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Thread-safe in-memory LRU cache of decoded lightweight WebP copperplate covers
 * (480x720, ~25 KB each on disk). Keeps 120Hz Coverflow & shelf scrolling completely jank-free.
 */
private object BookCoverAssetCache {
    private val cache = object : LruCache<String, ImageBitmap>(40) {}

    fun get(slug: String): ImageBitmap? = synchronized(cache) { cache.get(slug) }

    fun load(context: Context, slug: String): ImageBitmap? {
        get(slug)?.let { return it }
        val decoded = runCatching {
            context.assets.open("covers/$slug.webp").use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
        if (decoded != null) {
            synchronized(cache) { cache.put(slug, decoded) }
        }
        return decoded
    }
}

// Smooth luminance-inverting matrix for Full Dark mode:
// Maps warm ivory paper (#FAF9F6 = 250) -> velvet obsidian (#121216 = 18)
// and rich black copperplate ink (#161619 = 22) -> crisp silver-ivory ink (#E8E8EC = 232).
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

/**
 * Museum-grade Monochrome Copperplate Etching 2:3 hardcover book cover.
 * Displays each book's bespoke fine pen-and-ink WebP artwork cleanly without cluttered overlays,
 * adapts seamlessly between Soft White ivory paper and Full Dark inverted obsidian engraving,
 * and adds a tactile Arabic right-edge binding crease + bottom reading progress hairline.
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
    val uiFont = LocalUiFontFamily.current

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

    val coverShape = RoundedCornerShape(
        topStart = if (heroMode) 18.dp else if (compact) 8.dp else 13.dp,
        bottomStart = if (heroMode) 18.dp else if (compact) 8.dp else 13.dp,
        topEnd = if (heroMode) 6.dp else if (compact) 3.dp else 4.dp,
        bottomEnd = if (heroMode) 6.dp else if (compact) 3.dp else 4.dp,
    )

    val paperBg = if (palette.isDark) Color(0xFF121216) else Color(0xFFFAF9F6)
    val borderColor = if (palette.isDark) Color(0xFF282832) else Color(0xFFE3E2DC)
    val inkPrimary = if (palette.isDark) Color(0xFFECEAE4) else Color(0xFF161619)
    val inkMuted = if (palette.isDark) Color(0xFF8C8C96) else Color(0xFF72727A)

    val shadowDp = when {
        heroMode && !palette.isDark -> 18.dp
        heroMode -> 10.dp
        !compact && !palette.isDark -> 6.dp
        else -> 2.dp
    }

    Box(
        modifier = modifier
            .aspectRatio(0.67f)
            .shadow(
                elevation = shadowDp,
                shape = coverShape,
                ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.45f else 0.16f),
                spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.50f else 0.22f),
            )
            .clip(coverShape)
            .background(paperBg)
            .border(
                width = if (heroMode) 1.dp else 0.85.dp,
                color = borderColor,
                shape = coverShape,
            ),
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
            // Instant serene fallback only if an asset hasn't loaded yet
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = book.titleAr,
                    style = TextStyle(
                        fontFamily = LiteraryArabicFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (heroMode) 20.sp else if (compact) 10.sp else 14.sp,
                        lineHeight = if (heroMode) 30.sp else if (compact) 14.sp else 20.sp,
                        color = inkPrimary.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        textDirection = TextDirection.Rtl,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Tactile Arabic Right-Side Hardcover Binding Spine Crease + Subtle Studio Edge Sheen
        Canvas(modifier = Modifier.fillMaxSize()) {
            val spineInset = (if (heroMode) 14.dp else if (compact) 6.dp else 9.dp).toPx()
            val spineX = size.width - spineInset

            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = if (palette.isDark) 0.24f else 0.08f),
                        Color.White.copy(alpha = if (palette.isDark) 0.08f else 0.35f),
                        Color.Transparent,
                    ),
                    startX = spineX - 3.5.dp.toPx(),
                    endX = spineX + 3.5.dp.toPx(),
                ),
                topLeft = Offset(spineX - 3.5.dp.toPx(), 0f),
                size = Size(7.dp.toPx(), size.height),
            )
            drawLine(
                color = borderColor.copy(alpha = if (palette.isDark) 0.75f else 0.85f),
                start = Offset(spineX, 0f),
                end = Offset(spineX, size.height),
                strokeWidth = 0.75.dp.toPx(),
            )
        }

        // Quiet micro corner tag ONLY when meaningful (Volume number or Coming Soon)
        if (!compact && (book.volumeNumber > 0 || !book.isAvailable)) {
            val badgeText = when {
                !book.isAvailable -> strings.comingSoon
                book.volumeNumber > 0 -> strings.volLabel(book.volumeNumber)
                else -> ""
            }
            if (badgeText.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = if (heroMode) 14.dp else 9.dp,
                            end = if (heroMode) 22.dp else 15.dp,
                            top = if (heroMode) 14.dp else 9.dp,
                        ),
                    horizontalArrangement = Arrangement.Start,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(paperBg.copy(alpha = 0.88f))
                            .border(0.75.dp, borderColor, RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.5.dp),
                    ) {
                        Text(
                            text = badgeText,
                            fontFamily = uiFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = if (heroMode) 9.5.sp else 8.sp,
                            letterSpacing = 0.3.sp,
                            color = if (book.isAvailable) inkPrimary else inkMuted,
                        )
                    }
                }
            }
        }

        // Sleek reading progress edge bar along bottom of cover
        if (book.isAvailable && progressFraction > 0.01f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(if (heroMode) 3.5.dp else 2.5.dp)
                    .background(borderColor.copy(alpha = 0.75f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .height(if (heroMode) 3.5.dp else 2.5.dp)
                        .background(inkPrimary),
                )
            }
        }
    }
}
