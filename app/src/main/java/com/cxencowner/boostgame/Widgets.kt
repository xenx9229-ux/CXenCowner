package com.cxencowner.boostgame

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

/** Saklar kaca: kapsul dengan tombol bulat yang bergeser. */
class GlassToggle(ctx: Context, on: Boolean, private val onChange: (Boolean) -> Unit) : View(ctx) {
    private var checked = on
    private var t = if (on) 1f else 0f
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val r = RectF()

    init {
        isClickable = true
        setOnClickListener { set(!checked, true); onChange(checked) }
    }

    fun set(v: Boolean, animate: Boolean) {
        checked = v
        if (!animate) { t = if (v) 1f else 0f; invalidate(); return }
        ValueAnimator.ofFloat(t, if (v) 1f else 0f).apply {
            duration = 180
            addUpdateListener { t = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    fun isOn() = checked

    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(context.dp(50), context.dp(28))

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        r.set(1f, 1f, w - 1f, h - 1f)
        p.style = Paint.Style.FILL
        p.color = blend(Color.argb(60, 255, 255, 255), withA(Theme.RED, 210), t)
        c.drawRoundRect(r, h / 2, h / 2, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2f
        p.color = Color.argb(110, 255, 255, 255)
        c.drawRoundRect(r, h / 2, h / 2, p)
        p.style = Paint.Style.FILL
        p.color = Color.WHITE
        val rad = h / 2 - context.dpf(4f)
        val cx = h / 2 + (w - h) * t
        c.drawCircle(cx, h / 2, rad, p)
    }

    private fun blend(a: Int, b: Int, f: Float): Int {
        fun m(x: Int, y: Int) = (x + (y - x) * f).toInt()
        return Color.argb(m(Color.alpha(a), Color.alpha(b)), m(Color.red(a), Color.red(b)), m(Color.green(a), Color.green(b)), m(Color.blue(a), Color.blue(b)))
    }
}

fun Context.section(title: String) =
    label(title, 12f, Theme.MUTED, true, true).apply {
        letterSpacing = 0.15f
        setPadding(dp(4), dp(18), 0, dp(8))
    }

/** Satu baris pengaturan dalam kartu kaca: judul + keterangan + saklar. */
fun Context.toggleRow(title: String, desc: String?, ic: Int?, on: Boolean, onChange: (Boolean) -> Unit): LinearLayout =
    LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(6), 0, dp(6))
        if (ic != null) addView(icon(ic, 22, Theme.ORANGE), lin(dp(22), dp(22), 0f, r = dp(12)))
        val col = LinearLayout(this@toggleRow).apply { orientation = LinearLayout.VERTICAL }
        col.addView(label(title, 15f, Theme.TEXT, true))
        if (desc != null) col.addView(label(desc, 11f, Theme.MUTED).apply { setPadding(0, dp(2), 0, 0) })
        addView(col, lin(0, WRAP, 1f))
        addView(GlassToggle(this@toggleRow, on, onChange))
    }

/** Slider berlabel dengan nilai di kanan. */
fun Context.sliderRow(title: String, min: Int, max: Int, value: Int, unit: String = "", onChange: (Int) -> Unit): LinearLayout =
    LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(0, dp(6), 0, dp(2))
        val head = LinearLayout(this@sliderRow).apply { orientation = LinearLayout.HORIZONTAL }
        head.addView(label(title, 13f, Theme.SOFT), lin(0, WRAP, 1f))
        val v = label("$value$unit", 13f, Theme.ORANGE, true)
        head.addView(v)
        addView(head)
        val sb = SeekBar(this@sliderRow).apply {
            this.max = max - min
            progress = value - min
            progressTintList = ColorStateList.valueOf(Theme.RED)
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            progressBackgroundTintList = ColorStateList.valueOf(Color.argb(70, 255, 255, 255))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    v.text = "${p + min}$unit"
                    if (fromUser) onChange(p + min)
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        addView(sb, lin(MATCH, WRAP))
    }

/** Deretan chip kaca yang bisa digulir; satu terpilih. */
fun Context.chipRow(options: List<String>, selected: Int, onSelect: (Int) -> Unit): HorizontalScrollView {
    val sv = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
    val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    val chips = ArrayList<TextView>()
    fun paint(sel: Int) {
        chips.forEachIndexed { i, c ->
            c.background = GlassDrawable(dpf(9f), Theme.RED, if (i == sel) 1 else 0)
            c.setTextColor(if (i == sel) Color.WHITE else Theme.SOFT)
        }
    }
    options.forEachIndexed { i, s ->
        val c = label(s, 12f, Theme.SOFT, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(9), dp(14), dp(9))
            isClickable = true
            setOnClickListener { paint(i); onSelect(i) }
        }
        chips.add(c)
        row.addView(c, lin(WRAP, WRAP, 0f, r = dp(8)))
    }
    paint(selected)
    sv.addView(row)
    return sv
}

fun Context.input(hint: String, value: String, number: Boolean = false, onChange: (String) -> Unit): EditText =
    EditText(this).apply {
        setText(value)
        this.hint = hint
        setHintTextColor(Theme.MUTED)
        setTextColor(Theme.TEXT)
        textSize = 15f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        inputType = if (number) InputType.TYPE_CLASS_NUMBER else InputType.TYPE_CLASS_TEXT
        isSingleLine = true
        background = GlassDrawable(dpf(10f), Theme.RED, 2)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) { onChange(s?.toString() ?: "") }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
    }

/** Kartu kaca vertikal. */
fun Context.card(cut: Int = 18, accent: Int = Theme.RED, mode: Int = 0): LinearLayout =
    glassBox(cut, accent, mode, 14).apply { orientation = LinearLayout.VERTICAL }

fun Context.toast(s: String) = android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_LONG).show()

fun Context.copyText(label: String, text: String) {
    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    cm.setPrimaryClip(android.content.ClipData.newPlainText(label, text))
}
