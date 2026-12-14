package com.example.data.location

import androidx.compose.runtime.Immutable

@Immutable
data class CountryInfo(
  val name: String,
  val iso2: String,
  val flag: String,
  val dialCode: String,
  val currencyCode: String,
  val currencySymbol: String,
  val cities: List<String>,
)
