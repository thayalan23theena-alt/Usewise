package com.theena.focusguard

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.*

class UsageActivity : Activity() {
    private lateinit var col: LinearLayout

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val pad = (16 * resources.displayMetrics.density).toInt()
        col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        setContentView(ScrollView(this).apply { addView(col) })
    }

    override fun onResume() { super.onResume(); render() }

    private fun render() {
        col.removeAllViews()
        if (!Usage.hasAccess(this)) {
            col.addView(TextView(this).apply {
                text = "Allow usage access for Use-wise to see your screen time."
                textSize = 16f
            })
            col.addView(Button(this).apply {
                text = "Open usage access settings"
                setOnClickListener {
                    this@UsageActivity.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                }
            })
            return
        }
        val p = Prefs(this)
        val data = Usage.todayMs(this)
            .filter { it.value >= 60_000 && it.key != packageName }
            .entries.sortedByDescending { it.value }.take(25)
        val total = data.sumOf { it.value } / 60000
        col.addView(TextView(this).apply {
            text = "Today: ${total / 60}h ${total % 60}m across top apps.\nTap an app to set a daily limit."
            textSize = 16f
        })
        for (e in data) {
            val pkg = e.key
            val mins = e.value / 60000
            val label = try {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
            } catch (x: Exception) { pkg }
            val lim = p.limit(pkg)
            col.addView(TextView(this).apply {
                text = "$label\n${mins / 60}h ${mins % 60}m" + (if (lim > 0) "   |   limit $lim min" else "")
                textSize = 16f
                setPadding(0, 24, 0, 24)
                setOnClickListener { askLimit(pkg, label) }
            })
        }
    }

    private fun askLimit(pkg: String, label: String) {
        val p = Prefs(this)
        val et = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = "Minutes per day (0 = no limit)"
            if (p.limit(pkg) > 0) setText(p.limit(pkg).toString())
        }
        AlertDialog.Builder(this)
            .setTitle("Daily limit: $label")
            .setView(et)
            .setPositiveButton("Save") { _, _ ->
                p.setLimit(pkg, et.text.toString().toIntOrNull() ?: 0)
                render()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
