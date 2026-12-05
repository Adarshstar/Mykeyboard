package com.tasp.keyboard.premium

import android.content.Context
import android.telephony.TelephonyManager
import android.util.Log
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Currency
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.Executors

/**
 * Resolve a default display currency from device signals (privacy-minded).
 *
 * Priority:
 * 1. SIM network/SIM country (offline)
 * 2. Device locale country
 * 3. Timezone heuristic (coarse)
 * 4. Optional IP geolocation (ipapi.co — only country/currency, no account required)
 *
 * Actual Play charges still use Play’s own regional pricing; this drives UI defaults.
 */
object RegionCurrencyDetector {

    data class RegionInfo(
        val countryCode: String,
        val currencyCode: String,
        val source: String
    )

    private const val PREFS = "tasp_region"
    private const val KEY_COUNTRY = "country"
    private const val KEY_CURRENCY = "currency"
    private const val KEY_SOURCE = "source"

    fun cached(context: Context): RegionInfo? {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val c = p.getString(KEY_COUNTRY, null) ?: return null
        val cur = p.getString(KEY_CURRENCY, null) ?: return null
        val src = p.getString(KEY_SOURCE, "cache") ?: "cache"
        return RegionInfo(c, cur, src)
    }

    fun save(context: Context, info: RegionInfo) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_COUNTRY, info.countryCode)
            .putString(KEY_CURRENCY, info.currencyCode)
            .putString(KEY_SOURCE, info.source)
            .apply()
    }

    fun detectOffline(context: Context): RegionInfo {
        // 1) SIM
        try {
            val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            val sim = tm?.simCountryIso?.uppercase(Locale.US)?.takeIf { it.length == 2 }
            val net = tm?.networkCountryIso?.uppercase(Locale.US)?.takeIf { it.length == 2 }
            val code = sim ?: net
            if (code != null) {
                return RegionInfo(code, currencyForCountry(code), "sim")
            }
        } catch (_: Exception) { }

        // 2) Locale
        val loc = Locale.getDefault().country.uppercase(Locale.US)
        if (loc.length == 2) {
            return RegionInfo(loc, currencyForCountry(loc), "locale")
        }

        // 3) Timezone heuristic
        val tz = TimeZone.getDefault().id
        val fromTz = countryFromTimezone(tz)
        if (fromTz != null) {
            return RegionInfo(fromTz, currencyForCountry(fromTz), "timezone")
        }

        return RegionInfo("US", "USD", "fallback")
    }

    /**
     * Offline first, then optional IP lookup on background thread.
     */
    fun detectAsync(context: Context, onResult: (RegionInfo) -> Unit) {
        val offline = cached(context) ?: detectOffline(context)
        onResult(offline)
        if (offline.source == "ip") return

        Executors.newSingleThreadExecutor().execute {
            val ip = lookupIpCountry()
            if (ip != null) {
                save(context, ip)
                onResult(ip)
            } else {
                save(context, offline)
            }
        }
    }

    private fun lookupIpCountry(): RegionInfo? {
        return try {
            // Lightweight public endpoint — returns country_code + currency only
            val url = URL("https://ipapi.co/json/")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "TASP-Keyboard/1.0")
            }
            if (conn.responseCode != 200) return null
            val body = conn.inputStream.bufferedReader().readText()
            val json = JSONObject(body)
            val country = json.optString("country_code", "").uppercase(Locale.US)
            if (country.length != 2) return null
            val currency = json.optString("currency", "").ifBlank { currencyForCountry(country) }
            RegionInfo(country, currency.uppercase(Locale.US), "ip")
        } catch (e: Exception) {
            Log.d("RegionCurrency", "IP lookup skipped: ${e.message}")
            null
        }
    }

    fun currencyForCountry(countryCode: String): String {
        return try {
            Currency.getInstance(Locale("", countryCode)).currencyCode
        } catch (_: Exception) {
            COUNTRY_CURRENCY[countryCode] ?: "USD"
        }
    }

    private fun countryFromTimezone(tz: String): String? = when {
        tz.startsWith("Asia/Kolkata") || tz.startsWith("Asia/Calcutta") -> "IN"
        tz.startsWith("America/New_York") || tz.startsWith("America/Chicago") ||
            tz.startsWith("America/Denver") || tz.startsWith("America/Los_Angeles") -> "US"
        tz.startsWith("Europe/London") -> "GB"
        tz.startsWith("Europe/Paris") || tz.startsWith("Europe/Berlin") -> "DE"
        tz.startsWith("Asia/Tokyo") -> "JP"
        tz.startsWith("Asia/Shanghai") || tz.startsWith("Asia/Hong_Kong") -> "CN"
        tz.startsWith("Asia/Dubai") -> "AE"
        tz.startsWith("Asia/Singapore") -> "SG"
        tz.startsWith("Australia/") -> "AU"
        tz.startsWith("America/Sao_Paulo") -> "BR"
        tz.startsWith("Asia/Jakarta") -> "ID"
        tz.startsWith("Asia/Bangkok") -> "TH"
        tz.startsWith("Asia/Ho_Chi_Minh") -> "VN"
        tz.startsWith("Asia/Manila") -> "PH"
        tz.startsWith("Asia/Karachi") -> "PK"
        tz.startsWith("Asia/Dhaka") -> "BD"
        tz.startsWith("Africa/Lagos") -> "NG"
        tz.startsWith("Africa/Johannesburg") -> "ZA"
        tz.startsWith("America/Mexico_City") -> "MX"
        else -> null
    }

    /** Common ISO country → currency overrides when Currency.getInstance fails. */
    private val COUNTRY_CURRENCY = mapOf(
        "IN" to "INR", "US" to "USD", "GB" to "GBP", "EU" to "EUR", "DE" to "EUR",
        "FR" to "EUR", "ES" to "EUR", "IT" to "EUR", "JP" to "JPY", "CN" to "CNY",
        "AU" to "AUD", "CA" to "CAD", "BR" to "BRL", "MX" to "MXN", "AE" to "AED",
        "SG" to "SGD", "KR" to "KRW", "ID" to "IDR", "TH" to "THB", "VN" to "VND",
        "PH" to "PHP", "PK" to "PKR", "BD" to "BDT", "NG" to "NGN", "ZA" to "ZAR",
        "SA" to "SAR", "TR" to "TRY", "RU" to "RUB", "PL" to "PLN", "SE" to "SEK",
        "NO" to "NOK", "DK" to "DKK", "CH" to "CHF", "NZ" to "NZD", "MY" to "MYR",
        "HK" to "HKD", "TW" to "TWD", "IL" to "ILS", "EG" to "EGP", "AR" to "ARS",
        "CL" to "CLP", "CO" to "COP", "PE" to "PEN"
    )
}
