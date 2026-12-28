package com.almoheet.tv.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.almoheet.tv.R

/**
 * One settings row that behaves like a real TV control.
 *
 * Right side (RTL start): the row title.
 * Left side: either a value chip that the D-pad cycles left/right, or a switch
 * that flips with OK / left / right.
 *
 * The old screen was a stack of plain text rows with no affordance, so nothing
 * showed that the rows were interactive or what their current state was.
 */
class SettingsRowView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    enum class Kind { CHOICE, TOGGLE, ACTION }

    private val titleView = TextView(context)
    private val valueView = TextView(context)
    private val switchView = SwitchIndicator(context)

    private lateinit var focusedDrawable: android.graphics.drawable.GradientDrawable
    private lateinit var idleDrawable: android.graphics.drawable.GradientDrawable

    init {
        orientation = HORIZONTAL
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        gravity = Gravity.CENTER_VERTICAL
        isFocusable = true
        isClickable = true
        setPadding(dp(16f), 0, dp(12f), 0)
        minimumHeight = dp(52f)
        idleDrawable = rounded(0x14FFFFFF, 0x1AFFFFFF, dp(12f))
        focusedDrawable = rounded(0x26E0253B, 0xE0253B, dp(12f))
        background = idleDrawable

        titleView.apply {
            setTextColor(Color.parseColor("#F4F4F6"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER_VERTICAL
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        addView(titleView, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        valueView.apply {
            setTextColor(Color.parseColor("#FF4D5F"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            setPadding(dp(12f), dp(4f), dp(12f), dp(4f))
            background = rounded(0x1AFFFFFF, 0x00000000, dp(9f))
        }
        addView(valueView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))

        addView(switchView, LayoutParams(dp(48f), dp(26f)).apply { marginStart = dp(10f) })
        switchView.visibility = View.GONE

        setOnFocusChangeListener { v, hasFocus ->
            v.background = if (hasFocus) focusedDrawable else idleDrawable
            valueView.setTextColor(Color.parseColor(if (hasFocus) "#FFFFFF" else "#FF4D5F"))
        }
    }

    fun setRow(title: String, value: String, kind: Kind = Kind.CHOICE) {
        titleView.text = title
        valueView.text = value
        valueView.visibility = if (kind == Kind.TOGGLE) View.GONE else View.VISIBLE
        switchView.visibility = if (kind == Kind.TOGGLE) View.VISIBLE else View.GONE
        contentDescription = "$title، $value"
    }

    fun setToggleRow(title: String, checked: Boolean) {
        titleView.text = title
        valueView.visibility = View.GONE
        switchView.visibility = View.VISIBLE
        switchView.setChecked(checked)
        contentDescription = title + "، " + if (checked) "مفعّل" else "متوقف"
    }

    fun setActionRow(title: String, hint: String = "افتح") {
        titleView.text = title
        valueView.text = hint
        valueView.visibility = View.VISIBLE
        switchView.visibility = View.GONE
        contentDescription = title
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
            if (hasFocus()) {
                performClick()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun rounded(fill: Int, stroke: Int, radius: Int): android.graphics.drawable.GradientDrawable {
        val d = android.graphics.drawable.GradientDrawable()
        d.shape = android.graphics.drawable.GradientDrawable.RECTANGLE
        d.cornerRadius = radius.toFloat()
        d.setColor(fill)
        if (stroke != 0) d.setStroke(dp(2f), stroke)
        return d
    }

    private fun dp(v: Float): Int = (v * resources.displayMetrics.density).toInt()

    /** Real switch: track + knob, drawn to match the app's palette. */
    private class SwitchIndicator(context: Context) : View(context) {
        private var checked = false
        private val track = Paint(Paint.ANTI_ALIAS_FLAG)
        private val knob = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()

        init {
            knob.color = Color.WHITE
        }

        fun setChecked(value: Boolean) {
            checked = value
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            val h = height.toFloat()
            val w = width.toFloat()
            val r = h / 2f
            track.color = if (checked) Color.parseColor("#E0253B") else Color.parseColor("#33FFFFFF")
            rect.set(0f, 0f, w, h)
            canvas.drawRoundRect(rect, r, r, track)
            val pad = h * 0.15f
            val d = h - pad * 2
            val cx = if (checked) w - r else r
            canvas.drawCircle(cx, h / 2f, d / 2f, knob)
        }
    }
}
