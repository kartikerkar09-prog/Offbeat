package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import com.example.ui.theme.OffbeatElevated
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object PaletteExtractor {
    private val colorCache = LruCache<String, Color>(120)

    suspend fun extractDominantColor(artworkPath: String?, fallback: Color = OffbeatElevated): Color {
        if (artworkPath.isNullOrBlank()) return fallback
        colorCache.get(artworkPath)?.let { return it }

        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val options = BitmapFactory.Options().apply { inSampleSize = 4 }
                val bmp = BitmapFactory.decodeFile(artworkPath, options) ?: return@runCatching fallback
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
}
