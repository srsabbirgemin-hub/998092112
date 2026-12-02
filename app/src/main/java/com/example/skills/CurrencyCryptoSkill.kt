package com.example.skills

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale
import java.util.concurrent.TimeUnit

data class MarketRatesSnapshot(
    val baseCurrency: String,
    val fiatRates: Map<String, Double>,
    val cryptoRatesUsd: Map<String, Double>,
    val bdtPerUsd: Double
) {
    fun toPromptContext(): String = buildString {
        appendLine("[Live Currency & Crypto Market Rates]")
        appendLine("USD -> BDT: ${String.format(Locale.US, "%.2f", bdtPerUsd)}")
        fiatRates.forEach { (code, rate) ->
            appendLine("1 $baseCurrency = ${String.format(Locale.US, "%.4f", rate)} $code")
        }
        if (cryptoRatesUsd.isNotEmpty()) {
            cryptoRatesUsd.forEach { (coin, usdPrice) ->
                val bdtPrice = usdPrice * bdtPerUsd
                appendLine("$coin: $${String.format(Locale.US, "%.2f", usdPrice)} USD (৳${String.format(Locale.US, "%.0f", bdtPrice)} BDT)")
            }
        }
    }
}

object CurrencyCryptoSkill {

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

    private val financeTriggers = listOf(
        "bdt", "usd", "eur", "gbp", "inr", "sar", "aed", "myr", "sgd",
        "dollar", "taka", "euro", "bitcoin", "btc", "ethereum", "eth", "solana", "crypto",
        "ডলার", "টাকা", "ইউরো", "পাউন্ড", "বিটকয়েন", "বিটকয়েন", "ক্রিপ্টো", "রেট"
    )

    private val pairRegex = Regex(
        pattern = """\b([A-Z]{3})\s*(?:to|in|->|=)\s*([A-Z]{3})\b""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    fun isFinanceQuery(prompt: String): Boolean {
        val lower = prompt.lowercase(Locale.US)
        if (pairRegex.containsMatchIn(prompt)) return true
        return financeTriggers.any { lower.contains(it) }
    }

    suspend fun fetchLiveRates(baseCurrency: String = "USD"): Result<MarketRatesSnapshot> =
        withContext(Dispatchers.IO) {
            try {
                val base = baseCurrency.trim().uppercase(Locale.US).ifEmpty { "USD" }
                val fxUrl = "https://open.er-api.com/v6/latest/$base"
                val fxJson = client.newCall(Request.Builder().url(fxUrl).build()).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("FX API HTTP ${resp.code}"))
                    }
                    resp.body?.string().orEmpty()
                }
                val parsedFiat = parseFiatRatesJson(fxJson)
                if (parsedFiat.isEmpty()) {
                    return@withContext Result.failure(IllegalStateException("Empty FX rates payload"))
                }

                val bdtPerUsd = if (base == "USD") {
                    parsedFiat["BDT"] ?: 120.0
                } else {
                    val usdRate = parsedFiat["USD"] ?: 0.0
                    val bdtRate = parsedFiat["BDT"] ?: 0.0
                    if (usdRate > 0.0 && bdtRate > 0.0) bdtRate / usdRate else 120.0
                }

                val cryptoMap = fetchCryptoPricesSafe()
                val keyCurrencies = listOf("BDT", "USD", "EUR", "GBP", "INR", "SAR", "AED", "JPY", "MYR", "SGD")
                val filteredFiat = keyCurrencies.mapNotNull { code ->
                    parsedFiat[code]?.let { code to it }
                }.toMap()

                Result.success(
                    MarketRatesSnapshot(
                        baseCurrency = base,
                        fiatRates = filteredFiat,
                        cryptoRatesUsd = cryptoMap,
                        bdtPerUsd = bdtPerUsd
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun fetchCryptoPricesSafe(): Map<String, Double> {
        return try {
            val url = "https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum,solana&vs_currencies=usd"
            client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                if (!resp.isSuccessful) return emptyMap()
                parseCryptoJson(resp.body?.string().orEmpty())
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun parseFiatRatesJson(rawJson: String): Map<String, Double> {
        return try {
            val root = mapAdapter.fromJson(rawJson) ?: return emptyMap()
            val ratesObj = root["rates"] as? Map<*, *> ?: return emptyMap()
            val out = linkedMapOf<String, Double>()
            ratesObj.forEach { (k, v) ->
                val code = k as? String
                val rate = (v as? Number)?.toDouble()
                if (code != null && rate != null) {
                    out[code] = rate
                }
            }
            out
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun parseCryptoJson(rawJson: String): Map<String, Double> {
        return try {
            val root = mapAdapter.fromJson(rawJson) ?: return emptyMap()
            val out = linkedMapOf<String, Double>()
            listOf("bitcoin" to "Bitcoin (BTC)", "ethereum" to "Ethereum (ETH)", "solana" to "Solana (SOL)")
                .forEach { (id, label) ->
                    val coinObj = root[id] as? Map<*, *>
                    val usd = (coinObj?.get("usd") as? Number)?.toDouble()
                    if (usd != null) out[label] = usd
                }
            out
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
