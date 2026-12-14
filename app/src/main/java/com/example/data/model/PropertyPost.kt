package com.example.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class PropertyType(val label: String, val urduTag: String) {
  DUKAN("Dukan", "Commercial Shop"),
  MKAN("Mkan", "House / Home"),
  APARTMENT("Apartment", "Flat / Suite");

  companion object {
    fun fromString(raw: String): PropertyType =
      entries.firstOrNull {
        it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true)
      } ?: MKAN
  }
}

@Immutable
@Entity(
  tableName = "property_posts",
  indices = [
    Index(value = ["updatedAt"]),
    Index(value = ["isMine", "updatedAt"]),
    Index(value = ["city"]),
    Index(value = ["country"]),
    Index(value = ["propertyType"]),
  ],
)
data class PropertyPost(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val propertyType: String,
  val country: String,
  val countryFlag: String,
  val city: String,
  val area: String,
  val currencyCode: String,
  val currencySymbol: String,
  val price: Double,
  val description: String,
  val phoneNumber: String,
  val whatsappNumber: String,
  val imageUris: String = "",
  val ownerName: String = "Owner",
  val latitude: Double? = null,
  val longitude: Double? = null,
  val isMine: Boolean = true,
  val viewsCount: Int = 0,
  val likesCount: Int = 0,
  val isLiked: Boolean = false,
  val commentsCount: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
) {
  fun imageList(): List<String> =
    imageUris.split("|").map { it.trim() }.filter { it.isNotEmpty() }

  fun typeEnum(): PropertyType = PropertyType.fromString(propertyType)
}
