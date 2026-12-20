package com.theena.focusguard

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout

class AdultActivity : Activity() {
    private lateinit var col: LinearLayout

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        col = Ui.screen(this)
        render()
    }

    private fun render() {
        col.removeAllViews()
        val c = this
        val p = Prefs(this)
        Ui.add(col, Ui.text(c, "Adult blocklist", 26f, Ui.TEXT, true), 0)
        Ui.add(
            col,
            Ui.text(c, "If any of these words appears in the Brave address bar, Use-wise warns you and closes Brave.", 13f, Ui.SUB),
            4
        )

        val add = Ui.card(c, col)
        val et = Ui.edit(c, add, "Add a word or site", "")
        Ui.add(add, Ui.button(c, "Add") {
            val w = et.text.toString().trim().lowercase()
            if (w.isNotEmpty()) {
                val l = p.adultList().toMutableList()
                if (!l.contains(w)) l.add(w)
                p.saveAdultList(l)
                render()
            }
        }, 10)

        val list = Ui.card(c, col)
        list.addView(Ui.text(c, "BLOCKED WORDS (${p.adultList().size})", 12f, Ui.SUB, true))
        for (w in p.adultList()) {
            val row = LinearLayout(c).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(Ui.text(c, w, 16f, Ui.TEXT), LinearLayout.LayoutParams(0, -2, 1f))
            val rm = Ui.text(c, "✕  Remove", 14f, Ui.BAD, true)
            rm.setPadding(Ui.dp(c, 8), Ui.dp(c, 10), 0, Ui.dp(c, 10))
            rm.setOnClickListener { Lock.confirm(c) { confirmRemove(w) } }
            row.addView(rm)
            Ui.add(list, row, 4)
        }
    }

    private fun confirmRemove(w: String) {
        AlertDialog.Builder(this)
            .setTitle("Remove \"$w\"?")
            .setMessage("Use-wise will stop blocking this word.")
            .setPositiveButton("Remove") { _, _ ->
                val p = Prefs(this)
                p.saveAdultList(p.adultList().filter { it != w })
                render()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
