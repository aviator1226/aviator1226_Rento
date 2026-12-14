package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userProfileDataStore by preferencesDataStore(name = "rental_home_profile")

class UserProfileStore(private val context: Context) {
  private object Keys {
    val FULL_NAME = stringPreferencesKey("full_name")
    val PHONE = stringPreferencesKey("phone")
    val WHATSAPP = stringPreferencesKey("whatsapp")
    val COUNTRY = stringPreferencesKey("country")
    val CITY = stringPreferencesKey("city")
    val BIO = stringPreferencesKey("bio")
    val AVATAR_PATH = stringPreferencesKey("avatar_path")
  }

  val profileFlow: Flow<UserProfile> =
    context.userProfileDataStore.data.map { prefs ->
      UserProfile(
        fullName = prefs[Keys.FULL_NAME] ?: "Rento User",
        phone = prefs[Keys.PHONE] ?: "",
        whatsapp = prefs[Keys.WHATSAPP] ?: "",
        country = prefs[Keys.COUNTRY] ?: "Pakistan",
        city = prefs[Keys.CITY] ?: "Lahore",
        bio = prefs[Keys.BIO] ?: "Verified property owner & renter on Rento",
        avatarPath = prefs[Keys.AVATAR_PATH] ?: "",
      )
    }

  suspend fun updateProfile(profile: UserProfile) {
    context.userProfileDataStore.edit { prefs ->
      prefs[Keys.FULL_NAME] = profile.fullName.trim()
      prefs[Keys.PHONE] = profile.phone.trim()
      prefs[Keys.WHATSAPP] = profile.whatsapp.trim()
      prefs[Keys.COUNTRY] = profile.country.trim()
      prefs[Keys.CITY] = profile.city.trim()
      prefs[Keys.BIO] = profile.bio.trim()
      prefs[Keys.AVATAR_PATH] = profile.avatarPath
    }
  }

  suspend fun updateAvatarPath(path: String) {
    context.userProfileDataStore.edit { prefs -> prefs[Keys.AVATAR_PATH] = path }
  }
}
