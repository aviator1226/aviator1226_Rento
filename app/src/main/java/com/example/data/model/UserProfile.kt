package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class UserProfile(
  val fullName: String = "Rento User",
  val phone: String = "",
  val whatsapp: String = "",
  val country: String = "Pakistan",
  val city: String = "Lahore",
  val bio: String = "Verified property owner & renter on Rento",
  val avatarPath: String = "",
)
