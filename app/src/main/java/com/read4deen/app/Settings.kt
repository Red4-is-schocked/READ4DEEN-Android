package com.read4deen.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.util.Locale

enum class AppTheme(val raw: String, val icon: ImageVector) {
    System("system", Icons.Filled.BrightnessMedium),
    Light("light", Icons.Filled.LightMode),
    Dark("dark", Icons.Filled.DarkMode);

    val title: String
        get() = when (this) {
            System -> L("System")
            Light -> L("Light")
            Dark -> L("Dark")
        }

    companion object {
        fun from(raw: String?) = entries.firstOrNull { it.raw == raw } ?: System
    }
}

/** How Rafiq answers: quick and short, everyday, or thorough. */
enum class AIMode(val raw: String, val icon: ImageVector) {
    Fast("fast", Icons.Filled.Bolt),
    Balanced("balanced", Icons.Filled.Balance),
    Deep("deep", Icons.Filled.Psychology);

    val title: String
        get() = when (this) {
            Fast -> L("Fast")
            Balanced -> L("Balanced")
            Deep -> L("Deep")
        }

    val detail: String
        get() = when (this) {
            Fast -> L("Quick, short answers")
            Balanced -> L("Everyday answers")
            Deep -> L("Thorough answers")
        }

    /** null means "use the model typed in Settings". */
    val modelOverride: String?
        get() = when (this) {
            Fast -> "gemini-flash-lite-latest"
            Balanced -> null
            Deep -> "gemini-pro-latest"
        }

    val styleHint: String
        get() = when (this) {
            Fast -> "MODE: FAST. Answer in one to three short sentences. No preamble, no lists. Add detail only if the person asks for it."
            Balanced -> "MODE: BALANCED. Follow the STYLE section above."
            Deep -> "MODE: DEEP. Be thorough: explain the reasoning, mention scholarly views where they differ, and give evidence from the Quran and sunnah you are sure of. Up to about eight short paragraphs."
        }

    companion object {
        fun from(raw: String?) = entries.firstOrNull { it.raw == raw } ?: Balanced
    }
}

data class AppLanguage(
    val code: String,
    val native: String,
    val aiName: String,   // language name given to the AI friend
    val rtl: Boolean,
) {
    companion object {
        val all = listOf(
            AppLanguage("en", "English", "English", false),
            AppLanguage("ar", "العربية", "Arabic", true),
            AppLanguage("fr", "Français", "French", false),
            AppLanguage("tr", "Türkçe", "Turkish", false),
            AppLanguage("ur", "اردو", "Urdu", true),
            AppLanguage("id", "Bahasa Indonesia", "Indonesian", false),
        )

        fun find(code: String): AppLanguage = all.firstOrNull { it.code == code } ?: all[0]
    }
}

/** Plain SharedPreferences, shared by the stores. */
object Prefs {
    lateinit var sp: SharedPreferences
        private set

    fun init(context: Context) {
        sp = context.getSharedPreferences("read4deen", Context.MODE_PRIVATE)
    }
}

/** The Gemini key is kept in EncryptedSharedPreferences (Android Keystore), with a plain fallback if that fails. */
object SecureStore {
    private var sp: SharedPreferences? = null

    fun init(context: Context) {
        sp = try {
            val masterKey = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
            EncryptedSharedPreferences.create(
                context,
                "read4deen_secure",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        } catch (_: Exception) {
            context.getSharedPreferences("read4deen_secure_fallback", Context.MODE_PRIVATE)
        }
    }

    fun get(key: String): String? = try { sp?.getString(key, null) } catch (_: Exception) { null }

    fun set(key: String, value: String) {
        try { sp?.edit()?.putString(key, value)?.apply() } catch (_: Exception) { }
    }

    fun delete(key: String) {
        try { sp?.edit()?.remove(key)?.apply() } catch (_: Exception) { }
    }
}

object AppSettings {
    private const val KEY_ACCOUNT = "geminiKey"

    var theme by mutableStateOf(AppTheme.System)
        private set
    var languageCode by mutableStateOf("en")
        private set
    var geminiModel by mutableStateOf("gemini-flash-latest")
        private set
    var aiMode by mutableStateOf(AIMode.Balanced)
        private set
    var hasKey by mutableStateOf(false)
        private set

    val isRtl: Boolean get() = AppLanguage.find(languageCode).rtl
    val apiKey: String get() = SecureStore.get(KEY_ACCOUNT) ?: ""

    fun init() {
        val sp = Prefs.sp
        theme = AppTheme.from(sp.getString("appTheme", null))

        var device = Locale.getDefault().language
        if (device == "in") device = "id"   // Java still reports the legacy code for Indonesian
        val chosen = sp.getString("appLanguage", null) ?: device
        val code = if (AppLanguage.all.any { it.code == chosen }) chosen else "en"
        languageCode = code
        Localizer.code = code

        aiMode = AIMode.from(sp.getString("aiMode", null))
        geminiModel = sp.getString("geminiModel", null) ?: "gemini-flash-latest"
        hasKey = apiKey.isNotEmpty()
    }

    fun chooseTheme(value: AppTheme) {
        theme = value
        Prefs.sp.edit().putString("appTheme", value.raw).apply()
    }

    fun setLanguage(code: String) {
        languageCode = code
        Localizer.code = code
        Prefs.sp.edit().putString("appLanguage", code).apply()
    }

    fun setModel(value: String) {
        geminiModel = value
        Prefs.sp.edit().putString("geminiModel", value).apply()
    }

    fun setMode(value: AIMode) {
        aiMode = value
        Prefs.sp.edit().putString("aiMode", value.raw).apply()
    }

    fun saveKey(key: String) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) return
        SecureStore.set(KEY_ACCOUNT, trimmed)
        hasKey = true
    }

    fun removeKey() {
        SecureStore.delete(KEY_ACCOUNT)
        hasKey = false
    }
}
