package com.theena.focusguard

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val p = Prefs(this)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        fun field(label: String, value: String, lines: Int = 1, number: Boolean = false): EditText {
            col.addView(TextView(this).apply { text = label; setPadding(0, pad, 0, 0) })
            val e = EditText(this).apply {
                setText(value); minLines = lines
                if (number) inputType = InputType.TYPE_CLASS_NUMBER
            }
            col.addView(e); return e
        }
        val warn = field("Warning message (shown before Brave closes)", p.warning, 2)
        val grace = field("Seconds allowed on a non-study video", p.graceSec.toString(), 1, true)
        val study = field("Study keywords (comma separated)", p.study, 3)
        val distract = field("Distraction keywords", p.distract, 3)
        val adult = field("Blocked site words (matched in URL only)", p.adult, 3)
        val key = field("Anthropic API key (optional, for unclear videos)", p.apiKey)

        col.addView(Button(this).apply {
            text = "Screen time and app limits"
            setOnClickListener { this@MainActivity.startActivity(Intent(this@MainActivity, UsageActivity::class.java)) }
        })
        col.addView(Button(this).apply {
            text = "1. Enable accessibility service"
            setOnClickListener { this@MainActivity.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        col.addView(Button(this).apply {
            text = "2. Save settings"
            setOnClickListener {
                p.warning = warn.text.toString()
                p.graceSec = grace.text.toString().toIntOrNull() ?: 20
                p.study = study.text.toString()
                p.distract = distract.text.toString()
                p.adult = adult.text.toString()
                p.apiKey = key.text.toString().trim()
                Toast.makeText(this@MainActivity, "Saved", Toast.LENGTH_SHORT).show()
            }
        })
        setContentView(ScrollView(this).apply { addView(col) })
    }
}
