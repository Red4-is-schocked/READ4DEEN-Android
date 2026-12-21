package com.read4deen.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbCloudy
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// ---------------------------------------------------------------------------------------------
// Models
// ---------------------------------------------------------------------------------------------

data class PrayerData(
    val timings: Map<String, String>,
    val hijriDay: String,
    val hijriMonthEn: String,
    val hijriMonthAr: String,
    val hijriYear: String,
    val timezone: String,
) {
    companion object {
        fun parse(body: String): PrayerData {
            val data = JSONObject(body).getJSONObject("data")
            val t = data.getJSONObject("timings")
            val timings = HashMap<String, String>()
            for (k in t.keys()) timings[k] = t.getString(k)
            val hijri = data.getJSONObject("date").getJSONObject("hijri")
            val month = hijri.getJSONObject("month")
            return PrayerData(
                timings = timings,
                hijriDay = hijri.getString("day"),
                hijriMonthEn = month.getString("en"),
                hijriMonthAr = month.getString("ar"),
                hijriYear = hijri.getString("year"),
                timezone = data.getJSONObject("meta").getString("timezone"),
            )
        }
    }
}

data class CalcMethod(val id: Int, val name: String)

data class PrayerItem(
    val id: String,
    val name: String,
    val arabic: String,
    val icon: ImageVector,
    val date: Long,          // epoch millis
    val isPrayer: Boolean,
)

class PrayerSchedule private constructor(
    val items: List<PrayerItem>,
    private val timeFormat: DateFormat,
) {
    data class Upcoming(val next: PrayerItem, val nextDate: Long, val previousDate: Long)

    private class Def(val key: String, val name: String, val arabic: String, val icon: ImageVector, val isPrayer: Boolean)

    fun timeString(millis: Long): String = timeFormat.format(Date(millis))

    fun upcoming(now: Long): Upcoming {
        val prayers = items.filter { it.isPrayer }
        val next = prayers.firstOrNull { it.date > now }
        if (next != null) {
            val previous = prayers.lastOrNull { it.date <= now }?.date ?: (prayers.last().date - DAY)
            return Upcoming(next, next.date, previous)
        }
        // After Isha: next is tomorrow's Fajr (today's Fajr + 24h is accurate to within a couple of minutes).
        val fajr = prayers.first()
        return Upcoming(fajr, fajr.date + DAY, prayers.last().date)
    }

    companion object {
        private const val DAY = 86_400_000L

        private val defs = listOf(
            Def("Fajr", "Fajr", "الفجر", Icons.Filled.NightsStay, true),
            Def("Sunrise", "Sunrise", "الشروق", Icons.Filled.WbTwilight, false),
            Def("Dhuhr", "Dhuhr", "الظهر", Icons.Filled.WbSunny, true),
            Def("Asr", "Asr", "العصر", Icons.Filled.WbCloudy, true),
            Def("Maghrib", "Maghrib", "المغرب", Icons.Filled.Brightness4, true),
            Def("Isha", "Isha", "العشاء", Icons.Filled.Bedtime, true),
        )

        fun from(data: PrayerData, now: Long = System.currentTimeMillis()): PrayerSchedule? {
            val tz = TimeZone.getTimeZone(data.timezone)   // unknown ids fall back to GMT; Aladhan always sends a valid one
            val built = ArrayList<PrayerItem>()
            for (def in defs) {
                val raw = data.timings[def.key] ?: continue
                val millis = timeOf(raw, tz, now) ?: continue
                built.add(PrayerItem(def.key, def.name, def.arabic, def.icon, millis, def.isPrayer))
            }
            if (built.size != defs.size) return null
            val format = DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault())
            format.timeZone = tz
            return PrayerSchedule(built, format)
        }

        private fun timeOf(raw: String, tz: TimeZone, now: Long): Long? {
            val parts = raw.take(5).split(":")
            if (parts.size != 2) return null
            val h = parts[0].trim().toIntOrNull() ?: return null
            val m = parts[1].trim().toIntOrNull() ?: return null
            val cal = Calendar.getInstance(tz)
            cal.timeInMillis = now
            cal.set(Calendar.HOUR_OF_DAY, h)
            cal.set(Calendar.MINUTE, m)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Service: prayer times from the free Aladhan API (https://aladhan.com/prayer-times-api)
// ---------------------------------------------------------------------------------------------

object PrayerService {
    suspend fun fetch(latitude: Double, longitude: Double, method: Int): Pair<PrayerData, String> {
        val day = SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date())
        val url = "https://api.aladhan.com/v1/timings/$day?latitude=$latitude&longitude=$longitude&method=$method"
        val body = Net.get(url)
        return PrayerData.parse(body) to body
    }
}

// ---------------------------------------------------------------------------------------------
// Store: gets the device location, then loads today's prayer times for it
// ---------------------------------------------------------------------------------------------

object PrayerStore {
    enum class Phase { Idle, Locating, Loading, Loaded, Denied, Failed }

    val methods = listOf(
        CalcMethod(3, "Muslim World League"),
        CalcMethod(21, "Morocco"),
        CalcMethod(5, "Egyptian General Authority"),
        CalcMethod(4, "Umm Al-Qura, Makkah"),
        CalcMethod(2, "ISNA (North America)"),
        CalcMethod(1, "Karachi"),
        CalcMethod(13, "Turkey (Diyanet)"),
        CalcMethod(12, "France (UOIF)"),
        CalcMethod(19, "Algeria"),
        CalcMethod(18, "Tunisia"),
    )

    // Used until the user picks a method by hand.
    private val countryMethods = mapOf(
        "MA" to 21, "DZ" to 19, "TN" to 18, "EG" to 5, "SA" to 4,
        "TR" to 13, "FR" to 12, "US" to 2, "CA" to 2, "PK" to 1,
    )

    var phase by mutableStateOf(Phase.Idle)
        private set
    var data by mutableStateOf<PrayerData?>(null)
        private set
    var placeName by mutableStateOf("")
        private set
    var method by mutableStateOf(3)
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var rawBody: String? = null
    private var lastLocation: Location? = null
    private var lastFetch = 0L
    private var isLoading = false
    private var pending: Location? = null

    private const val CACHE_KEY = "prayerCache.v1"

    fun init() {
        method = Prefs.sp.getInt("prayerMethod", 3)
        readCache()?.let { (body, place) ->
            try {
                data = PrayerData.parse(body)
                rawBody = body
                placeName = place
                phase = Phase.Loaded
            } catch (_: Exception) {
            }
        }
    }

    fun hasPermission(): Boolean {
        val ctx = Graph.app
        return ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    // MARK: Public

    fun start(force: Boolean = false) {
        if (!force && System.currentTimeMillis() - lastFetch < 600_000L && data != null) return
        if (!hasPermission()) {
            if (data == null) phase = Phase.Denied
            return
        }
        if (data == null) phase = Phase.Locating
        requestLocation()
    }

    fun chooseMethod(id: Int) {
        method = id
        Prefs.sp.edit().putInt("prayerMethod", id).putBoolean("prayerMethodManual", true).apply()
        val loc = lastLocation
        if (loc != null) scope.launch { load(loc) } else start(force = true)
    }

    // MARK: Location

    @SuppressLint("MissingPermission")
    private fun requestLocation() {
        val ctx = Graph.app
        val lm = ctx.getSystemService(LocationManager::class.java)
        if (lm == null) {
            if (data == null) phase = Phase.Failed
            return
        }
        try {
            val enabled = lm.getProviders(true)
            val provider = when {
                enabled.contains(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                enabled.contains(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                else -> null
            }
            val lastKnown = enabled.mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }

            if (provider == null) {
                if (lastKnown != null) onLocation(lastKnown) else if (data == null) phase = Phase.Failed
                return
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                lm.getCurrentLocation(provider, null, ctx.mainExecutor) { loc ->
                    if (loc != null) {
                        onLocation(loc)
                    } else if (lastKnown != null) {
                        onLocation(lastKnown)
                    } else if (data == null) {
                        phase = Phase.Failed
                    }
                }
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) = onLocation(location)
                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                if (lastKnown != null) onLocation(lastKnown)
            }
        } catch (_: SecurityException) {
            if (data == null) phase = Phase.Denied
        } catch (_: Exception) {
            if (data == null) phase = Phase.Failed
        }
    }

    private fun onLocation(location: Location) {
        lastLocation = location
        scope.launch { load(location) }
    }

    // MARK: Loading

    private suspend fun load(location: Location) {
        if (isLoading) {
            pending = location
            return
        }
        isLoading = true
        if (data == null) phase = Phase.Loading

        val geo = geocode(location)
        val sp = Prefs.sp
        if (!sp.getBoolean("prayerMethodManual", false)) {
            val auto = geo.second?.let { countryMethods[it] }
            if (auto != null) {
                method = auto
                sp.edit().putInt("prayerMethod", auto).apply()
            }
        }

        try {
            val (result, body) = PrayerService.fetch(location.latitude, location.longitude, method)
            data = result
            rawBody = body
            if (geo.first.isNotEmpty()) placeName = geo.first
            phase = Phase.Loaded
            lastFetch = System.currentTimeMillis()
            writeCache()
        } catch (e: CancellationException) {
            isLoading = false
            throw e
        } catch (_: Exception) {
            if (data == null) phase = Phase.Failed
        }

        isLoading = false
        val next = pending
        if (next != null) {
            pending = null
            load(next)
        }
    }

    /** Returns (place name, ISO country code). */
    @Suppress("DEPRECATION")
    private suspend fun geocode(location: Location): Pair<String, String?> = withContext(Dispatchers.IO) {
        try {
            if (!Geocoder.isPresent()) return@withContext "" to null
            val list = Geocoder(Graph.app, Locale.getDefault()).getFromLocation(location.latitude, location.longitude, 1)
            val a = list?.firstOrNull() ?: return@withContext "" to null
            val name = listOfNotNull(a.locality ?: a.adminArea, a.countryName).joinToString(", ")
            name to a.countryCode
        } catch (_: Exception) {
            "" to null
        }
    }

    // MARK: Cache (so today's times show instantly, even offline)

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun readCache(): Pair<String, String>? {
        val raw = Prefs.sp.getString(CACHE_KEY, null) ?: return null
        return try {
            val o = JSONObject(raw)
            if (o.getString("day") != todayKey()) null else o.getString("body") to o.getString("place")
        } catch (_: Exception) {
            null
        }
    }

    private fun writeCache() {
        val body = rawBody ?: return
        val o = JSONObject().put("body", body).put("place", placeName).put("day", todayKey())
        Prefs.sp.edit().putString(CACHE_KEY, o.toString()).apply()
    }
}
