package com.theena.focusguard

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import java.util.Calendar

object Usage {
    @Suppress("DEPRECATION")
    fun hasAccess(c: Context): Boolean {
        val ops = c.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        return ops.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName
        ) == AppOpsManager.MODE_ALLOWED
    }

    private fun skipPackages(c: Context): Set<String> {
        val s = HashSet<String>()
        s.add("com.android.systemui")
        try {
            val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            for (r in c.packageManager.queryIntentActivities(home, 0)) s.add(r.activityInfo.packageName)
        } catch (e: Exception) { }
        return s
    }

    // Foreground time today per package (ms), counted from real foreground/background events
    fun todayMs(c: Context): Map<String, Long> {
        val usm = c.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val end = System.currentTimeMillis()
        val ue = usm.queryEvents(cal.timeInMillis, end) ?: return emptyMap()
        val ev = UsageEvents.Event()
        val open = HashMap<String, Long>()
        val total = HashMap<String, Long>()

        fun close(key: String, t: Long) {
            val s = open.remove(key) ?: return
            val pkg = key.substringBefore("/")
            total[pkg] = (total[pkg] ?: 0L) + (t - s).coerceAtLeast(0L)
        }

        while (ue.hasNextEvent()) {
            ue.getNextEvent(ev)
            val key = ev.packageName + "/" + (ev.className ?: "")
            when (ev.eventType) {
                1 -> open[key] = ev.timeStamp                 // resumed / moved to foreground
                2, 23 -> close(key, ev.timeStamp)             // paused / stopped
                16, 26 -> for (k in open.keys.toList()) close(k, ev.timeStamp) // screen off / shutdown
            }
        }
        for (k in open.keys.toList()) close(k, end)

        val skip = skipPackages(c)
        return total.filterKeys { it !in skip }
    }
}
