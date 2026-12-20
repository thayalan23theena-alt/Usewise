package com.theena.focusguard

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

enum class Verdict { UNKNOWN, STUDY, RANDOM }

object Classifier {
    private val MODELS = listOf("gemini-flash-latest", "gemini-2.5-flash", "gemini-2.0-flash")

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

    // Returns "STUDY", "RANDOM" or "ERROR: ...". Call on a background thread.
    fun aiDebug(text: String, key: String, p: Prefs): String {
        if (key.isBlank()) return "ERROR: no API key entered"
        val prompt = "A 2nd-year medical student has this YouTube page open in a browser. Text found on the page: \"" +
            text.replace("\"", "'") +
            "\"\nIs the video study-related (medicine, academics, skill learning) or random entertainment? " +
            "If unsure, answer RANDOM. Answer with one word: STUDY or RANDOM."
        val body = JSONObject().put(
            "contents",
            JSONArray().put(
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            )
        )
        val models = (listOf(p.aiModel) + MODELS).filter { it.isNotEmpty() }.distinct()
        var err = "no model worked"
        for (m in models) {
            try {
                val url = "https://generativelanguage.googleapis.com/v1beta/models/$m:generateContent?key=$key"
                val c = URL(url).openConnection() as HttpURLConnection
                c.requestMethod = "POST"
                c.connectTimeout = 10000; c.readTimeout = 20000; c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toString().toByteArray()) }
                val code = c.responseCode
                if (code == 200) {
                    val resp = c.inputStream.bufferedReader().readText()
                    val parts = JSONObject(resp).getJSONArray("candidates").getJSONObject(0)
                        .getJSONObject("content").getJSONArray("parts")
                    var out = ""
                    for (i in 0 until parts.length()) out += parts.getJSONObject(i).optString("text", "")
                    p.aiModel = m
                    return if (out.uppercase().contains("STUDY")) "STUDY" else "RANDOM"
                }
                val eb = c.errorStream?.bufferedReader()?.readText() ?: ""
                err = "HTTP $code ($m) " + eb.replace("\n", " ").take(160)
                if (code != 404) return "ERROR: $err" // only try the next model if this one doesn't exist
            } catch (e: Exception) {
                return "ERROR: " + e.javaClass.simpleName + " " + (e.message ?: "")
            }
        }
        return "ERROR: $err"
    }
}
