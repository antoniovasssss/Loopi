package com.antoniovass.loopi.ui.report

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.antoniovass.loopi.data.DataStats
import com.antoniovass.loopi.data.WeekReport
import com.antoniovass.loopi.data.WeeklyReport
import java.io.File
import java.io.FileOutputStream

/** Draws the shareable "My week on Loopi" image (1080×1350, good for Instagram, LinkedIn, WhatsApp). */
object ShareCard {

    private const val W = 1080
    private const val H = 1350

    private val INK = Color.rgb(11, 14, 20)
    private val CARD = Color.rgb(20, 25, 37)
    private val TRACK = Color.rgb(37, 45, 63)
    private val WHITE = Color.rgb(242, 244, 248)
    private val MUTED = Color.rgb(139, 147, 167)
    private val MINT = Color.rgb(79, 227, 193)
    private val CORAL = Color.rgb(255, 107, 107)

    fun render(report: WeekReport): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(INK)

        val bold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        fun paint(color: Int, size: Float, isBold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                textSize = size
                typeface = if (isBold) bold else Typeface.DEFAULT
                textAlign = align
            }

        val left = 90f
        // Header
        c.drawText("My week on Loopi", left, 160f, paint(WHITE, 64f, true))
        c.drawText(report.rangeLabel, left, 225f, paint(MUTED, 38f))

        // Big number
        c.drawText(WeeklyReport.formatDuration(report.totalSeconds), left, 400f, paint(WHITE, 150f, true))
        c.drawText("on Shorts, Reels & TikTok", left, 465f, paint(MUTED, 38f))

        val change = report.changePercent
        val changeText = when {
            change == null -> "My first week with Loopi"
            change < 0 -> "↓ ${-change}% less than last week"
            change > 0 -> "↑ $change% more than last week"
            else -> "Same as last week"
        }
        c.drawText(changeText, left, 540f, paint(if (change != null && change > 0) CORAL else MINT, 44f, true))

        // Bars
        val chartTop = 610f
        val chartBottom = 900f
        val maxSeconds = maxOf(report.days.maxOf { it.seconds }, report.dailyLimitMinutes * 60, 60)
        val slot = (W - 2 * left) / 7f
        val barW = slot * 0.56f
        report.days.forEachIndexed { i, d ->
            val x = left + slot * i + (slot - barW) / 2
            val h = (chartBottom - chartTop) * d.seconds / maxSeconds
            val over = d.seconds > report.dailyLimitMinutes * 60
            c.drawRoundRect(RectF(x, chartTop, x + barW, chartBottom), 18f, 18f, Paint().apply { color = TRACK })
            if (h > 0) {
                c.drawRoundRect(
                    RectF(x, chartBottom - maxOf(h, 24f), x + barW, chartBottom), 18f, 18f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (over) CORAL else MINT },
                )
            }
            c.drawText(
                d.date.dayOfWeek.name.take(1), x + barW / 2, chartBottom + 55f,
                paint(if (i == 6) WHITE else MUTED, 34f, i == 6, Paint.Align.CENTER),
            )
        }

        // Stat tiles
        val stats = listOf(
            "${report.totalSwipes}" to "swipes",
            "${report.daysUnderLimit}/7" to "days under limit",
            "≈ ${DataStats.format(report.dataMb)}" to "data on feeds",
        )
        val tileTop = 1010f
        val tileW = (W - 2 * left - 2 * 24f) / 3
        stats.forEachIndexed { i, (value, label) ->
            val x = left + i * (tileW + 24f)
            c.drawRoundRect(RectF(x, tileTop, x + tileW, tileTop + 170f), 32f, 32f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CARD })
            c.drawText(value, x + tileW / 2, tileTop + 82f, paint(WHITE, 48f, true, Paint.Align.CENTER))
            c.drawText(label, x + tileW / 2, tileTop + 132f, paint(MUTED, 28f, false, Paint.Align.CENTER))
        }

        // Footer
        c.drawText("Loopi", left, 1280f, paint(MINT, 46f, true))
        c.drawText("Break the scroll loop", W - left, 1280f, paint(MUTED, 32f, false, Paint.Align.RIGHT))
        return bmp
    }

    /** Saves the image and opens Android's share sheet. */
    fun share(context: Context, report: WeekReport) {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "loopi_week.png")
        FileOutputStream(file).use { render(report).compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "My week on Loopi 📵 Breaking the scroll loop.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Share your week").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
