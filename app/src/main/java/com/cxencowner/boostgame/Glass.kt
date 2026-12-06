package com.cxencowner.boostgame

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

object Theme {
    val BASE = Color.parseColor("#07070B")
    val RED = Color.parseColor("#FF2D4B")
    val ORANGE = Color.parseColor("#FF8A1F")
    val PURPLE = Color.parseColor("#6A2BFF")
    val CYAN = Color.parseColor("#2EE6FF")
    val TEXT = Color.parseColor("#F2F2F6")
    val SOFT = Color.parseColor("#D3D3DC")
    val MUTED = Color.parseColor("#9A9AAB")
    val GOOD = Color.parseColor("#3DF28B")
    val WARN = Color.parseColor("#FFC247")
    val BAD = Color.parseColor("#FF5470")
}

fun withA(color: Int, a: Int): Int = Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()
fun Context.dpf(v: Float): Float = v * resources.displayMetrics.density

fun lin(w: Int = MATCH, h: Int = WRAP, weight: Float = 0f, l: Int = 0, t: Int = 0, r: Int = 0, b: Int = 0) =
    LinearLayout.LayoutParams(w, h, weight).apply { setMargins(l, t, r, b) }

/**
 * Latar kaca bersudut potong ala ROG.
 * mode: 0 kaca, 1 utama (merah-oranye), 2 kaca gelap, 3 merah gelap, 4 kaca berwarna aksen.
 */
class GlassDrawable(
    private val cut: Float,
    private val accent: Int = Theme.RED,
    private val mode: Int = 0,
    private val oval: Boolean = false
) : Drawable() {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gloss = Paint(Paint.ANTI_ALIAS_FLAG)
    private val press = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(46, 255, 255, 255) }
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f }
    private val shine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 2f; strokeCap = Paint.Cap.ROUND
    }
    private val path = Path()
    private var w = 0f
    private var h = 0f
    private var cc = 0f
    private var ss = 0f
    private var pressed = false

    override fun onBoundsChange(b: Rect) {
        w = b.width() - 2f
        h = b.height() - 2f
        if (w <= 2f || h <= 2f) return
        path.reset()
        if (oval) {
            path.addOval(0f, 0f, w, h, Path.Direction.CW)
            cc = 0f; ss = 0f
        } else {
            cc = min(cut, min(w, h) / 2.2f)
            ss = cc * 0.4f
            path.moveTo(cc, 0f); path.lineTo(w - ss, 0f); path.lineTo(w, ss)
            path.lineTo(w, h - cc); path.lineTo(w - cc, h); path.lineTo(ss, h)
            path.lineTo(0f, h - ss); path.lineTo(0f, cc); path.close()
        }
        val t = Shader.TileMode.CLAMP
        fill.shader = when (mode) {
            1 -> LinearGradient(0f, 0f, w, h, withA(accent, 235), withA(Theme.ORANGE, 225), t)
            2 -> LinearGradient(0f, 0f, 0f, h, Color.argb(190, 10, 10, 15), Color.argb(150, 18, 18, 26), t)
            3 -> LinearGradient(0f, 0f, 0f, h, Color.argb(240, 122, 18, 32), Color.argb(240, 74, 10, 20), t)
            4 -> LinearGradient(0f, 0f, 0f, h, withA(accent, 78), withA(accent, 24), t)
            else -> LinearGradient(0f, 0f, 0f, h, Color.argb(56, 255, 255, 255), Color.argb(16, 255, 255, 255), t)
        }
        gloss.shader = LinearGradient(0f, 0f, 0f, h * 0.5f, Color.argb(if (mode == 1) 60 else 40, 255, 255, 255), Color.TRANSPARENT, t)
        edge.shader = LinearGradient(
            0f, 0f, w, h,
            intArrayOf(Color.argb(215, 255, 255, 255), Color.argb(34, 255, 255, 255), withA(accent, 190)),
            floatArrayOf(0f, 0.55f, 1f), t
        )
        shine.shader = LinearGradient(
            cc, 0f, max(w - ss, cc + 1f), 0f,
            intArrayOf(Color.TRANSPARENT, Color.argb(190, 255, 255, 255), Color.TRANSPARENT), null, t
        )
    }

    override fun draw(canvas: Canvas) {
        if (w <= 2f || h <= 2f) return
        val b = bounds
        canvas.save()
        canvas.translate(b.left + 1f, b.top + 1f)
        canvas.drawPath(path, fill)
        canvas.save()
        canvas.clipPath(path)
        canvas.drawRect(0f, 0f, w, h * 0.5f, gloss)
        if (pressed) canvas.drawPath(path, press)
        canvas.restore()
        canvas.drawPath(path, edge)
        if (!oval) canvas.drawLine(cc, 1.5f, max(w - ss, cc + 1f), 1.5f, shine)
        canvas.restore()
    }

    override fun isStateful(): Boolean = true
    override fun onStateChange(state: IntArray): Boolean {
        val p = state.contains(android.R.attr.state_pressed)
        if (p != pressed) {
            pressed = p
            invalidateSelf()
            return true
        }
        return false
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
    @Suppress("DEPRECATION")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** Latar aurora bergerak (merah, oranye, ungu) dengan garis diagonal tipis ala ROG. */
class AuroraView(ctx: Context) : View(ctx) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stripe = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(11, 255, 255, 255); strokeWidth = 1f; style = Paint.Style.STROKE
    }
    private val stripes = Path()
    private val shaders = arrayOfNulls<RadialGradient>(3)
    private val colors = intArrayOf(Theme.RED, Theme.ORANGE, Theme.PURPLE)
    private val pos = arrayOf(floatArrayOf(0.12f, 0.08f), floatArrayOf(0.98f, 0.48f), floatArrayOf(0.22f, 1.0f))
    private var radius = 1f
    private var t = 0f
    private val anim = ValueAnimator.ofFloat(0f, (2 * Math.PI).toFloat()).apply {
        duration = 18000
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { t = it.animatedValue as Float; invalidate() }
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); anim.start() }
    override fun onDetachedFromWindow() { anim.cancel(); super.onDetachedFromWindow() }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        radius = max(w, h) * 0.62f
        for (i in 0..2) {
            shaders[i] = RadialGradient(0f, 0f, radius, withA(colors[i], if (i == 2) 90 else 105), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        stripes.reset()
        var x = -h
        while (x < w) {
            stripes.moveTo(x.toFloat(), h.toFloat())
            stripes.lineTo((x + h).toFloat(), 0f)
            x += 30
        }
    }

    override fun onDraw(c: Canvas) {
        c.drawColor(Theme.BASE)
        val w = width.toFloat()
        val h = height.toFloat()
        for (i in 0..2) {
            val px = w * (pos[i][0] + 0.08f * sin(t + i * 2.1f))
            val py = h * (pos[i][1] + 0.06f * cos(t * 0.8f + i))
            c.save()
            c.translate(px, py)
            paint.shader = shaders[i]
            c.drawCircle(0f, 0f, radius, paint)
            c.restore()
        }
        c.drawPath(stripes, stripe)
    }
}

// ------------------------------------------------------------------ helper UI

fun Context.label(s: String, sp: Float, color: Int = Theme.TEXT, bold: Boolean = false, caps: Boolean = false) =
    TextView(this).apply {
        text = if (caps) s.uppercase() else s
        textSize = sp
        setTextColor(color)
        typeface = if (bold) Typeface.create("sans-serif-condensed", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
        if (bold) letterSpacing = 0.05f
        includeFontPadding = false
    }

fun Context.glassBox(cut: Int = 16, accent: Int = Theme.RED, mode: Int = 0, pad: Int = 14) =
    LinearLayout(this).apply {
        background = GlassDrawable(dpf(cut.toFloat()), accent, mode)
        setPadding(dp(pad), dp(pad), dp(pad), dp(pad))
    }

fun Context.glassButton(text: String, primary: Boolean = false, accent: Int = Theme.RED, onClick: () -> Unit) =
    label(text, 13f, Theme.TEXT, true, true).apply {
        gravity = Gravity.CENTER
        letterSpacing = 0.1f
        background = GlassDrawable(dpf(10f), accent, if (primary) 1 else 0)
        setPadding(dp(18), dp(11), dp(18), dp(11))
        isClickable = true
        setOnClickListener { onClick() }
    }

fun Context.icon(res: Int, sizeDp: Int, tint: Int? = null) = ImageView(this).apply {
    setImageResource(res)
    if (tint != null) setColorFilter(tint)
    layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
}
