package com.cxencowner.boostgame

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View

/** Crosshair yang bisa diatur: gaya, ukuran, ketebalan, celah, warna, transparansi, titik tengah, outline. */
class CrosshairView(private val ctx: Context) : View(ctx) {
    companion object {
        val STYLES = listOf("Plus", "Plus + Celah", "Titik", "Lingkaran", "Lingkaran + Titik", "Huruf X", "Segitiga T")
        val COLORS = intArrayOf(
            0xFFFF2D4B.toInt(), 0xFF3DF28B.toInt(), 0xFF2EE6FF.toInt(),
            0xFFFFFFFF.toInt(), 0xFFFFC247.toInt(), 0xFFB74DFF.toInt()
        )
    }

    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val o = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; color = 0xFF000000.toInt() }

    private fun line(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, th: Float, outline: Boolean) {
        if (outline) { o.strokeWidth = th + ctx.dpf(2f); c.drawLine(x1, y1, x2, y2, o) }
        c.drawLine(x1, y1, x2, y2, p)
    }

    override fun onDraw(c: Canvas) {
        val style = Prefs.int(ctx, Prefs.CH_STYLE, 1)
        val size = ctx.dpf(Prefs.int(ctx, Prefs.CH_SIZE, 14).toFloat())
        val th = ctx.dpf(Prefs.int(ctx, Prefs.CH_THICK, 2).toFloat())
        val gap = ctx.dpf(Prefs.int(ctx, Prefs.CH_GAP, 4).toFloat())
        val alpha = Prefs.int(ctx, Prefs.CH_OPACITY, 100) * 255 / 100
        val color = Prefs.int(ctx, Prefs.CH_COLOR, COLORS[0])
        val dot = Prefs.bool(ctx, Prefs.CH_DOT, false)
        val outline = Prefs.bool(ctx, Prefs.CH_OUTLINE, true)
        val cx = width / 2f
        val cy = height / 2f
        p.color = color
        p.alpha = alpha
        p.strokeWidth = th
        o.alpha = alpha
        p.style = Paint.Style.STROKE
        o.style = Paint.Style.STROKE

        when (style) {
            0 -> { // plus penuh
                line(c, cx - size, cy, cx + size, cy, th, outline)
                line(c, cx, cy - size, cx, cy + size, th, outline)
            }
            1 -> { // plus dengan celah
                line(c, cx - size, cy, cx - gap, cy, th, outline)
                line(c, cx + gap, cy, cx + size, cy, th, outline)
                line(c, cx, cy - size, cx, cy - gap, th, outline)
                line(c, cx, cy + gap, cx, cy + size, th, outline)
            }
            2 -> { // titik
                p.style = Paint.Style.FILL
                if (outline) { o.style = Paint.Style.FILL; c.drawCircle(cx, cy, th * 1.5f + ctx.dpf(1f), o) }
                c.drawCircle(cx, cy, th * 1.5f, p)
            }
            3, 4 -> { // lingkaran (+ titik)
                if (outline) { o.strokeWidth = th + ctx.dpf(2f); c.drawCircle(cx, cy, size, o) }
                c.drawCircle(cx, cy, size, p)
                if (style == 4) {
                    p.style = Paint.Style.FILL
                    c.drawCircle(cx, cy, th * 1.2f, p)
                }
            }
            5 -> { // X
                val d = size * 0.7f
                line(c, cx - d, cy - d, cx - gap, cy - gap, th, outline)
                line(c, cx + gap, cy + gap, cx + d, cy + d, th, outline)
                line(c, cx + d, cy - d, cx + gap, cy - gap, th, outline)
                line(c, cx - gap, cy + gap, cx - d, cy + d, th, outline)
            }
            else -> { // T (tanpa garis atas)
                line(c, cx - size, cy, cx - gap, cy, th, outline)
                line(c, cx + gap, cy, cx + size, cy, th, outline)
                line(c, cx, cy + gap, cx, cy + size, th, outline)
            }
        }
        if (dot && style != 2 && style != 4) {
            p.style = Paint.Style.FILL
            c.drawCircle(cx, cy, th * 1.1f, p)
        }
    }
}
