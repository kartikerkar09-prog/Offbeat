package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import com.example.ui.theme.OffbeatElevated
import com.example.ui.theme.OffbeatGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

data class CoverPaletteColors(
    val primary: Color,
    val secondary: Color,
)

object PaletteExtractor {
    private val colorCache = LruCache<String, Color>(120)
    private val dualCache = LruCache<String, CoverPaletteColors>(120)

    suspend fun extractDominantColor(
        artworkPath: String?,
        fallback: Color = OffbeatElevated,
        context: Context? = null,
    ): Color {
        if (artworkPath.isNullOrBlank()) return fallback
        colorCache.get(artworkPath)?.let { return it }

        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val bmp = decodeSampledBitmap(artworkPath, context) ?: return@runCatching fallback
                val palette = Palette.from(bmp).generate()
                bmp.recycle()
                val argb = palette.getDarkVibrantColor(
                    palette.getVibrantColor(
                        palette.getDarkMutedColor(
                            palette.getDominantColor(0xFF282828.toInt())
                        )
                    )
                )
                Color(argb)
            }.getOrDefault(fallback)
        }

        colorCache.put(artworkPath, extracted)
        return extracted
    }

    suspend fun extractCoverColors(
        artworkPath: String?,
        fallbackPrimary: Color = OffbeatGreen,
        fallbackSecondary: Color = Color(0xFF00F0FF),
        context: Context? = null,
    ): CoverPaletteColors {
        if (artworkPath.isNullOrBlank()) {
            return CoverPaletteColors(fallbackPrimary, fallbackSecondary)
        }
        dualCache.get(artworkPath)?.let { return it }

        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val bmp = decodeSampledBitmap(artworkPath, context)
                    ?: return@runCatching CoverPaletteColors(fallbackPrimary, fallbackSecondary)
                val palette = Palette.from(bmp).generate()
                bmp.recycle()

                val dom = palette.getDominantColor(0xFF1DB954.toInt())
                val vibrant = palette.getVibrantColor(
                    palette.getLightVibrantColor(
                        palette.getDarkVibrantColor(dom)
                    )
                )
                val secondaryArgb = palette.getLightVibrantColor(
                    palette.getDarkVibrantColor(
                        palette.getMutedColor(dom)
                    )
                )
                val primary = Color(vibrant)
                val secondary = if (secondaryArgb != vibrant) {
                    Color(secondaryArgb)
                } else {
                    Color(
                        red = ((primary.red * 0.65f) + 0.25f).coerceIn(0f, 1f),
                        green = ((primary.green * 0.72f) + 0.18f).coerceIn(0f, 1f),
                        blue = ((primary.blue * 0.85f) + 0.22f).coerceIn(0f, 1f),
                        alpha = 1f,
                    )
                }
                CoverPaletteColors(primary = primary, secondary = secondary)
            }.getOrDefault(CoverPaletteColors(fallbackPrimary, fallbackSecondary))
        }

        dualCache.put(artworkPath, extracted)
        return extracted
    }

    private fun decodeSampledBitmap(path: String, context: Context?): Bitmap? {
        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
        if (path.startsWith("https://") || path.startsWith("http://")) {
            val safeUrl = if (path.startsWith("http://")) "https://${path.removePrefix("http://")}" else path
            var conn: HttpURLConnection? = null
            return try {
                conn = (URL(safeUrl).openConnection() as? HttpURLConnection)?.apply {
                    connectTimeout = 4000
                    readTimeout = 4000
                    setRequestProperty("User-Agent", "Offbeat/1.0")
                    instanceFollowRedirects = true
                }
                if (conn != null && conn.responseCode in 200..299) {
                    conn.inputStream.use { stream: InputStream ->
                        BitmapFactory.decodeStream(stream, null, opts)
                    }
                } else null
            } catch (_: Exception) {
                null
            } finally {
                conn?.disconnect()
            }
        }
        if ((path.startsWith("content://") || path.startsWith("file://")) && context != null) {
            return runCatching {
                context.contentResolver.openInputStream(Uri.parse(path))?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                }
            }.getOrNull()
        }
        val cleanPath = if (path.startsWith("file://")) path.removePrefix("file://") else path
        return BitmapFactory.decodeFile(cleanPath, opts)
    }
}
