package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.net.URLEncoder

object ContactIntentHelper {
  fun dialPhone(context: Context, rawPhone: String) {
    val sanitized = rawPhone.trim().filter { it.isDigit() || it == '+' }
    if (sanitized.isBlank()) {
      Toast.makeText(context, "Phone number is unavailable", Toast.LENGTH_SHORT).show()
      return
    }
    try {
      val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized"))
      context.startActivity(intent)
    } catch (_: Exception) {
      Toast.makeText(context, "No dialer app available", Toast.LENGTH_SHORT).show()
    }
  }

  fun openWhatsApp(context: Context, rawWhatsApp: String, propertyTitle: String, city: String, area: String) {
    val digitsOnly = rawWhatsApp.trim().filter { it.isDigit() }
    if (digitsOnly.isBlank()) {
      Toast.makeText(context, "WhatsApp number is unavailable", Toast.LENGTH_SHORT).show()
      return
    }
    val message =
      URLEncoder.encode(
        "Assalam-o-Alaikum, I saw your rental post on Rento: $propertyTitle ($area, $city). Is it still available?",
        "UTF-8",
      )
    val uri = Uri.parse("https://wa.me/$digitsOnly?text=$message")
    try {
      val intent = Intent(Intent.ACTION_VIEW, uri)
      context.startActivity(intent)
    } catch (_: Exception) {
      Toast.makeText(context, "Could not open WhatsApp or browser", Toast.LENGTH_SHORT).show()
    }
  }
}
