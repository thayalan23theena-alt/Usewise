package com.theena.focusguard

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

object Ui {
    val BG = Color.parseColor("#0F1115")
    val CARD = Color.parseColor("#1A1D24")
    val TRACK = Color.parseColor("#2A2E38")
    val ACCENT = Color.parseColor("#4F8CFF")
    val TEXT = Color.parseColor("#F2F4F8")
    val SUB = Color.parseColor("#8A93A5")
    val GOOD = Color.parseColor("#3DDC97")
    val BAD = Color.parseColor("#FF5C5C")

    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()

    fun shape(c: Context, color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(c, radius).toFloat()
    }

    fun screen(a: Activity): LinearLayout {
        a.window.statusBarColor = BG
        a.window.navigationBarColor = BG
        val col = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(a, 16), dp(a, 28), dp(a, 16), dp(a, 28))
        }
        val sv = ScrollView(a).apply {
            setBackgroundColor(BG)
            addView(col)
        }
        a.setContentView(sv)
        return col
    }

    fun add(parent: LinearLayout, v: View, top: Int = 8) {
        parent.addView(v, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(v.context, top) })
    }

    fun text(c: Context, t: String, size: Float = 15f, color: Int = TEXT, bold: Boolean = false): TextView =
        TextView(c).apply {
            text = t
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    fun card(c: Context, parent: LinearLayout): LinearLayout {
        val l = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            background = shape(c, CARD, 16)
            setPadding(dp(c, 16), dp(c, 16), dp(c, 16), dp(c, 16))
        }
        parent.addView(l, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(c, 12) })
        return l
    }

    fun button(c: Context, label: String, primary: Boolean = true, onClick: () -> Unit): TextView =
        TextView(c).apply {
            text = label
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(if (primary) Color.WHITE else ACCENT)
            setTypeface(typeface, Typeface.BOLD)
            background = shape(c, if (primary) ACCENT else TRACK, 12)
            setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12))
            setOnClickListener { onClick() }
        }

    fun bar(c: Context, frac: Float, color: Int): View {
        val f = frac.coerceIn(0f, 1f)
        val row = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            background = shape(c, TRACK, 4)
        }
        val fill = View(c).apply { background = shape(c, color, 4) }
        row.addView(fill, LinearLayout.LayoutParams(0, dp(c, 8), f))
        row.addView(View(c), LinearLayout.LayoutParams(0, dp(c, 8), 1f - f))
        return row
    }

    fun edit(
        c: Context, parent: LinearLayout, label: String, value: String,
        lines: Int = 1, number: Boolean = false, password: Boolean = false
    ): EditText {
        add(parent, text(c, label, 13f, SUB), 12)
        val e = EditText(c).apply {
            setText(value)
            minLines = lines
            setTextColor(TEXT)
            setHintTextColor(SUB)
            background = shape(c, TRACK, 10)
            setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10))
            if (number) inputType = InputType.TYPE_CLASS_NUMBER
            if (password) inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            if (lines > 1) gravity = Gravity.TOP
        }
        add(parent, e, 4)
        return e
    }

    fun label(c: Context, pkg: String): String = try {
        c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) { pkg }

    fun fmt(mins: Long): String = if (mins >= 60) "${mins / 60}h ${mins % 60}m" else "${mins}m"
}
