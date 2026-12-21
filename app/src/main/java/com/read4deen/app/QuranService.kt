package com.read4deen.app

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import kotlin.random.Random

/**
 * Fetches Quran data from the free AlQuran Cloud API (https://alquran.cloud).
 * Responses are cached on disk, so anything you have opened once works offline.
 * The app is Arabic-only: the text always comes from the API (quran-uthmani), never retyped.
 */
object QuranService {
    private const val BASE = "https://api.alquran.cloud/v1"
    private const val ARABIC_EDITION = "quran-uthmani"

    @Volatile
    private var surahMemory: List<Surah>? = null

    fun cachedSurahs(): List<Surah>? = surahMemory

    private fun cacheDir(): File = Graph.app.cacheDir

    suspend fun fetchSurahs(): List<Surah> {
        val list = load("$BASE/surah", "surahs.json") { root ->
            val arr = root.getJSONArray("data")
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Surah(
                    number = o.getInt("number"),
                    name = o.getString("name"),
                    englishName = o.getString("englishName"),
                    englishNameTranslation = o.getString("englishNameTranslation"),
                    numberOfAyahs = o.getInt("numberOfAyahs"),
                    revelationType = o.optString("revelationType", ""),
                )
            }
        }
        surahMemory = list
        return list
    }

    suspend fun fetchAyahs(surah: Int): List<AyahRow> =
        load("$BASE/surah/$surah/$ARABIC_EDITION", "surah-$surah-ar.json") { root ->
            val arr = root.getJSONObject("data").getJSONArray("ayahs")
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                AyahRow(o.getInt("numberInSurah"), o.getString("text"))
            }
        }

    private suspend fun <T> load(url: String, cacheName: String, parse: (JSONObject) -> T): T =
        withContext(Dispatchers.IO) {
            val file = File(cacheDir(), cacheName)
            try {
                val body = Net.get(url)
                val parsed = parse(JSONObject(body))
                try { file.writeText(body) } catch (_: Exception) { }
                parsed
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (file.exists()) {
                    try {
                        parse(JSONObject(file.readText()))
                    } catch (_: Exception) {
                        throw e
                    }
                } else {
                    throw e
                }
            }
        }

    /**
     * Picks a random ayah. The Arabic comes straight from the API (never retyped).
     * Very long ayahs, and ayah 1 of surahs that carry the Bismillah inside the text, are skipped
     * so the quote reads cleanly.
     */
    suspend fun randomQuote(): Quote {
        var lastError: Exception = java.io.IOException("No verse")
        repeat(6) {
            val number = Random.nextInt(1, 6237)
            try {
                val body = Net.get("$BASE/ayah/$number/$ARABIC_EDITION")
                val data = JSONObject(body).getJSONObject("data")
                val surah = data.getJSONObject("surah")
                val surahNumber = surah.getInt("number")
                val inSurah = data.getInt("numberInSurah")
                val text = data.getString("text")

                val carriesBismillah = inSurah == 1 && surahNumber != 1 && surahNumber != 9
                if (carriesBismillah || text.length > 320) return@repeat

                return Quote(
                    surah = surahNumber,
                    ayah = inSurah,
                    arabic = text,
                    surahArabic = surah.getString("name"),
                    surahEnglish = surah.getString("englishName"),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError
    }
}
