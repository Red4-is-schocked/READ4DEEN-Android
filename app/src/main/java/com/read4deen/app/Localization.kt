package com.read4deen.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject

/**
 * Very small in-app translation system. English text is the key; anything missing falls back to English.
 * The tables live in assets/strings.json. `code` is Compose state, so every screen that calls L()
 * updates the moment the language changes.
 */
object Localizer {
    var code by mutableStateOf("en")

    private var table: Map<String, Map<String, String>> = emptyMap()

    fun init(context: Context) {
        try {
            val raw = context.assets.open("strings.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(raw)
            val result = HashMap<String, Map<String, String>>()
            for (lang in root.keys()) {
                val obj = root.getJSONObject(lang)
                val map = HashMap<String, String>(obj.length() * 2)
                for (key in obj.keys()) map[key] = obj.getString(key)
                result[lang] = map
            }
            table = result
        } catch (_: Exception) {
            table = emptyMap()
        }
    }

    fun t(key: String): String = table[code]?.get(key) ?: key
}

fun L(key: String): String = Localizer.t(key)
