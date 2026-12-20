package com.theena.focusguard

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity

class LockActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val c = this
        val p = Prefs(this)
        val system = intent.getBooleanExtra("system", false)
        val target = intent.getStringExtra("target")
        val col = Ui.screen(this)

        Ui.add(col, Ui.text(c, "Use-wise is locked", 26f, Ui.TEXT, true).apply { gravity = Gravity.CENTER }, 80)
        Ui.add(
            col,
            Ui.text(c, "Enter your password to continue.", 14f, Ui.SUB).apply { gravity = Gravity.CENTER },
            8
        )
        val et = Ui.edit(c, col, "Password", "", 1, false, true)
        val err = Ui.text(c, "", 13f, Ui.BAD)
        Ui.add(col, err, 6)
        Ui.add(col, Ui.button(c, "Unlock") {
            if (Lock.check(p, et.text.toString())) {
                p.unlockUntil = System.currentTimeMillis() + 2 * 60_000L
                if (target != null) startActivity(Intent(c, Class.forName(target)))
                finish()
            } else {
                err.text = "Wrong password"
                et.setText("")
            }
        }, 12)
        if (system) Ui.add(col, Ui.button(c, "Cancel", false) { goHome() }, 8)
    }

    private fun goHome() {
        startActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        finish()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (intent.getBooleanExtra("system", false)) goHome() else super.onBackPressed()
    }
}
