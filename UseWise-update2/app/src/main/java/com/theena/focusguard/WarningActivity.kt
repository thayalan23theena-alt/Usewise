package com.theena.focusguard

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class WarningActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val pad = (24 * resources.displayMetrics.density).toInt()
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#B71C1C"))
            setPadding(pad, pad, pad, pad)
        }
        col.addView(TextView(this).apply {
            text = intent.getStringExtra("msg") ?: "Focus!"
            textSize = 24f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        })
        col.addView(Button(this).apply {
            text = "OK, back to study"
            setOnClickListener { finish() }
        })
        setContentView(col)
    }
}
