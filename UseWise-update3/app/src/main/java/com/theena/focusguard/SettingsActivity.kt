package com.theena.focusguard

import android.app.Activity
import android.os.Bundle
import android.widget.Toast

class SettingsActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val c = this
        val col = Ui.screen(this)
        val p = Prefs(this)
        Ui.add(col, Ui.text(c, "YouTube and Brave rules", 24f, Ui.TEXT, true), 0)
        val card = Ui.card(c, col)
        val warn = Ui.edit(c, card, "Warning message", p.warning, 2)
        val grace = Ui.edit(c, card, "Seconds allowed on a non-study video", p.graceSec.toString(), 1, true)
        val study = Ui.edit(c, card, "Study words (comma separated)", p.study, 3)
        val dis = Ui.edit(c, card, "Distraction words (comma separated)", p.distract, 3)
        val key = Ui.edit(c, card, "Gemini API key", p.apiKey)
        Ui.add(card, Ui.button(c, "Save") {
            p.warning = warn.text.toString()
            p.graceSec = grace.text.toString().toIntOrNull() ?: 20
            p.study = study.text.toString()
            p.distract = dis.text.toString()
            p.apiKey = key.text.toString().trim()
            Toast.makeText(c, "Saved", Toast.LENGTH_SHORT).show()
        }, 16)

        // Diagnostics
        val d = Ui.card(c, col)
        d.addView(Ui.text(c, "DIAGNOSTICS", 12f, Ui.SUB, true))
        fun diag() = "Brave address: " + p.dUrl +
            "\nPage text seen: " + p.dSample +
            "\nVerdict: " + p.dVerdict +
            "\nAI: " + p.dAi
        val dt = Ui.text(c, diag(), 13f, Ui.TEXT)
        Ui.add(d, dt, 8)
        Ui.add(d, Ui.button(c, "Refresh", false) { dt.text = diag() }, 10)
        Ui.add(d, Ui.button(c, "Test my Gemini key", false) {
            val k = key.text.toString().trim()
            dt.text = "Testing..."
            Thread {
                val r = Classifier.aiDebug("Pathology lecture: basics of inflammation", k, p)
                runOnUiThread { dt.text = "Key test: $r (STUDY means it works)\n\n" + diag() }
            }.start()
        }, 8)
    }
}
