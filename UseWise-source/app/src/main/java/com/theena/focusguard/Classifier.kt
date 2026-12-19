package com.theena.focusguard

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

enum class Verdict { UNKNOWN, STUDY, RANDOM }

object Classifier {
    fun list(s: String) = s.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }

    // URL only (never page text), so medical pages don't trigger false blocks
    fun isAdult(url: String, p: Prefs): Boolean {
        val u = url.lowercase()
        return list(p.adult).any { u.contains(it) }
    }

    // Step 1: keywords. Returns null if unclear.
    fun quick(text: String, p: Prefs): Verdict? {
        val t = text.lowercase()
        if (list(p.study).any { t.contains(it) }) return Verdict.STUDY
        if (list(p.distract).any { t.contains(it) }) return Verdict.RANDOM
        return null
    }

    // Step 2: AI for unclear ones. Call on a background thread.
    fun ai(text: String, key: String): Verdict = try {
        val prompt = "A 2nd-year medical student has this YouTube page open. Text on screen: \"" +
            text.replace("\"", "'") +
            "\"\nIs this study-related (medical, academic, skill learning) or random entertainment? " +
            "Answer with one word: STUDY or RANDOM."
        val body = JSONObject()
            .put("model", "claude-haiku-5-5")
            .put("max_tokens", 5)
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
        val c = URL("https://api.anthropic.com/v1/messages").openConnection() as HttpURLConnection
        c.requestMethod = "POST"
        c.connectTimeout = 8000; c.readTimeout = 8000; c.doOutput = true
        c.setRequestProperty("content-type", "application/json")
        c.setRequestProperty("x-api-key", key)
        c.setRequestProperty("anthropic-version", "2023-06-01")
        c.outputStream.use { it.write(body.toString().toByteArray()) }
        val resp = c.inputStream.bufferedReader().readText()
        val out = JSONObject(resp).getJSONArray("content").getJSONObject(0).getString("text").uppercase()
        if (out.contains("STUDY")) Verdict.STUDY else Verdict.RANDOM
    } catch (e: Exception) {
        Verdict.UNKNOWN // offline / bad key: allow
    }
}
