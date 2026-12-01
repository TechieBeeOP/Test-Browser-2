package com.example.data.remote

import com.example.data.local.DohProvider
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.net.InetAddress
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class BingImageItem(
    @Json(name = "url") val url: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "copyright") val copyright: String = ""
)

data class BingWallpaperResponse(
    @Json(name = "images") val images: List<BingImageItem> = emptyList()
)

interface BingWallpaperApi {
    @GET("HPImageArchive.aspx")
    suspend fun fetchDailyImages(
        @Query("format") format: String = "js",
        @Query("idx") idx: Int = 0,
        @Query("n") count: Int = 8,
        @Query("mkt") market: String = "en-US"
    ): BingWallpaperResponse
}

data class CoinGeckoCoinPrice(
    @Json(name = "usd") val usd: Double = 0.0,
    @Json(name = "usd_24h_change") val usd24hChange: Double = 0.0
)

interface CoinGeckoApi {
    @GET("api/v3/simple/price")
    suspend fun getSimplePrices(
        @Query("ids") ids: String = "bitcoin,ethereum,binancecoin,solana,tether",
        @Query("vs_currencies") currencies: String = "usd",
        @Query("include_24hr_change") include24hChange: Boolean = true
    ): Map<String, CoinGeckoCoinPrice>
}

data class ScenicWallpaper(
    val fullUrl: String,
    val title: String,
    val copyright: String
)

data class MarketQuote(
    val symbol: String,
    val name: String,
    val category: String, // "CRYPTO" or "STOCK"
    val priceUsd: Double,
    val change24hPct: Double,
    val chartUrl: String,
    val isLive: Boolean = false
)

data class WeatherSnapshot(
    val city: String,
    val tempC: Int,
    val condition: String,
    val highC: Int,
    val lowC: Int,
    val isLive: Boolean = false
)

/**
 * Lightweight RFC 8484 JSON DNS-over-HTTPS resolver for OkHttp requests
 * supporting Cloudflare, Quad9, and Google DoH endpoints with graceful fallback.
 */
class SimpleDohDns(
    private val dohEndpoint: String,
    private val bootstrapClient: OkHttpClient
) : Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        val dohHost = runCatching { dohEndpoint.toHttpUrl().host }.getOrNull()
        if (hostname == dohHost) {
            return Dns.SYSTEM.lookup(hostname)
        }
        return try {
            val url = "$dohEndpoint?name=$hostname&type=A"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/dns-json")
                .build()
            bootstrapClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return Dns.SYSTEM.lookup(hostname)
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                val answers = json.optJSONArray("Answer") ?: return Dns.SYSTEM.lookup(hostname)
                val resolved = mutableListOf<InetAddress>()
                for (i in 0 until answers.length()) {
                    val ans = answers.optJSONObject(i) ?: continue
                    if (ans.optInt("type") == 1) {
                        val ip = ans.optString("data")
                        if (ip.isNotBlank()) {
                            runCatching { InetAddress.getByName(ip) }.getOrNull()?.let { resolved.add(it) }
                        }
                    }
                }
                if (resolved.isNotEmpty()) resolved else Dns.SYSTEM.lookup(hostname)
            }
        } catch (_: Exception) {
            Dns.SYSTEM.lookup(hostname)
        }
    }
}

class NetworkRepository {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val bootstrapClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun buildClient(dohEnabled: Boolean, provider: DohProvider): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
        if (dohEnabled) {
            builder.dns(SimpleDohDns(provider.endpoint, bootstrapClient))
        }
        return builder.build()
    }

    suspend fun fetchBingWallpapers(dohEnabled: Boolean, provider: DohProvider): Result<List<ScenicWallpaper>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val api = Retrofit.Builder()
                    .baseUrl("https://www.bing.com/")
                    .client(buildClient(dohEnabled, provider))
                    .addConverterFactory(MoshiConverterFactory.create(moshi))
                    .build()
                    .create(BingWallpaperApi::class.java)
                val response = api.fetchDailyImages()
                response.images.mapNotNull { item ->
                    if (item.url.isBlank()) null
                    else ScenicWallpaper(
                        fullUrl = if (item.url.startsWith("http")) item.url else "https://www.bing.com${item.url}",
                        title = item.title.ifBlank { "Scenic Spotlight" },
                        copyright = item.copyright
                    )
                }
            }
        }

    suspend fun fetchLiveCryptoQuotes(dohEnabled: Boolean, provider: DohProvider): Result<Map<String, CoinGeckoCoinPrice>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val api = Retrofit.Builder()
                    .baseUrl("https://api.coingecko.com/")
                    .client(buildClient(dohEnabled, provider))
                    .addConverterFactory(MoshiConverterFactory.create(moshi))
                    .build()
                    .create(CoinGeckoApi::class.java)
                api.getSimplePrices()
            }
        }

    /**
     * Fetches live compact weather for a manually selected city via public Open-Meteo APIs
     * (zero GPS permission, zero API key required).
     */
    suspend fun fetchWeatherForCity(
        city: String,
        dohEnabled: Boolean,
        provider: DohProvider
    ): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val client = buildClient(dohEnabled, provider)
            val encoded = URLEncoder.encode(city.trim(), "UTF-8")
            val geoReq = Request.Builder()
                .url("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json")
                .build()
            val (lat, lon, resolvedName) = client.newCall(geoReq).execute().use { resp ->
                if (!resp.isSuccessful) error("Geocoding HTTP ${resp.code}")
                val json = JSONObject(resp.body?.string().orEmpty())
                val first = json.optJSONArray("results")?.optJSONObject(0)
                    ?: error("City not found")
                Triple(
                    first.getDouble("latitude"),
                    first.getDouble("longitude"),
                    first.optString("name", city)
                )
            }
            val wxReq = Request.Builder()
                .url(
                    "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                        "&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1"
                )
                .build()
            client.newCall(wxReq).execute().use { resp ->
                if (!resp.isSuccessful) error("Weather HTTP ${resp.code}")
                val json = JSONObject(resp.body?.string().orEmpty())
                val current = json.getJSONObject("current")
                val temp = current.getDouble("temperature_2m").roundToInt()
                val code = current.optInt("weather_code", 0)
                val daily = json.optJSONObject("daily")
                val hi = daily?.optJSONArray("temperature_2m_max")?.optDouble(0, temp + 3.0)?.roundToInt() ?: (temp + 3)
                val lo = daily?.optJSONArray("temperature_2m_min")?.optDouble(0, temp - 4.0)?.roundToInt() ?: (temp - 4)
                WeatherSnapshot(
                    city = resolvedName,
                    tempC = temp,
                    condition = wmoCodeToCondition(code),
                    highC = hi,
                    lowC = lo,
                    isLive = true
                )
            }
        }
    }

    suspend fun testDohLatencyMs(provider: DohProvider): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val start = System.currentTimeMillis()
            val req = Request.Builder()
                .url("${provider.endpoint}?name=example.com&type=A")
                .header("Accept", "application/dns-json")
                .build()
            bootstrapClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
            }
            (System.currentTimeMillis() - start).coerceAtLeast(1L)
        }
    }

    companion object {
        fun wmoCodeToCondition(code: Int): String = when (code) {
            0 -> "Clear Sky"
            1, 2 -> "Partly Cloudy"
            3 -> "Overcast"
            45, 48 -> "Misty"
            51, 53, 55, 61, 63, 65 -> "Rain"
            71, 73, 75 -> "Snow"
            80, 81, 82 -> "Showers"
            95, 96, 99 -> "Storm"
            else -> "Fair"
        }

        fun fallbackWeather(city: String): WeatherSnapshot = when (city.lowercase()) {
            "tokyo" -> WeatherSnapshot("Tokyo", 19, "Clear Sky", 22, 14)
            "london" -> WeatherSnapshot("London", 14, "Partly Cloudy", 16, 10)
            "new york" -> WeatherSnapshot("New York", 17, "Crisp Breeze", 20, 11)
            "singapore" -> WeatherSnapshot("Singapore", 30, "Warm & Clear", 32, 26)
            "dubai" -> WeatherSnapshot("Dubai", 29, "Sunny", 33, 23)
            "mumbai" -> WeatherSnapshot("Mumbai", 28, "Coastal Sun", 31, 24)
            "bengaluru", "bangalore" -> WeatherSnapshot("Bengaluru", 24, "Pleasant", 27, 19)
            else -> WeatherSnapshot(city.ifBlank { "San Francisco" }, 18, "Partly Cloudy", 21, 13)
        }

        fun defaultMarketQuotes(): List<MarketQuote> = listOf(
            MarketQuote("BTC", "Bitcoin", "CRYPTO", 91420.0, 2.84, "https://www.coingecko.com/en/coins/bitcoin"),
            MarketQuote("ETH", "Ethereum", "CRYPTO", 3280.0, 2.45, "https://www.coingecko.com/en/coins/ethereum"),
            MarketQuote("SOL", "Solana", "CRYPTO", 194.50, 4.12, "https://www.coingecko.com/en/coins/solana"),
            MarketQuote("BNB", "BNB", "CRYPTO", 615.20, 1.18, "https://www.coingecko.com/en/coins/bnb"),
            MarketQuote("AAPL", "Apple Inc.", "STOCK", 234.80, 0.92, "https://www.google.com/finance/quote/AAPL:NASDAQ"),
            MarketQuote("NVDA", "NVIDIA", "STOCK", 141.65, 3.15, "https://www.google.com/finance/quote/NVDA:NASDAQ")
        )
    }
}
