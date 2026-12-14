package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

enum class LocationSource(val label: String) {
  GPS("Live GPS"),
  NETWORK("Auto Network"),
  DEVICE_SIGNAL("Device Auto"),
}

data class DetectedLocationResult(
  val countryName: String,
  val countryIso: String,
  val city: String,
  val area: String,
  val latitude: Double? = null,
  val longitude: Double? = null,
  val source: LocationSource = LocationSource.GPS,
)

class LiveLocationHelper(private val context: Context) {
  private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

  fun hasLocationPermission(): Boolean {
    val fine =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return fine || coarse
  }

  /**
   * Multi-layer automatic device locality detector:
   * 1) Uses GPS/Fused location silently if permission is already granted.
   * 2) Falls back to zero-permission HTTPS IP geolocation when GPS is off or denied.
   * 3) Falls back to device TimeZone + Telephony SIM/Network + Locale + saved profile offline.
   */
  suspend fun detectBestDeviceLocality(
    countries: List<CountryInfo>,
    fallbackCountry: String,
    fallbackCity: String,
  ): DetectedLocationResult {
    if (hasLocationPermission()) {
      val gps = detectCurrentLocation().getOrNull()
      if (gps != null && (gps.city.isNotBlank() || gps.countryName.isNotBlank())) {
        return gps
      }
    }

    val networkLoc = fetchNetworkLocality()
    if (networkLoc != null && (networkLoc.city.isNotBlank() || networkLoc.countryName.isNotBlank())) {
      return networkLoc
    }

    return detectOfflineDeviceLocality(countries, fallbackCountry, fallbackCity)
  }

  @SuppressLint("MissingPermission")
  suspend fun detectCurrentLocation(): Result<DetectedLocationResult> {
    return try {
      val location =
        suspendCancellableCoroutine<android.location.Location?> { cont ->
          val tokenSource = CancellationTokenSource()
          cont.invokeOnCancellation { tokenSource.cancel() }
          fusedClient
            .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token)
            .addOnSuccessListener { loc ->
              if (loc != null) {
                cont.resume(loc)
              } else {
                fusedClient.lastLocation
                  .addOnSuccessListener { last -> cont.resume(last) }
                  .addOnFailureListener { cont.resume(null) }
              }
            }
            .addOnFailureListener {
              fusedClient.lastLocation
                .addOnSuccessListener { last -> cont.resume(last) }
                .addOnFailureListener { cont.resume(null) }
            }
        }
          ?: return Result.failure(
            IllegalStateException("GPS coordinates unavailable. Turn on Location or select manually.")
          )

      val address = reverseGeocode(location.latitude, location.longitude)
      val countryName = address?.countryName?.takeIf { it.isNotBlank() } ?: Locale.getDefault().displayCountry
      val countryIso = address?.countryCode?.takeIf { it.isNotBlank() } ?: Locale.getDefault().country
      val city =
        address?.locality
          ?: address?.subAdminArea
          ?: address?.adminArea
          ?: ""
      val area =
        listOfNotNull(
            address?.subLocality?.takeIf { it.isNotBlank() },
            address?.thoroughfare?.takeIf { it.isNotBlank() },
            address?.featureName?.takeIf { it.isNotBlank() && it != city && it != address.subLocality },
          )
          .distinct()
          .take(2)
          .joinToString(", ")

      Result.success(
        DetectedLocationResult(
          countryName = countryName,
          countryIso = countryIso,
          city = city,
          area = area,
          latitude = location.latitude,
          longitude = location.longitude,
          source = LocationSource.GPS,
        )
      )
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private suspend fun fetchNetworkLocality(): DetectedLocationResult? =
    withContext(Dispatchers.IO) {
      val endpoints = listOf("https://ipwho.is/", "https://ipapi.co/json/")
      for (endpoint in endpoints) {
        try {
          val conn =
            (URL(endpoint).openConnection() as HttpURLConnection).apply {
              requestMethod = "GET"
              connectTimeout = 3000
              readTimeout = 3000
              setRequestProperty("Accept", "application/json")
            }
          try {
            if (conn.responseCode in 200..299) {
              val body = conn.inputStream.bufferedReader().use { it.readText() }
              val parsed = parseIpGeolocationJson(body)
              if (parsed != null) return@withContext parsed
            }
          } finally {
            conn.disconnect()
          }
        } catch (_: Exception) {
          // Try next endpoint or offline fallback
        }
      }
      null
    }

  private fun detectOfflineDeviceLocality(
    countries: List<CountryInfo>,
    fallbackCountry: String,
    fallbackCity: String,
  ): DetectedLocationResult {
    val telephonyIso =
      try {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        tm?.networkCountryIso?.takeIf { it.length == 2 }
          ?: tm?.simCountryIso?.takeIf { it.length == 2 }
      } catch (_: Exception) {
        null
      }

    val tzId = TimeZone.getDefault().id
    val tzCity = extractCityFromTimeZoneId(tzId)
    val isoFromTz = TIMEZONE_TO_ISO[tzId]
    val iso =
      (telephonyIso ?: isoFromTz ?: Locale.getDefault().country)
        .uppercase(Locale.ROOT)
        .ifBlank { "PK" }

    val matchedCountry =
      countries.firstOrNull { it.iso2.equals(iso, ignoreCase = true) }
        ?: countries.firstOrNull { it.name.equals(fallbackCountry, ignoreCase = true) }

    val resolvedCountryName = matchedCountry?.name ?: fallbackCountry.ifBlank { "Pakistan" }
    val resolvedCity =
      tzCity.takeIf { it.isNotBlank() }
        ?: fallbackCity.takeIf { it.isNotBlank() }
        ?: matchedCountry?.cities?.firstOrNull().orEmpty()

    return DetectedLocationResult(
      countryName = resolvedCountryName,
      countryIso = matchedCountry?.iso2 ?: iso,
      city = resolvedCity,
      area = "",
      latitude = null,
      longitude = null,
      source = LocationSource.DEVICE_SIGNAL,
    )
  }

  private suspend fun reverseGeocode(lat: Double, lon: Double): Address? =
    withContext(Dispatchers.IO) {
      try {
        if (!Geocoder.isPresent()) return@withContext null
        val geocoder = Geocoder(context, Locale.getDefault())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          suspendCancellableCoroutine { cont ->
            geocoder.getFromLocation(
              lat,
              lon,
              1,
              object : Geocoder.GeocodeListener {
                override fun onGeocode(addresses: MutableList<Address>) {
                  cont.resume(addresses.firstOrNull())
                }

                override fun onError(errorMessage: String?) {
                  cont.resume(null)
                }
              },
            )
          }
        } else {
          @Suppress("DEPRECATION")
          geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
        }
      } catch (_: Exception) {
        null
      }
    }

  companion object {
    private val TIMEZONE_TO_ISO =
      mapOf(
        "Asia/Karachi" to "PK",
        "Asia/Dubai" to "AE",
        "Asia/Riyadh" to "SA",
        "Asia/Qatar" to "QA",
        "Asia/Bahrain" to "BH",
        "Asia/Kuwait" to "KW",
        "Asia/Muscat" to "OM",
        "Asia/Kolkata" to "IN",
        "Asia/Calcutta" to "IN",
        "Asia/Dhaka" to "BD",
        "Europe/London" to "GB",
        "America/New_York" to "US",
        "America/Los_Angeles" to "US",
        "America/Chicago" to "US",
        "America/Toronto" to "CA",
        "Europe/Istanbul" to "TR",
        "Asia/Kuala_Lumpur" to "MY",
      )

    fun parseIpGeolocationJson(jsonText: String): DetectedLocationResult? {
      return try {
        val fields = parseTopLevelJsonFields(jsonText)
        if (fields.isEmpty()) return null
        if (fields["success"].equals("false", ignoreCase = true)) return null
        if (fields["error"].equals("true", ignoreCase = true)) return null

        val countryNameField = fields["country_name"].orEmpty().trim()
        val countryField = fields["country"].orEmpty().trim()
        val country = countryNameField.ifBlank { countryField }
        val iso =
          fields["country_code"].orEmpty()
            .ifBlank { fields["countryCode"].orEmpty() }
            .ifBlank { if (countryField.length == 2) countryField else "" }
            .trim()
        val city = fields["city"].orEmpty().trim()
        val area =
          fields["region"].orEmpty()
            .ifBlank { fields["district"].orEmpty() }
            .trim()
        val lat = fields["latitude"]?.toDoubleOrNull()?.takeIf { !it.isNaN() && it != 0.0 }
        val lon = fields["longitude"]?.toDoubleOrNull()?.takeIf { !it.isNaN() && it != 0.0 }

        if (city.isBlank() && country.isBlank()) return null

        DetectedLocationResult(
          countryName = country,
          countryIso = iso,
          city = city,
          area = area,
          latitude = lat,
          longitude = lon,
          source = LocationSource.NETWORK,
        )
      } catch (_: Exception) {
        null
      }
    }

    private fun parseTopLevelJsonFields(jsonText: String): Map<String, String> {
      val result = mutableMapOf<String, String>()
      val n = jsonText.length
      var i = 0

      fun skipWhitespace() {
        while (i < n && jsonText[i].isWhitespace()) i++
      }

      fun readString(): String {
        if (i >= n || jsonText[i] != '"') return ""
        i++
        val sb = StringBuilder()
        while (i < n) {
          val ch = jsonText[i++]
          if (ch == '\\' && i < n) {
            val esc = jsonText[i++]
            when (esc) {
              '"', '\\', '/' -> sb.append(esc)
              'b' -> sb.append('\b')
              'f' -> sb.append('\u000C')
              'n' -> sb.append('\n')
              'r' -> sb.append('\r')
              't' -> sb.append('\t')
              'u' -> {
                if (i + 4 <= n) {
                  val hex = jsonText.substring(i, i + 4)
                  hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                  i += 4
                }
              }
              else -> sb.append(esc)
            }
          } else if (ch == '"') {
            break
          } else {
            sb.append(ch)
          }
        }
        return sb.toString()
      }

      fun skipNested(openChar: Char, closeChar: Char) {
        var depth = 0
        var inStr = false
        while (i < n) {
          val ch = jsonText[i++]
          if (inStr) {
            if (ch == '\\' && i < n) i++ else if (ch == '"') inStr = false
          } else {
            when (ch) {
              '"' -> inStr = true
              openChar -> depth++
              closeChar -> {
                depth--
                if (depth <= 0) return
              }
            }
          }
        }
      }

      skipWhitespace()
      if (i >= n || jsonText[i] != '{') return emptyMap()
      i++

      while (i < n) {
        skipWhitespace()
        if (i >= n || jsonText[i] == '}') break
        if (jsonText[i] == ',') {
          i++
          continue
        }
        if (jsonText[i] != '"') break
        val key = readString()
        skipWhitespace()
        if (i >= n || jsonText[i] != ':') break
        i++
        skipWhitespace()
        if (i >= n) break

        when (jsonText[i]) {
          '"' -> result[key] = readString()
          '{' -> skipNested('{', '}')
          '[' -> skipNested('[', ']')
          else -> {
            val start = i
            while (i < n && jsonText[i] != ',' && jsonText[i] != '}' && !jsonText[i].isWhitespace()) {
              i++
            }
            val raw = jsonText.substring(start, i)
            if (raw != "null") result[key] = raw
          }
        }
      }
      return result
    }

    fun extractCityFromTimeZoneId(tzId: String): String {
      val cityPart = tzId.substringAfterLast('/', "").replace('_', ' ').trim()
      return when {
        cityPart.equals("Calcutta", ignoreCase = true) -> "Kolkata"
        cityPart.equals("UTC", ignoreCase = true) || cityPart.equals("GMT", ignoreCase = true) -> ""
        else -> cityPart
      }
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
      val r = 6371.0
      val dLat = Math.toRadians(lat2 - lat1)
      val dLon = Math.toRadians(lon2 - lon1)
      val a =
        sin(dLat / 2) * sin(dLat / 2) +
          cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
      val c = 2 * atan2(sqrt(a), sqrt(1 - a))
      return r * c
    }
  }
}
