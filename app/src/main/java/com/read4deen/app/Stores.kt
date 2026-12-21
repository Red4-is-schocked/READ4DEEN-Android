package com.read4deen.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/** Where the reader stopped, plus the Arabic font size. */
object ReadingState {
    var lastRead by mutableIntStateOf(0)
        private set
    var lastReadName by mutableStateOf("")
        private set
    var lastReadArabic by mutableStateOf("")
        private set
    var arabicSize by mutableFloatStateOf(28f)
        private set

    fun init() {
        val sp = Prefs.sp
        lastRead = sp.getInt("lastReadSurah", 0)
        lastReadName = sp.getString("lastReadName", "") ?: ""
        lastReadArabic = sp.getString("lastReadArabic", "") ?: ""
        arabicSize = sp.getFloat("arabicFontSize", 28f)
    }

    fun setLastRead(number: Int, name: String, arabic: String) {
        lastRead = number
        lastReadName = name
        lastReadArabic = arabic
        Prefs.sp.edit()
            .putInt("lastReadSurah", number)
            .putString("lastReadName", name)
            .putString("lastReadArabic", arabic)
            .apply()
    }

    fun changeSize(delta: Float) {
        arabicSize = (arabicSize + delta).coerceIn(20f, 44f)
        Prefs.sp.edit().putFloat("arabicFontSize", arabicSize).apply()
    }
}

object BookmarkStore {
    private const val KEY = "bookmarks.v1"
    val items = mutableStateListOf<Bookmark>()

    fun init() {
        val raw = Prefs.sp.getString(KEY, null) ?: return
        try {
            val arr = JSONArray(raw)
            val list = ArrayList<Bookmark>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(Bookmark(o.getInt("surah"), o.getInt("ayah"), o.getString("englishName"), o.getString("arabicName")))
            }
            items.clear()
            items.addAll(list)
        } catch (_: Exception) {
        }
    }

    fun contains(b: Bookmark): Boolean = items.any { it.id == b.id }

    fun toggle(b: Bookmark) {
        val index = items.indexOfFirst { it.id == b.id }
        if (index >= 0) items.removeAt(index) else items.add(0, b)
        save()
    }

    private fun save() {
        val arr = JSONArray()
        for (b in items) {
            arr.put(
                JSONObject()
                    .put("surah", b.surah)
                    .put("ayah", b.ayah)
                    .put("englishName", b.englishName)
                    .put("arabicName", b.arabicName)
            )
        }
        Prefs.sp.edit().putString(KEY, arr.toString()).apply()
    }
}

// ---------------------------------------------------------------------------------------------
// Dhikr
// ---------------------------------------------------------------------------------------------

enum class DhikrKind { Tasbih, Istighfar }

data class Dhikr(
    val id: String,
    val kind: DhikrKind,
    val short: String,
    val transliteration: String,
    val arabic: String,
    val meaning: String,      // English text, translated with L()
    val defaultTarget: Int,
)

object DhikrCatalog {
    val all: List<Dhikr> = listOf(
        Dhikr("subhanallah", DhikrKind.Tasbih, "SubhanAllah", "Subhan Allah",
            "سُبْحَانَ ٱللَّهِ", "Glory be to Allah", 33),
        Dhikr("alhamdulillah", DhikrKind.Tasbih, "Alhamdulillah", "Alhamdu lillah",
            "ٱلْحَمْدُ لِلَّهِ", "All praise is for Allah", 33),
        Dhikr("allahuakbar", DhikrKind.Tasbih, "Allahu Akbar", "Allahu Akbar",
            "ٱللَّهُ أَكْبَرُ", "Allah is the Greatest", 34),
        Dhikr("lailaha", DhikrKind.Tasbih, "La ilaha illa Allah", "La ilaha illa Allah",
            "لَا إِلَٰهَ إِلَّا ٱللَّهُ", "There is no god but Allah", 100),
        Dhikr("bihamdih", DhikrKind.Tasbih, "SubhanAllahi wa bihamdihi", "Subhan Allahi wa bihamdihi",
            "سُبْحَانَ ٱللَّهِ وَبِحَمْدِهِ", "Glory and praise be to Allah", 100),
        Dhikr("hawqala", DhikrKind.Tasbih, "La hawla", "La hawla wa la quwwata illa billah",
            "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِٱللَّهِ", "There is no power nor strength except with Allah", 100),
        Dhikr("salawat", DhikrKind.Tasbih, "Salawat", "Allahumma salli 'ala Muhammad",
            "ٱللَّهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ", "O Allah, send blessings upon Muhammad", 100),

        Dhikr("astaghfirullah", DhikrKind.Istighfar, "Astaghfirullah", "Astaghfirullah",
            "أَسْتَغْفِرُ ٱللَّهَ", "I seek Allah's forgiveness", 100),
        Dhikr("istighfarfull", DhikrKind.Istighfar, "Full istighfar",
            "Astaghfirullah al-'Azeem alladhi la ilaha illa huwa al-Hayyul-Qayyum wa atubu ilayh",
            "أَسْتَغْفِرُ ٱللَّهَ ٱلْعَظِيمَ ٱلَّذِي لَا إِلَٰهَ إِلَّا هُوَ ٱلْحَيَّ ٱلْقَيُّومَ وَأَتُوبُ إِلَيْهِ",
            "I seek forgiveness from Allah the Almighty, there is no god but He, the Ever-Living, the Sustainer, and I repent to Him", 3),
        Dhikr("rabbighfir", DhikrKind.Istighfar, "Rabbi ighfir li", "Rabbi ighfir li",
            "رَبِّ ٱغْفِرْ لِي", "My Lord, forgive me", 100),
    )

    fun items(kind: DhikrKind): List<Dhikr> = all.filter { it.kind == kind }
}

data class DhikrState(
    val count: Int = 0,
    val total: Int = 0,
    val rounds: Int = 0,
    val target: Int = 33,
)

object DhikrStore {
    private const val KEY = "dhikr.v1"
    val states = mutableStateMapOf<String, DhikrState>()

    fun init() {
        val raw = Prefs.sp.getString(KEY, null) ?: return
        try {
            val root = JSONObject(raw)
            for (id in root.keys()) {
                val o = root.getJSONObject(id)
                states[id] = DhikrState(o.getInt("count"), o.getInt("total"), o.getInt("rounds"), o.getInt("target"))
            }
        } catch (_: Exception) {
        }
    }

    fun state(d: Dhikr): DhikrState = states[d.id] ?: DhikrState(0, 0, 0, d.defaultTarget)

    /** Adds one to the counter. Returns true when this tap completed a round. */
    fun tap(d: Dhikr): Boolean {
        var s = state(d)
        var count = s.count
        if (s.target > 0 && count >= s.target) count = 0
        count += 1
        var rounds = s.rounds
        var completed = false
        if (s.target > 0 && count == s.target) {
            rounds += 1
            completed = true
        }
        s = s.copy(count = count, total = s.total + 1, rounds = rounds)
        states[d.id] = s
        save()
        return completed
    }

    fun reset(d: Dhikr) {
        states[d.id] = state(d).copy(count = 0, rounds = 0)
        save()
    }

    fun setTarget(target: Int, d: Dhikr) {
        var s = state(d).copy(target = target)
        if (target > 0 && s.count > target) s = s.copy(count = 0)
        states[d.id] = s
        save()
    }

    private fun save() {
        val root = JSONObject()
        for ((id, s) in states) {
            root.put(id, JSONObject().put("count", s.count).put("total", s.total).put("rounds", s.rounds).put("target", s.target))
        }
        Prefs.sp.edit().putString(KEY, root.toString()).apply()
    }
}
