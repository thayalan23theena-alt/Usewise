package com.theena.focusguard

import android.content.Context

class Prefs(c: Context) {
    private val p = c.getSharedPreferences("cfg", Context.MODE_PRIVATE)
    private fun s(k: String, d: String) = p.getString(k, d) ?: d

    var warning: String
        get() = s("warning", "Stop! This isn't study time. Back to your books.")
        set(v) = p.edit().putString("warning", v).apply()
    var graceSec: Int
        get() = p.getInt("grace", 20)
        set(v) = p.edit().putInt("grace", v).apply()
    var study: String
        get() = s("study", "pathology,pharmacology,microbiology,anatomy,physiology,biochemistry,histology,mbbs,neet,usmle,lecture,mechanism of action,revision,viva,clinical,syndrome,disease,notes")
        set(v) = p.edit().putString("study", v).apply()
    var distract: String
        get() = s("distract", "prank,vlog,funny,comedy,reaction,trailer,full movie,song,music video,gameplay,gaming,roast,meme,challenge,bgmi,free fire,ipl,bigg boss,web series")
        set(v) = p.edit().putString("distract", v).apply()
    var adult: String
        get() = s("adult", "pornhub,xvideos,xnxx,xhamster,redtube,youporn,onlyfans,hentai,porn,xxx,nsfw,brazzers,chaturbate,stripchat,spankbang,eporner")
        set(v) = p.edit().putString("adult", v).apply()
    var apiKey: String
        get() = s("apikey", "")
        set(v) = p.edit().putString("apikey", v).apply()

    fun limit(pkg: String): Int = p.getInt("lim:$pkg", 0)
    fun setLimit(pkg: String, minutes: Int) {
        val e = p.edit()
        if (minutes <= 0) e.remove("lim:$pkg") else e.putInt("lim:$pkg", minutes)
        e.apply()
    }
}
