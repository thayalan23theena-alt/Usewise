package com.theena.focusguard

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class GuardService : AccessibilityService() {
    private lateinit var prefs: Prefs
    private val main = Handler(Looper.getMainLooper())
    private var lastSig = ""
    private var verdict = Verdict.UNKNOWN
    private var randomSince = 0L
    private var lastRun = 0L
    private var lastLimitCheck = 0L
    private var lastBrave = 0L
    private var cooldownUntil = 0L

    private val recheck = Runnable { evaluate() }

    override fun onServiceConnected() { prefs = Prefs(this) }
    override fun onInterrupt() {}

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        val pkg = e?.packageName?.toString() ?: return
        if (pkg == packageName) return
        val isBrave = pkg.startsWith("com.brave.browser")
        if (!isBrave && prefs.limit(pkg) <= 0) return // cheap exit for apps we don't care about
        if (SystemClock.uptimeMillis() - lastRun < 1200) return
        evaluate()
    }

    private fun evaluate() {
        val now = SystemClock.uptimeMillis()
        lastRun = now
        if (now < cooldownUntil) return
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString() ?: return
        if (pkg == packageName) return

        // 1) Daily app limits (checked at most every 10 s)
        val lim = prefs.limit(pkg)
        if (lim > 0 && now - lastLimitCheck > 10_000 && Usage.hasAccess(this)) {
            lastLimitCheck = now
            val used = (Usage.todayMs(this)[pkg] ?: 0L) / 60000
            if (used >= lim) {
                trigger("Daily limit reached for this app ($lim min).\n\n" + prefs.warning)
                return
            }
        }

        // 2) Brave rules
        if (!pkg.startsWith("com.brave.browser")) return
        if (now - lastBrave > 5000) resetState()
        lastBrave = now

        val url = root.findAccessibilityNodeInfosByViewId("$pkg:id/url_bar")
            .firstOrNull()?.text?.toString() ?: ""

        if (url.isNotEmpty() && Classifier.isAdult(url, prefs)) {
            trigger(prefs.warning + "\n\n(Blocked site)")
            return
        }

        val u = url.lowercase()
        if (!(u.contains("youtube.com") || u.contains("youtu.be"))) { resetState(); return }

        val found = mutableListOf<String>()
        collect(root, found, 0)
        val sample = found.take(3).joinToString(" | ")
        Log.d("UseWise", "sample=$sample verdict=$verdict")

        if (sample != lastSig) {
            lastSig = sample
            randomSince = 0
            verdict = Classifier.quick(sample, prefs) ?: Verdict.UNKNOWN
            if (verdict == Verdict.UNKNOWN && prefs.apiKey.isNotBlank() && sample.isNotBlank()) {
                val s = sample
                val key = prefs.apiKey
                Thread {
                    val v = Classifier.ai(s, key)
                    main.post { if (lastSig == s) verdict = v }
                }.start()
            }
        }

        if (verdict == Verdict.RANDOM) {
            if (randomSince == 0L) randomSince = now
            else if (now - randomSince >= prefs.graceSec * 1000L) { trigger(prefs.warning); return }
            main.removeCallbacks(recheck)
            main.postDelayed(recheck, 2000)
        } else {
            randomSince = 0
        }
    }

    private fun collect(n: AccessibilityNodeInfo?, out: MutableList<String>, depth: Int) {
        if (n == null || out.size >= 6 || depth > 40) return
        val t = (n.text ?: n.contentDescription)?.toString()
        if (t != null && t.length in 15..200 && n.viewIdResourceName?.endsWith("url_bar") != true) out.add(t)
        for (i in 0 until n.childCount) collect(n.getChild(i), out, depth + 1)
    }

    private fun resetState() { randomSince = 0; lastSig = ""; verdict = Verdict.UNKNOWN }

    private fun trigger(msg: String) {
        cooldownUntil = SystemClock.uptimeMillis() + 3000
        resetState()
        performGlobalAction(GLOBAL_ACTION_HOME)
        startActivity(
            Intent(this, WarningActivity::class.java)
                .putExtra("msg", msg)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
