package de.grokbotgames.kachel.util

import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import java.util.concurrent.ConcurrentHashMap

object ColorFromIcon {
    private val cache = ConcurrentHashMap<String, Long>()

    fun of(key: String, drawable: Drawable?, fallback: Long): Long {
        cache[key]?.let { return it }
        val color = extract(drawable) ?: fallback
        cache[key] = color
        return color
    }

    fun cachedOrNull(key: String): Long? = cache[key]

    private fun extract(drawable: Drawable?): Long? {
        if (drawable == null) return null
        return runCatching {
            val bmp = if (drawable is BitmapDrawable && drawable.bitmap != null) {
                drawable.bitmap
            } else {
                drawable.toBitmap(48, 48)
            }
            val palette = Palette.from(bmp).clearFilters().generate()
            val swatch = palette.vibrantSwatch
                ?: palette.dominantSwatch
                ?: palette.mutedSwatch
                ?: return@runCatching null
            0xFF000000L or (swatch.rgb.toLong() and 0xFFFFFF)
        }.getOrNull()
    }
}

fun Long.toComposeColor(alpha: Float = 1f): Color {
    val a = (this shr 24) and 0xFF
    val r = (this shr 16) and 0xFF
    val g = (this shr 8) and 0xFF
    val b = this and 0xFF
    return Color(
        red = r / 255f,
        green = g / 255f,
        blue = b / 255f,
        alpha = (a / 255f) * alpha,
    )
}
