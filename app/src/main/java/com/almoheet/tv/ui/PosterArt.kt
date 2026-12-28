package com.almoheet.tv.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.util.LruCache
import com.almoheet.tv.model.MediaItem

/**
 * Poster art drawn locally, one look per title.
 *
 * Cards used to share one remote photo, so a grid read as one duplicated card. The art is
 * gradient + the item's own number (or its first letter when the title has no number), so
 * «مرايا 95» and «مرايا 96» are visibly different even though they share a letter.
 * No title text: the card already prints it under the poster.
 */
object PosterArt {

    private const val W = 480
    private const val H = 200
    private val cache = LruCache<String, Bitmap>(48)

    fun of(context: Context, item: MediaItem): BitmapDrawable {
        val key = item.title.trim()
        val bmp = cache.get(key) ?: build(item).also { cache.put(key, it) }
        return BitmapDrawable(context.resources, bmp)
    }

    private fun build(item: MediaItem): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val tints = arrayOf(
            intArrayOf(0xFF6E1220.toInt(), 0xFF14080B.toInt()),
            intArrayOf(0xFF8A1424.toInt(), 0xFF1A0A0E.toInt()),
            intArrayOf(0xFF10352F.toInt(), 0xFF07110F.toInt()),
            intArrayOf(0xFF1D2A3A.toInt(), 0xFF090D14.toInt()),
            intArrayOf(0xFF3A1430.toInt(), 0xFF120711.toInt()),
            intArrayOf(0xFF4A3210.toInt(), 0xFF140E05.toInt())
        )
        val h = item.title.hashCode()
        val pair = tints[((h xor (h ushr 16)) and 0x7FFFFFFF) % tints.size]
        val bg = Paint(Paint.ANTI_ALIAS_FLAG)
        bg.shader = LinearGradient(0f, 0f, W.toFloat(), H.toFloat(), pair[0], pair[1], Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bg)

        val ring = Paint(Paint.ANTI_ALIAS_FLAG)
        ring.style = Paint.Style.STROKE
        ring.strokeWidth = 3f
        ring.color = Color.parseColor("#22FFFFFF")
        c.drawCircle(W * 0.85f, H * 0.18f, H * 0.50f, ring)
        c.drawCircle(W * 0.12f, H * 1.02f, H * 0.46f, ring)

        // Main mark: the item's number when the title carries one, otherwise its first letter.
        val mark = Regex("\\d+").find(item.title)?.value ?: item.title.trim().take(1)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.parseColor("#F2F4F4F6")
        paint.typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        paint.textAlign = Paint.Align.CENTER
        // Fit the mark inside the frame instead of clipping it.
        var size = H * 0.62f
        paint.textSize = size
        while (paint.measureText(mark) > W * 0.55f && size > 24f) {
            size -= 4f
            paint.textSize = size
        }
        val metrics = paint.fontMetrics
        val baseline = H / 2f - (metrics.ascent + metrics.descent) / 2f
        c.drawText(mark, W / 2f, baseline, paint)

        val accent = Paint(Paint.ANTI_ALIAS_FLAG)
        accent.color = Color.parseColor("#E0253B")
        c.drawRect(0f, H - 5f, W.toFloat(), H.toFloat(), accent)

        return bmp
    }
}
