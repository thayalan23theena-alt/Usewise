package com.theena.focusguard

import android.content.Context

class Prefs(c: Context) {
    private val p = c.getSharedPreferences("cfg", Context.MODE_PRIVATE)
    private fun s(k: String, d: String) = p.getString(k, d) ?: d
    private fun put(k: String, v: String) = p.edit().putString(k, v).apply()

    var warning: String
        get() = s("warning", "Stop! This isn't study time. Back to your books.")
        set(v) = put("warning", v)
    var graceSec: Int
        get() = p.getInt("grace", 20)
        set(v) = p.edit().putInt("grace", v).apply()
    var study: String
        get() = s("study", "pathology,pharmacology,microbiology,anatomy,physiology,biochemistry,histology,mbbs,neet,usmle,lecture,mechanism of action,revision,viva,clinical,syndrome,disease,notes")
        set(v) = put("study", v)
    var distract: String
        get() = s("distract", "prank,vlog,funny,comedy,reaction,trailer,full movie,song,music video,gameplay,gaming,roast,meme,challenge,bgmi,free fire,ipl,bigg boss,web series")
        set(v) = put("distract", v)
    var adult: String
        get() = s("adult", "pornhub,xvideos,xnxx,xhamster,redtube,youporn,onlyfans,hentai,porn,xxx,nsfw,brazzers,chaturbate,stripchat,spankbang,eporner")
        set(v) = put("adult", v)
    var apiKey: String
        get() = s("apikey", "")
        set(v) = put("apikey", v)
    var aiModel: String
        get() = s("aimodel", "")
        set(v) = put("aimodel", v)

    // password lock
    var pwHash: String
        get() = s("pwh", "")
        set(v) = put("pwh", v)
    var pwSalt: String
        get() = s("pws", "")
        set(v) = put("pws", v)
    var unlockUntil: Long
        get() = p.getLong("unl", 0L)
        set(v) = p.edit().putLong("unl", v).apply()

    // diagnostics written by the guard, shown in the rules screen
    var dUrl: String
        get() = s("d_url", "")
        set(v) = put("d_url", v)
    var dSample: String
        get() = s("d_sample", "")
        set(v) = put("d_sample", v)
    var dVerdict: String
        get() = s("d_verdict", "")
        set(v) = put("d_verdict", v)
    var dAi: String
        get() = s("d_ai", "")
        set(v) = put("d_ai", v)

    fun adultList(): List<String> = adult.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    fun saveAdultList(l: List<String>) { adult = l.joinToString(",") }

    fun limit(pkg: String): Int = p.getInt("lim:$pkg", 0)
    fun setLimit(pkg: String, minutes: Int) {
        val e = p.edit()
        if (minutes <= 0) e.remove("lim:$pkg") else e.putInt("lim:$pkg", minutes)
        e.apply()
    }
}
