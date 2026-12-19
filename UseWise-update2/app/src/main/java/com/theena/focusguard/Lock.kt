package com.theena.focusguard

import android.app.Activity
import android.content.Context
import android.content.Intent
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
}
