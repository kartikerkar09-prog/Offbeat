package com.example.ui.screens

import android.content.ContentValues
import android.content.Context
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
import com.example.R
import com.example.data.model.WrappedStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object WrappedPosterExporter {

    suspend fun savePosterToGallery(context: Context, stats: WrappedStats): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = renderPosterBitmap(context, stats)
                val filename = "OffBeat_Wrapped_${System.currentTimeMillis()}.png"

                val savedPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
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

                bitmap.recycle()
                savedPath
            }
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
