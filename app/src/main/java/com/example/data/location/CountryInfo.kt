package com.example.data.location

data class CountryInfo(
  val name: String,
  val iso2: String,
  val flag: String,
  val dialCode: String,
  val currencyCode: String,
  val currencySymbol: String,
  val cities: List<String>,
)
