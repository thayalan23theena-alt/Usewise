package com.theena.focusguard

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.Toast

class SecurityActivity : Activity() {
    private lateinit var col: LinearLayout

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        col = Ui.screen(this)
    }

    override fun onResume() { super.onResume(); render() }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()

    private fun render() {
        col.removeAllViews()
        val c = this
        val p = Prefs(this)
        val set = Lock.isSet(p)
        val adm = AdminReceiver.isActive(c)

        Ui.add(col, Ui.text(c, "Password and protection", 24f, Ui.TEXT, true), 0)

        // Password
        val info = Ui.card(c, col)
        info.addView(Ui.text(c, if (set) "● Password is ON" else "● No password set", 17f, if (set) Ui.GOOD else Ui.BAD, true))
        Ui.add(
            info,
            Ui.text(
                c,
                "Asked before you change limits, remove a blocked word, open the rules, or switch protection off.",
                13f, Ui.SUB
            ), 4
        )
        val a = Ui.edit(c, info, if (set) "New password" else "Choose a password", "", 1, false, true)
        val r = Ui.edit(c, info, "Repeat password", "", 1, false, true)
        Ui.add(info, Ui.button(c, "Save password") {
            val x = a.text.toString()
            if (x.length < 4) toast("Use at least 4 characters")
            else if (x != r.text.toString()) toast("Passwords do not match")
            else {
                val save = { Lock.set(p, x); p.unlockUntil = 0L; toast("Password saved"); render() }
                if (set) Lock.confirm(c) { save() } else save()
            }
        }, 12)
        if (set) Ui.add(info, Ui.button(c, "Remove password", false) {
            Lock.confirm(c) { Lock.clear(p); toast("Password removed"); render() }
        }, 8)

        // Uninstall protection
        val ad = Ui.card(c, col)
        ad.addView(Ui.text(c, if (adm) "● Uninstall protection is ON" else "● Uninstall protection is OFF", 17f, if (adm) Ui.GOOD else Ui.BAD, true))
        Ui.add(
            ad,
            Ui.text(
                c,
                "Makes Android refuse to uninstall Use-wise. Turning it off in Settings needs your password.",
                13f, Ui.SUB
            ), 4
        )
        if (!adm) {
            Ui.add(ad, Ui.button(c, "Turn on uninstall protection") {
                startActivity(
                    Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                        .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, AdminReceiver.component(c))
                        .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Stops Use-wise from being uninstalled without your password.")
                )
            }, 10)
        } else {
            Ui.add(ad, Ui.button(c, "Turn off uninstall protection", false) {
                Lock.confirm(c) {
                    val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                    dpm.removeActiveAdmin(AdminReceiver.component(c))
                    render()
                }
            }, 10)
        }

        Ui.add(
            col,
            Ui.text(c, "Tip: give the password to a trusted friend, so you can't change it on impulse.", 13f, Ui.SUB),
            12
        )
    }
}
