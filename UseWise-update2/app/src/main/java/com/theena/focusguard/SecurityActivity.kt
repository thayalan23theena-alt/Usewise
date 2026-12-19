package com.theena.focusguard

import android.app.Activity
import android.os.Bundle
import android.widget.Toast

class SecurityActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val c = this
        val col = Ui.screen(this)
        val p = Prefs(this)
        fun toast(m: String) = Toast.makeText(c, m, Toast.LENGTH_SHORT).show()
        val set = Lock.isSet(p)

        Ui.add(col, Ui.text(c, "Password and protection", 24f, Ui.TEXT, true), 0)
        val info = Ui.card(c, col)
        info.addView(Ui.text(c, if (set) "● Password is ON" else "● No password set", 17f, if (set) Ui.GOOD else Ui.BAD, true))
        Ui.add(
            info,
            Ui.text(
                c,
                "With a password, Use-wise asks for it before you open its rules, remove a blocked word, change limits, uninstall the app, clear its data, or switch its guard off.",
                13f, Ui.SUB
            ), 4
        )

        val f = Ui.card(c, col)
        val a = Ui.edit(c, f, if (set) "New password" else "Choose a password", "", 1, false, true)
        val r = Ui.edit(c, f, "Repeat password", "", 1, false, true)
        Ui.add(f, Ui.button(c, "Save password") {
            val x = a.text.toString()
            if (x.length < 4) toast("Use at least 4 characters")
            else if (x != r.text.toString()) toast("Passwords do not match")
            else {
                Lock.set(p, x)
                p.unlockUntil = System.currentTimeMillis() + 5 * 60_000L
                toast("Password saved")
                recreate()
            }
        }, 12)
        if (set) Ui.add(f, Ui.button(c, "Remove password", false) {
            Lock.clear(p)
            toast("Password removed")
            recreate()
        }, 8)

        Ui.add(
            col,
            Ui.text(c, "Tip: give the password to a trusted friend, so you can't change it on impulse.", 13f, Ui.SUB),
            12
        )
    }
}
