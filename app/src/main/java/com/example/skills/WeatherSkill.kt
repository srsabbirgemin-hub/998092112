package com.example.skills

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class WeatherSnapshot(
    val locationLabel: String,
    val latitude: Double,
    val longitude: Double,
    val temperatureC: Double,
    val apparentTempC: Double,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val conditionLabel: String,
    val dailySummary: List<String>
)

object WeatherSkill {

    private val moshi: Moshi by lazy { Moshi.Builder().build() }
    private val mapAdapter by lazy {
        moshi.adapter<Map<String, Any?>>(
            Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        )
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val weatherKeywords = listOf(
        "weather", "forecast", "temperature", "rain", "humidity", "climate",
        "আবহাওয়া", "আবহাওয়া", "তাপমাত্রা", "বৃষ্টি", "গরম", "শীত"
    )

    private val englishCityRegex = Regex(
        pattern = """(?:weather|forecast|temperature)\s+(?:in|of|at|for)\s+([A-Za-z][A-Za-z\s\-]{1,40})""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val trailingEnglishStopWords = listOf(
        "right now", "today", "tonight", "tomorrow", "now", "currently", "please", "this week"
    )

    private val bengaliCityRegex = Regex(
        pattern = """([A-Za-z\u0980-\u09FF\-]{2,30})(?:এর|র)?\s+(?:আবহাওয়া|আবহাওয়া|তাপমাত্রা|বৃষ্টি)""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    fun extractCityFromPrompt(prompt: String): String? {
        val trimmed = prompt.trim()
        if (weatherKeywords.none { trimmed.contains(it, ignoreCase = true) }) {
            return null
        }
        englishCityRegex.find(trimmed)?.groupValues?.getOrNull(1)?.trim()?.let { rawCity ->
            var city = rawCity.trimEnd('?', '.', '!', ',', ' ')
            for (stop in trailingEnglishStopWords) {
                val idx = city.lowercase().indexOf(" $stop")
                if (idx > 0) {
                    city = city.substring(0, idx).trim()
                }
            }
            if (city.isNotEmpty()) return city
        }
        bengaliCityRegex.find(trimmed)?.groupValues?.getOrNull(1)?.trim()?.let { city ->
            val cleaned = city.removeSuffix("এর").removeSuffix("র").trim()
            if (cleaned.isNotEmpty() && cleaned !in listOf("আজকের", "আজ", "বর্তমান", "এখনকার", "today", "current")) {
                return mapCommonBengaliCity(cleaned)
            }
        }
        if (trimmed.contains("ঢাকা") || trimmed.contains("dhaka", ignoreCase = true)) return "Dhaka"
        if (trimmed.contains("চট্টগ্রাম") || trimmed.contains("chattogram", ignoreCase = true) || trimmed.contains("chittagong", ignoreCase = true)) return "Chattogram"
        if (trimmed.contains("সিলেট") || trimmed.contains("sylhet", ignoreCase = true)) return "Sylhet"
        if (trimmed.contains("কলকাতা") || trimmed.contains("kolkata", ignoreCase = true)) return "Kolkata"
        return null
    }

    private fun mapCommonBengaliCity(raw: String): String = when (raw) {
        "ঢাকা" -> "Dhaka"
        "চট্টগ্রাম" -> "Chattogram"
        "সিলেট" -> "Sylhet"
        "রাজশাহী" -> "Rajshahi"
        "খুলনা" -> "Khulna"
        "বরিশাল" -> "Barishal"
        "রংপুর" -> "Rangpur"
        "কলকাতা" -> "Kolkata"
        "লন্ডন" -> "London"
        "টোকিও" -> "Tokyo"
        "দুবাই" -> "Dubai"
        else -> raw
    }

    suspend fun fetchLiveWeather(cityQuery: String): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        try {
            val cleanCity = mapCommonBengaliCity(cityQuery.trim()).take(80)
            if (cleanCity.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("City name is empty"))
            }

            val encoded = URLEncoder.encode(cleanCity, "UTF-8")
            val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json"
            val geoJson = client.newCall(Request.Builder().url(geoUrl).build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Geocoding HTTP ${resp.code}"))
                }
                resp.body?.string().orEmpty()
            }

            val geoObj = mapAdapter.fromJson(geoJson).orEmpty()
            val results = geoObj["results"] as? List<*>
            val firstResult = results?.firstOrNull() as? Map<*, *>
                ?: return@withContext Result.failure(IllegalStateException("Location '$cleanCity' not found"))

            val name = (firstResult["name"] as? String)?.ifBlank { cleanCity } ?: cleanCity
            val country = (firstResult["country"] as? String).orEmpty()
            val lat = (firstResult["latitude"] as? Number)?.toDouble()
                ?: return@withContext Result.failure(IllegalStateException("Missing latitude"))
            val lon = (firstResult["longitude"] as? Number)?.toDouble()
                ?: return@withContext Result.failure(IllegalStateException("Missing longitude"))
            val label = if (country.isNotBlank()) "$name, $country" else name

            val forecastUrl =
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=3"

            val forecastJson = client.newCall(Request.Builder().url(forecastUrl).build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Weather forecast HTTP ${resp.code}"))
                }
                resp.body?.string().orEmpty()
            }

            val snapshot = parseForecastJson(forecastJson, label, lat, lon)
                ?: return@withContext Result.failure(IllegalStateException("Invalid forecast payload"))
            Result.success(snapshot)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parseForecastJson(
        rawJson: String,
        locationLabel: String,
        lat: Double,
        lon: Double
    ): WeatherSnapshot? {
        return try {
            val root = mapAdapter.fromJson(rawJson) ?: return null
            val current = root["current"] as? Map<*, *> ?: return null
            val temp = (current["temperature_2m"] as? Number)?.toDouble() ?: return null
            val apparent = (current["apparent_temperature"] as? Number)?.toDouble() ?: temp
            val humidity = (current["relative_humidity_2m"] as? Number)?.toInt() ?: 0
            val wind = (current["wind_speed_10m"] as? Number)?.toDouble() ?: 0.0
            val code = (current["weather_code"] as? Number)?.toInt() ?: 0

            val dailyList = mutableListOf<String>()
            val daily = root["daily"] as? Map<*, *>
            if (daily != null) {
                val dates = daily["time"] as? List<*>
                val maxTemps = daily["temperature_2m_max"] as? List<*>
                val minTemps = daily["temperature_2m_min"] as? List<*>
                val codes = daily["weather_code"] as? List<*>
                val count = dates?.size ?: 0
                for (i in 0 until count) {
                    val d = dates?.getOrNull(i) as? String ?: ""
                    val hi = (maxTemps?.getOrNull(i) as? Number)?.toDouble()
                    val lo = (minTemps?.getOrNull(i) as? Number)?.toDouble()
                    val dc = (codes?.getOrNull(i) as? Number)?.toInt() ?: 0
                    if (d.isNotBlank() && hi != null && lo != null) {
                        dailyList.add("$d: ${lo}°C–${hi}°C (${weatherCodeToDescription(dc)})")
                    }
                }
            }

            WeatherSnapshot(
                locationLabel = locationLabel,
                latitude = lat,
                longitude = lon,
                temperatureC = temp,
                apparentTempC = apparent,
                humidityPercent = humidity,
                windSpeedKmh = wind,
                conditionLabel = weatherCodeToDescription(code),
                dailySummary = dailyList
            )
        } catch (_: Exception) {
            null
        }
    }

    fun weatherCodeToDescription(code: Int): String = when (code) {
        0 -> "Clear sky"
        1, 2, 3 -> "Partly cloudy"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Drizzle"
        61, 63, 65 -> "Rain"
        71, 73, 75 -> "Snow"
        80, 81, 82 -> "Rain showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Mixed conditions"
    }
}
