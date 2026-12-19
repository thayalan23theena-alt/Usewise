package com.theena.focusguard

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

enum class Verdict { UNKNOWN, STUDY, RANDOM }

object Classifier {
    // If Gemini ever rejects this name, change it to a current Gemini Flash model.
    const val MODEL = "gemini-3.8-flash"

    fun list(s: String) = s.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }

    fun isAdult(url: String, p: Prefs): Boolean {
        val u = url.lowercase()
        return list(p.adult).any { u.contains(it) }
    }

    fun quick(text: String, p: Prefs): Verdict? {
        val t = text.lowercase()
        if (list(p.study).any { t.contains(it) }) return Verdict.STUDY
        if (list(p.distract).any { t.contains(it) }) return Verdict.RANDOM
        return null
    }

    fun ai(text: String, key: String): Verdict = try {
        val prompt = "A 2nd-year medical student has this YouTube page open. Text on screen: \"" +
            text.replace("\"", "'") +
            "\"\nIs this study-related (medical, academic, skill learning) or random entertainment? " +
            "Answer with one word: STUDY or RANDOM."
        val body = JSONObject().put(
            "contents",
            JSONArray().put(
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            )
        )
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent?key=$key"
        val c = URL(url).openConnection() as HttpURLConnection
        c.requestMethod = "POST"
        c.connectTimeout = 10000; c.readTimeout = 15000; c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json")
        c.outputStream.use { it.write(body.toString().toByteArray()) }
        val resp = c.inputStream.bufferedReader().readText()
        val parts = JSONObject(resp).getJSONArray("candidates").getJSONObject(0)
            .getJSONObject("content").getJSONArray("parts")
        var out = ""
        for (i in 0 until parts.length()) out += parts.getJSONObject(i).optString("text", "")
        if (out.uppercase().contains("STUDY")) Verdict.STUDY else Verdict.RANDOM
    } catch (e: Exception) {
        Verdict.UNKNOWN
    }
}
