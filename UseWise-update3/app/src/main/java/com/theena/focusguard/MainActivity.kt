package com.theena.focusguard

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout

class MainActivity : Activity() {
    private lateinit var col: LinearLayout

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        col = Ui.screen(this)
    }

    override fun onResume() { super.onResume(); render() }

    private fun guardOn(): Boolean {
        val s = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?: return false
        return s.contains(packageName)
    }

    private fun menu(title: String, sub: String, go: () -> Unit) {
        val r = Ui.card(this, col)
        r.addView(Ui.text(this, title, 16f, Ui.TEXT, true))
        r.addView(Ui.text(this, sub, 13f, Ui.SUB))
        r.setOnClickListener { go() }
    }

    private fun render() {
        col.removeAllViews()
        val c = this
        val p = Prefs(this)
        val access = Usage.hasAccess(c)
        val data: Map<String, Long> =
            if (access) Usage.todayMs(c).filter { it.value >= 60_000 && it.key != packageName } else emptyMap()

        val head = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        head.addView(ImageView(c).apply { setImageResource(R.drawable.logo) },
            LinearLayout.LayoutParams(Ui.dp(c, 52), Ui.dp(c, 52)))
        val names = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(Ui.dp(c, 12), 0, 0, 0)
        }
        names.addView(Ui.text(c, "Use-wise", 28f, Ui.TEXT, true))
        names.addView(Ui.text(c, "Use your phone with purpose", 14f, Ui.SUB))
        head.addView(names)
        Ui.add(col, head, 0)

        // Today's total
        val hero = Ui.card(c, col)
        hero.addView(Ui.text(c, "TODAY'S SCREEN TIME", 12f, Ui.SUB, true))
        if (access) {
            Ui.add(hero, Ui.text(c, Ui.fmt(data.values.sum() / 60000), 40f, Ui.TEXT, true), 4)
        } else {
            Ui.add(hero, Ui.text(c, "Allow usage access to see your stats.", 15f, Ui.TEXT), 6)
            Ui.add(hero, Ui.button(c, "Allow usage access") {
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }, 10)
        }

        // Guard status
        val g = Ui.card(c, col)
        val on = guardOn()
        g.addView(Ui.text(c, if (on) "● Guard is ON" else "● Guard is OFF", 17f, if (on) Ui.GOOD else Ui.BAD, true))
        Ui.add(
            g,
            Ui.text(
                c,
                if (on) "Watching Brave, adult sites and your app limits."
                else "Turn it on so Use-wise can block and warn.",
                13f, Ui.SUB
            ), 4
        )
        if (!on) Ui.add(g, Ui.button(c, "Turn on guard") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }, 10)
        val pwOn = Lock.isSet(p)
        val admOn = AdminReceiver.isActive(c)
        Ui.add(g, Ui.text(c, "Password: " + (if (pwOn) "ON" else "OFF"), 13f, if (pwOn) Ui.GOOD else Ui.BAD), 10)
        Ui.add(g, Ui.text(c, "Uninstall protection: " + (if (admOn) "ON" else "OFF"), 13f, if (admOn) Ui.GOOD else Ui.BAD), 2)

        // Most used
        if (access && data.isNotEmpty()) {
            val top = data.entries.sortedByDescending { it.value }.take(4)
            val t = Ui.card(c, col)
            t.addView(Ui.text(c, "MOST USED TODAY", 12f, Ui.SUB, true))
            val max = top.first().value.toFloat()
            for (e in top) {
                val mins = e.value / 60000
                val lim = p.limit(e.key)
                val over = lim > 0 && mins >= lim
                val line = Ui.label(c, e.key) + "  ·  " + Ui.fmt(mins) +
                    (if (lim > 0) "  /  " + Ui.fmt(lim.toLong()) else "")
                Ui.add(t, Ui.text(c, line, 15f, Ui.TEXT), 12)
                Ui.add(t, Ui.bar(c, e.value / max, if (over) Ui.BAD else Ui.ACCENT), 6)
            }
            Ui.add(t, Ui.button(c, "See all and set limits", false) {
                startActivity(Intent(c, UsageActivity::class.java))
            }, 14)
        }

        menu("YouTube and Brave rules", "Warning text, study and distraction words, AI key") {
            Lock.open(c, SettingsActivity::class.java)
        }
        menu("Adult blocklist", "Add or remove blocked words") {
            Lock.open(c, AdultActivity::class.java)
        }
        menu("Password and protection", "Stops uninstalling or switching Use-wise off") {
            Lock.open(c, SecurityActivity::class.java)
        }
    }
}
