package com.example.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.WrappedStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WrappedPosterExporter {

    suspend fun savePosterToGallery(context: Context, stats: WrappedStats): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = renderPosterBitmap(context, stats)
                val filename = "OffBeat_Wrapped_${System.currentTimeMillis()}.png"
                val savedPath = writeBitmapToGallery(context, bitmap, filename)
                bitmap.recycle()
                savedPath
            }
        }

    suspend fun saveReceiptToGallery(
        context: Context,
        stats: WrappedStats,
        handle: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderListeningReceiptBitmap(stats, handle)
            val filename = "OffBeat_Receipt_${System.currentTimeMillis()}.png"
            val savedPath = writeBitmapToGallery(context, bitmap, filename)
            bitmap.recycle()
            savedPath
        }
    }

    suspend fun shareListeningReceipt(
        context: Context,
        stats: WrappedStats,
        handle: String,
    ): Result<Intent> = withContext(Dispatchers.IO) {
        runCatching {
            val sharesDir = File(context.cacheDir, "wrapped_shares").apply { mkdirs() }
            sharesDir.listFiles()
                ?.sortedByDescending { it.lastModified() }
                ?.drop(8)
                ?.forEach { it.delete() }

            val file = File(sharesDir, "offbeat_receipt_${System.currentTimeMillis()}.png")
            val bitmap = renderListeningReceiptBitmap(stats, handle)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()

            val authority = "${context.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(context, authority, file)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "My Offbeat Listening Receipt")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "My Offbeat Wrapped Receipt • @${handle.ifBlank { "guest" }} (${stats.totalMinutes} min)",
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            Intent.createChooser(sendIntent, "Share Offbeat Listening Receipt")
        }
    }

    private fun writeBitmapToGallery(context: Context, bitmap: Bitmap, filename: String): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/OffBeat")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create MediaStore image entry")
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Pictures/OffBeat/$filename"
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "OffBeat",
            ).apply { mkdirs() }
            val file = File(dir, filename)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            file.absolutePath
        }
    }

    private fun renderListeningReceiptBitmap(stats: WrappedStats, handle: String): Bitmap {
        val width = 1080
        val height = 1680
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(Color.parseColor("#0B321E"), Color.parseColor("#121212"), Color.parseColor("#160E24")),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Receipt paper card
        val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#181818")
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1DB954")
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        val cardRect = RectF(72f, 96f, width - 72f, height - 96f)
        canvas.drawRoundRect(cardRect, 36f, 36f, paperPaint)
        canvas.drawRoundRect(cardRect, 36f, 36f, borderPaint)

        val monoBold = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        val monoReg = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)

        val greenHdrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1DB954")
            textSize = 48f
            typeface = monoBold
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 36f
            typeface = monoBold
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B3B3B3")
            textSize = 27f
            typeface = monoReg
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2E2E2E")
            strokeWidth = 3f
        }

        val cleanHandle = "@${handle.ifBlank { "guest" }}"
        val dateLabel = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())

        canvas.drawText("OFFBEAT RECEIPT", 128f, 198f, greenHdrPaint)
        canvas.drawText("${stats.timeRange.label.uppercase()}  •  $dateLabel", 128f, 252f, metaPaint)
        canvas.drawText("SONIC PASS: $cleanHandle", 128f, 300f, titlePaint)
        canvas.drawText("VIBE: ${stats.soundStatusVibe.uppercase()}", 128f, 346f, metaPaint)

        canvas.drawLine(128f, 392f, width - 128f, 392f, dividerPaint)

        canvas.drawText("QTY   TRACK", 128f, 444f, metaPaint)
        canvas.drawText("PLAYS", width - 235f, 444f, metaPaint)

        var rowY = 516f
        stats.topSongs.take(5).forEachIndexed { idx, song ->
            canvas.drawText("0${idx + 1}    ${truncateText(song.title, 22)}", 128f, rowY, titlePaint)
            canvas.drawText("${song.playCount}x", width - 220f, rowY, greenHdrPaint.apply { textSize = 34f })
            canvas.drawText("      ${truncateText(song.artist, 28)}", 128f, rowY + 38f, metaPaint)
            rowY += 120f
        }

        canvas.drawLine(128f, 1140f, width - 128f, 1140f, dividerPaint)

        canvas.drawText("TOTAL MINUTES", 128f, 1210f, metaPaint)
        canvas.drawText("%,d MIN".format(stats.totalMinutes), width - 350f, 1210f, titlePaint)

        canvas.drawText("LISTENING AGE", 128f, 1272f, metaPaint)
        canvas.drawText("${stats.listeningAge} YRS", width - 350f, 1272f, titlePaint)

        canvas.drawText("TOP GENRE", 128f, 1334f, metaPaint)
        canvas.drawText(truncateText(stats.topGenre.uppercase(), 16), width - 420f, 1334f, titlePaint)

        canvas.drawLine(128f, 1388f, width - 128f, 1388f, dividerPaint)

        // Barcode decoration at bottom of receipt
        val barPaint = Paint().apply { color = Color.WHITE }
        var bx = 148f
        val widths = intArrayOf(6, 12, 4, 10, 6, 16, 4, 8, 12, 4, 14, 6, 8, 12, 4, 10, 6, 16, 4, 8)
        while (bx < width - 160f) {
            val w = widths[((bx.toInt()) % widths.size)].toFloat()
            canvas.drawRect(bx, 1425f, bx + w, 1495f, barPaint)
            bx += w + 10f
        }

        canvas.drawText("YOUR MUSIC, COMPLETELY OFF-GRID", 185f, 1545f, metaPaint)
        return bmp
    }

    private fun renderPosterBitmap(context: Context, stats: WrappedStats): Bitmap {
        val width = 1080
        val height = 1620
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Background gradient
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#0B3D24"),
                    Color.parseColor("#121212"),
                    Color.parseColor("#1E0938"),
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle decorative green glow circle
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(42, 29, 185, 84)
        }
        canvas.drawCircle(width * 0.85f, height * 0.14f, 260f, glowPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 68f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val greenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1DB954")
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B3B3B3")
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B3B3B3")
            textSize = 26f
        }

        // Header
        canvas.drawText("OFFBEAT WRAPPED", 80f, 120f, greenPaint)
        canvas.drawText(stats.timeRange.label, 80f, 195f, titlePaint)

        // Top artwork card
        val topSong = stats.topSongs.firstOrNull()
        val artBmp = loadArtworkBitmap(context, topSong?.artworkPath)
        val artRect = RectF(80f, 250f, 440f, 610f)
        if (artBmp != null) {
            canvas.drawBitmap(artBmp, null, artRect, null)
            artBmp.recycle()
        }

        // Minutes listened & top artist next to art
        canvas.drawText("MINUTES LISTENED", 480f, 300f, labelPaint)
        val bigNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1DB954")
            textSize = 86f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("%,d".format(stats.totalMinutes), 480f, 390f, bigNumPaint)

        canvas.drawText("TOP ARTIST", 480f, 465f, labelPaint)
        val topArtistName = truncateText(stats.topArtists.firstOrNull()?.artist ?: "—", 18)
        canvas.drawText(topArtistName, 480f, 515f, bodyPaint)

        canvas.drawText("TOP GENRE • STREAK", 480f, 575f, labelPaint)
        canvas.drawText("${truncateText(stats.topGenre, 12)} • ${stats.longestStreakDays}d", 480f, 620f, subPaint)

        // Top Song Highlight
        canvas.drawText("#1 SONG", 80f, 700f, labelPaint)
        val topSongTitle = truncateText(topSong?.title ?: "—", 28)
        val topSongMeta = if (topSong != null) "${topSong.artist} • ${topSong.playCount} plays" else ""
        canvas.drawText(topSongTitle, 80f, 750f, bodyPaint.apply { textSize = 42f })
        canvas.drawText(topSongMeta, 80f, 795f, subPaint)

        // Top 5 Songs List
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 24, 24, 24)
        }
        canvas.drawRoundRect(RectF(64f, 845f, width - 64f, 1445f), 28f, 28f, cardPaint)
        canvas.drawText("TOP 5 SONGS", 96f, 910f, greenPaint.apply { textSize = 28f })

        val rowTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rankPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1DB954")
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        stats.topSongs.take(5).forEachIndexed { index, song ->
            val y = 985f + index * 92f
            canvas.drawText("${index + 1}", 96f, y, rankPaint)
            canvas.drawText(truncateText(song.title, 26), 156f, y, rowTitlePaint)
            canvas.drawText(
                "${truncateText(song.artist, 22)} • ${song.playCount} plays",
                156f,
                y + 34f,
                subPaint,
            )
        }

        // Footer
        canvas.drawText("Your music, completely off-grid  •  OffBeat", 80f, 1540f, subPaint)
        return bmp
    }

    private fun loadArtworkBitmap(context: Context, artworkPath: String?): Bitmap? {
        if (!artworkPath.isNullOrBlank()) {
            val fileBmp = runCatching { BitmapFactory.decodeFile(artworkPath) }.getOrNull()
            if (fileBmp != null) return fileBmp
        }
        return runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_vinyl_placeholder)
        }.getOrNull()
    }

    private fun truncateText(text: String, maxChars: Int): String {
        return if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"
    }
}
