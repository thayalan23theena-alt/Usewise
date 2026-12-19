package com.theena.focusguard

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputType
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout

class GuardService : AccessibilityService() {
    private lateinit var prefs: Prefs
    private val main = Handler(Looper.getMainLooper())
    private var lastSig = ""
    private var verdict = Verdict.UNKNOWN
    private var randomSince = 0L
    private var lastRun = 0L
    private var lastLimitCheck = 0L
    private var lastBrave = 0L
    private var lastSec = 0L
    private var cooldownUntil = 0L
    private var overlay: View? = null

    // Screens where someone could uninstall Use-wise or switch it off
    private val secPkgs = setOf(
        "com.android.settings",
        "com.google.android.packageinstaller",
        "com.android.packageinstaller",
        "com.samsung.android.packageinstaller",
        "com.miui.packageinstaller",
        "com.google.android.permissioncontroller"
    )

    private val recheck = Runnable { evaluate() }
    private val autoHide = Runnable { hideOverlay() }

    override fun onServiceConnected() { prefs = Prefs(this) }
    override fun onInterrupt() {}
    override fun onDestroy() { hideOverlay(); super.onDestroy() }

    // ---------- full-screen overlays (shown on top of any app) ----------

    private fun addOverlay(v: View) {
        hideOverlay()
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        lp.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        wm.addView(v, lp)
        overlay = v
    }

    private fun hideOverlay() {
        main.removeCallbacks(autoHide)
        overlay?.let {
            try {
                (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it)
            } catch (e: Exception) { }
        }
        overlay = null
    }

    private fun page(): LinearLayout {
        val c = this
        return LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#0E6B63"), Color.parseColor("#0A1F24"))
            )
            setPadding(Ui.dp(c, 32), Ui.dp(c, 32), Ui.dp(c, 32), Ui.dp(c, 32))
            isClickable = true // swallow touches so the app underneath can't be used
        }
    }

    private fun addLogo(l: LinearLayout) {
        val c = this
        l.addView(
            ImageView(c).apply { setImageResource(R.drawable.logo) },
            LinearLayout.LayoutParams(Ui.dp(c, 96), Ui.dp(c, 96))
        )
    }

    private fun showWarning(title: String, body: String) {
        val c = this
        val l = page()
        addLogo(l)
        Ui.add(l, Ui.text(c, title, 28f, Color.WHITE, true).apply { gravity = Gravity.CENTER }, 24)
        Ui.add(l, Ui.text(c, body, 18f, Color.parseColor("#CFF7EC")).apply { gravity = Gravity.CENTER }, 14)
        Ui.add(l, Ui.button(c, "OK, back to study") { hideOverlay() }, 36)
        addOverlay(l)
        main.postDelayed(autoHide, 15_000)
    }

    private fun showLock() {
        if (overlay != null) return
        val c = this
        val l = page()
        addLogo(l)
        Ui.add(l, Ui.text(c, "Use-wise is locked", 26f, Color.WHITE, true).apply { gravity = Gravity.CENTER }, 24)
        Ui.add(
            l,
            Ui.text(c, "Enter your password to continue.", 16f, Color.parseColor("#CFF7EC")).apply { gravity = Gravity.CENTER },
            10
        )
        val et = EditText(c).apply {
            hint = "Password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#9FD8CC"))
            gravity = Gravity.CENTER
            background = Ui.shape(c, Color.parseColor("#15474A"), 12)
            setPadding(Ui.dp(c, 12), Ui.dp(c, 12), Ui.dp(c, 12), Ui.dp(c, 12))
        }
        Ui.add(l, et, 20)
        val err = Ui.text(c, "", 14f, Color.parseColor("#FF8A8A")).apply { gravity = Gravity.CENTER }
        Ui.add(l, err, 8)
        Ui.add(l, Ui.button(c, "Unlock") {
            if (Lock.check(prefs, et.text.toString())) {
                prefs.unlockUntil = System.currentTimeMillis() + 5 * 60_000L
                hideOverlay()
            } else {
                err.text = "Wrong password"
                et.setText("")
            }
        }, 16)
        Ui.add(l, Ui.button(c, "Cancel", false) {
            hideOverlay()
            performGlobalAction(GLOBAL_ACTION_HOME)
        }, 8)
        addOverlay(l)
    }

    // ---------- event handling ----------

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        val pkg = e?.packageName?.toString() ?: return
        if (pkg == packageName) return
        if (pkg in secPkgs) { checkSecurity(); return }
        val isBrave = pkg.startsWith("com.brave.browser")
        if (!isBrave && prefs.limit(pkg) <= 0) return
        if (SystemClock.uptimeMillis() - lastRun < 1200) return
        evaluate()
    }

    private fun checkSecurity() {
        val now = SystemClock.uptimeMillis()
        if (now - lastSec < 700) return
        lastSec = now
        if (overlay != null) return
        if (!Lock.isSet(prefs) || Lock.unlocked(prefs)) return
        val root = rootInActiveWindow ?: return
        val rp = root.packageName?.toString() ?: return
        if (rp !in secPkgs) return
        val texts = mutableListOf<String>()
        gather(root, texts, 0)
        val all = texts.joinToString("|").lowercase()
        if (!all.contains("use-wise")) return
        val hits = listOf("uninstall", "force stop", "deactivate", "use use-wise", "clear data", "clear storage", "delete app")
        if (hits.none { all.contains(it) }) return
        showLock()
    }

    private fun gather(n: AccessibilityNodeInfo?, out: MutableList<String>, depth: Int) {
        if (n == null || out.size > 300 || depth > 40) return
        n.text?.let { out.add(it.toString()) }
        n.contentDescription?.let { out.add(it.toString()) }
        for (i in 0 until n.childCount) gather(n.getChild(i), out, depth + 1)
    }

    private fun evaluate() {
        val now = SystemClock.uptimeMillis()
        lastRun = now
        if (now < cooldownUntil || overlay != null) return
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString() ?: return
        if (pkg == packageName) return

        // 1) Daily app limits (checked at most every 10 s)
        val lim = prefs.limit(pkg)
        if (lim > 0 && now - lastLimitCheck > 10_000 && Usage.hasAccess(this)) {
            lastLimitCheck = now
            val used = (Usage.todayMs(this)[pkg] ?: 0L) / 60000
            if (used >= lim) {
                trigger("Daily limit reached", "You've used your $lim minutes for this app today.\n\n" + prefs.warning)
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
            trigger("Blocked site", prefs.warning)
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
            else if (now - randomSince >= prefs.graceSec * 1000L) {
                trigger("Not a study video", prefs.warning)
                return
            }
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

    private fun trigger(title: String, body: String) {
        cooldownUntil = SystemClock.uptimeMillis() + 3000
        resetState()
        performGlobalAction(GLOBAL_ACTION_HOME)
        main.postDelayed({ showWarning(title, body) }, 300)
    }
}
