package com.theena.focusguard

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.text.InputType
import android.widget.EditText
import android.widget.Toast
import java.security.MessageDigest
import java.util.UUID

object Lock {
    private fun hash(pw: String, salt: String): String =
        MessageDigest.getInstance("SHA-256").digest((salt + pw).toByteArray())
            .joinToString("") { "%02x".format(it) }

    fun isSet(p: Prefs) = p.pwHash.isNotEmpty()
    fun check(p: Prefs, pw: String) = hash(pw, p.pwSalt) == p.pwHash
    fun unlocked(p: Prefs) = System.currentTimeMillis() < p.unlockUntil

    fun set(p: Prefs, pw: String) {
        val salt = UUID.randomUUID().toString()
        p.pwSalt = salt
        p.pwHash = hash(pw, salt)
    }

    fun clear(p: Prefs) { p.pwHash = ""; p.pwSalt = "" }

    // Opens a screen, asking for the password first if one is set
    fun open(ctx: Context, target: Class<*>) {
        val p = Prefs(ctx)
        val i = if (!isSet(p) || unlocked(p)) Intent(ctx, target)
        else Intent(ctx, LockActivity::class.java).putExtra("target", target.name)
        if (ctx !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
    }

    // Always asks for the password (if one is set) before running the action
    fun confirm(a: Activity, then: () -> Unit) {
        val p = Prefs(a)
        if (!isSet(p)) { then(); return }
        val et = EditText(a).apply {
            hint = "Password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        AlertDialog.Builder(a)
            .setTitle("Enter password")
            .setView(et)
            .setPositiveButton("OK") { _, _ ->
                if (check(p, et.text.toString())) then()
                else Toast.makeText(a, "Wrong password", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
