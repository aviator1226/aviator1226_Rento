package com.example.data.location

import android.content.Context
import java.util.Currency
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

class WorldLocationRepository(private val context: Context) {
  @Volatile private var cachedCountries: List<CountryInfo>? = null

  suspend fun getCountries(): List<CountryInfo> {
    cachedCountries?.let {
      return it
    }
    return withContext(Dispatchers.IO) {
      cachedCountries?.let {
        return@withContext it
      }
      val jsonText =
        context.assets.open("world_locations.json").bufferedReader().use { it.readText() }
      val array = JSONArray(jsonText)
      val list = ArrayList<CountryInfo>(array.length())
      for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        val citiesJson = obj.optJSONArray("cities")
        val cities =
          if (citiesJson != null) {
            List(citiesJson.length()) { idx -> citiesJson.getString(idx) }
          } else {
            emptyList()
          }
        list.add(
          CountryInfo(
            name = obj.getString("name"),
            iso2 = obj.getString("iso2"),
            flag = obj.optString("flag", "🌍"),
            dialCode = obj.optString("dialCode", "+1"),
            currencyCode = obj.optString("currencyCode", "USD"),
            currencySymbol = obj.optString("currencySymbol", "$"),
            cities = cities,
          )
        )
      }
      cachedCountries = list
      list
    }
  }

  fun findCountry(countries: List<CountryInfo>, countryNameOrIso: String): CountryInfo? {
    val q = countryNameOrIso.trim().lowercase(Locale.ROOT)
    if (q.isEmpty()) return null
    return countries.firstOrNull {
      it.name.lowercase(Locale.ROOT) == q || it.iso2.lowercase(Locale.ROOT) == q
    } ?: countries.firstOrNull { it.name.lowercase(Locale.ROOT).contains(q) }
  }

  fun detectCurrencyFallback(countryIsoOrName: String): Pair<String, String> {
    return try {
      val locale =
        if (countryIsoOrName.length == 2) {
          Locale("", countryIsoOrName.uppercase(Locale.ROOT))
        } else {
          Locale.getDefault()
        }
      val currency = Currency.getInstance(locale)
      currency.currencyCode to currency.symbol
    } catch (_: Exception) {
      "USD" to "$"
    }
  }
}
