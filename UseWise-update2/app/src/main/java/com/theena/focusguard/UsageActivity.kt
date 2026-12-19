package com.theena.focusguard

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout

class UsageActivity : Activity() {
    private lateinit var col: LinearLayout

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        col = Ui.screen(this)
    }

    override fun onResume() { super.onResume(); render() }

    private fun render() {
        col.removeAllViews()
        val c = this
        val p = Prefs(this)
        Ui.add(col, Ui.text(c, "App limits", 26f, Ui.TEXT, true), 0)
        if (!Usage.hasAccess(c)) {
            Ui.add(col, Ui.text(c, "Allow usage access to see your screen time.", 15f, Ui.SUB), 8)
            Ui.add(col, Ui.button(c, "Open usage access settings") {
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }, 12)
            return
        }
        Ui.add(col, Ui.text(c, "Tap an app to set a daily limit. Use-wise closes it when time is up.", 13f, Ui.SUB), 4)
        val data = Usage.todayMs(c)
            .filter { it.value >= 60_000 && it.key != packageName }
            .entries.sortedByDescending { it.value }.take(30)
        val max = (data.firstOrNull()?.value ?: 1L).toFloat()
        for (e in data) {
            val pkg = e.key
            val mins = e.value / 60000
            val lim = p.limit(pkg)
            val name = Ui.label(c, pkg)
            val over = lim > 0 && mins >= lim
            val card = Ui.card(c, col)
            card.addView(Ui.text(c, name, 16f, Ui.TEXT, true))
            val sub = Ui.fmt(mins) + (if (lim > 0) "  of  " + Ui.fmt(lim.toLong()) + " limit" else "  ·  no limit")
            Ui.add(card, Ui.text(c, sub, 13f, if (over) Ui.BAD else Ui.SUB), 2)
            val frac = if (lim > 0) mins.toFloat() / lim else e.value / max
            Ui.add(card, Ui.bar(c, frac, if (over) Ui.BAD else Ui.ACCENT), 8)
            card.setOnClickListener { askLimit(pkg, name) }
        }
    }

    private fun askLimit(pkg: String, label: String) {
        val p = Prefs(this)
        if (Lock.isSet(p) && !Lock.unlocked(p)) {
            Lock.open(this, UsageActivity::class.java)
            return
        }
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
