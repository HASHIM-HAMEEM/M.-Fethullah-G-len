package com.alnoor.bookapp.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RectF
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.alnoor.bookapp.R
import com.alnoor.bookapp.domain.model.BookSummary
import java.io.File
import java.io.FileOutputStream

/**
 * Generates and shares a collector's-edition 1080x1350 (4:5) monochrome editorial quote card
 * featuring the book's copperplate etching emblem, Noto Naskh Arabic RTL typography,
 * subtle architectural border, and book/author attribution.
 */
object QuoteCardSharer {

    fun shareQuoteCard(
        context: Context,
        book: BookSummary,
        chapterTitle: String,
        quoteText: String,
        isDark: Boolean,
    ) {
        val width = 1080
        val height = 1350
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgColor = if (isDark) Color.parseColor("#0D0D11") else Color.parseColor("#FAF9F6")
        val inkPrimary = if (isDark) Color.parseColor("#ECEAE4") else Color.parseColor("#161619")
        val inkMuted = if (isDark) Color.parseColor("#8A8A94") else Color.parseColor("#6E6E76")
        val ruleColor = if (isDark) Color.parseColor("#2A2A34") else Color.parseColor("#DFDED8")

        canvas.drawColor(bgColor)

        // Hairline editorial double frame
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = ruleColor
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 28f, 28f, borderPaint)

        // Centered miniature copperplate cover emblem at top of card
        var contentTop = 120f
        val coverBmp = runCatching {
            context.assets.open("covers/${book.slug}.webp").use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
        if (coverBmp != null) {
            val coverW = 148f
            val coverH = 222f
            val left = (width - coverW) * 0.5f
            val top = 96f
            val dst = RectF(left, top, left + coverW, top + coverH)
            val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            if (isDark) {
                imgPaint.colorFilter = ColorMatrixColorFilter(
                    ColorMatrix(
                        floatArrayOf(
                            -0.938f, 0f, 0f, 0f, 252.5f,
                            0f, -0.938f, 0f, 0f, 252.5f,
                            0f, 0f, -0.930f, 0f, 253.5f,
                            0f, 0f, 0f, 1f, 0f,
                        )
                    )
                )
            }
            canvas.drawBitmap(coverBmp, null, dst, imgPaint)
            canvas.drawRoundRect(dst, 10f, 10f, borderPaint)
            coverBmp.recycle()
            contentTop = top + coverH + 56f
        }

        val naskhTypeface = ResourcesCompat.getFont(context, R.font.noto_naskh_arabic_regular)
        val uiArTypeface = ResourcesCompat.getFont(context, R.font.readex_pro_semibold)

        // Trim extremely long paragraphs gracefully for readable card presentation
        val cleaned = quoteText.trim()
        val displayQuote = if (cleaned.length > 420) cleaned.take(416).trimEnd() + "…" else cleaned
        val quoteFontSize = when {
            displayQuote.length < 140 -> 48f
            displayQuote.length < 260 -> 42f
            else -> 36f
        }

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = quoteFontSize
            typeface = naskhTypeface
        }

        val textWidth = width - 208
        val quoteLayout = StaticLayout.Builder
            .obtain("« $displayQuote »", 0, displayQuote.length + 4, textPaint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(16f, 1.35f)
            .setIncludePad(false)
            .build()

        val footerTop = height - 245f
        val availableH = (footerTop - contentTop).coerceAtLeast(240f)
        val quoteY = contentTop + ((availableH - quoteLayout.height) * 0.45f).coerceAtLeast(0f)

        canvas.save()
        canvas.translate(104f, quoteY)
        quoteLayout.draw(canvas)
        canvas.restore()

        // Delicate horizontal divider rule above attribution footer
        val ruleY = footerTop + 26f
        canvas.drawLine(width * 0.36f, ruleY, width * 0.64f, ruleY, borderPaint)

        // Book Title & Author Attribution
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 31f
            typeface = uiArTypeface
            textAlign = Paint.Align.CENTER
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkMuted
            textSize = 24f
            typeface = naskhTypeface
            textAlign = Paint.Align.CENTER
        }

        canvas.drawText(book.titleAr, width * 0.5f, ruleY + 62f, titlePaint)
        val sub = if (chapterTitle.isNotBlank()) "${book.authorAr}  ·  $chapterTitle" else book.authorAr
        val safeSub = if (sub.length > 58) sub.take(56) + "…" else sub
        canvas.drawText(safeSub, width * 0.5f, ruleY + 108f, metaPaint)

        // Persist into cache & launch Android share sheet via FileProvider
        val dir = File(context.cacheDir, "shared_quotes").apply { mkdirs() }
        val file = File(dir, "gulen_quote_${System.currentTimeMillis()}.png")
        // Keep cache clean
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(5)?.forEach { it.delete() }
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bmp.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "${book.titleAr} — ${book.authorAr}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, book.titleAr))
    }
}
