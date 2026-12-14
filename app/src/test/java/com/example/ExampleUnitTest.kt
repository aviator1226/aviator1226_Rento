package com.example

import com.example.data.location.LiveLocationHelper
import com.example.data.location.LocationSource
import com.example.data.model.PropertyPost
import com.example.data.model.PropertyType
import com.example.ui.viewmodel.DeviceLocality
import com.example.ui.viewmodel.FilterState
import com.example.ui.viewmodel.RentalViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun rentalViewModel_formatsCurrencyPrice() {
        assertEquals("PKR ₨55,000", RentalViewModel.formatPrice(55000.0, "PKR", "₨"))
        assertEquals("AED د.إ9,500", RentalViewModel.formatPrice(9500.0, "AED", "د.إ"))
    }

    @Test
    fun propertyPost_parsesTypeAndImages() {
        val post = PropertyPost(
            title = "Corner Dukan",
            propertyType = "DUKAN",
            country = "Pakistan",
            countryFlag = "🇵🇰",
            city = "Lahore",
            area = "Gulberg",
            currencyCode = "PKR",
            currencySymbol = "₨",
            price = 55000.0,
            description = "Main boulevard shop",
            phoneNumber = "+923001112233",
            whatsappNumber = "+923001112233",
            imageUris = "img1|img2"
        )
        assertEquals(PropertyType.DUKAN, post.typeEnum())
        assertEquals(listOf("img1", "img2"), post.imageList())
    }

    @Test
    fun rankAndFilterPosts_prioritizesUserCityThenCountryThenGlobal() {
        val lahorePost = PropertyPost(
            id = 1L,
            title = "Lahore Home",
            propertyType = PropertyType.MKAN.name,
            country = "Pakistan",
            countryFlag = "🇵🇰",
            city = "Lahore",
            area = "DHA Phase 6",
            currencyCode = "PKR",
            currencySymbol = "₨",
            price = 100000.0,
            description = "Home",
            phoneNumber = "+923001112233",
            whatsappNumber = "+923001112233",
            imageUris = "img",
            updatedAt = 3000L
        )
        val dubaiPost = PropertyPost(
            id = 2L,
            title = "Dubai Apartment",
            propertyType = PropertyType.APARTMENT.name,
            country = "United Arab Emirates",
            countryFlag = "🇦🇪",
            city = "Dubai",
            area = "Business Bay",
            currencyCode = "AED",
            currencySymbol = "د.إ",
            price = 9000.0,
            description = "Apt",
            phoneNumber = "+971501234567",
            whatsappNumber = "+971501234567",
            imageUris = "img",
            updatedAt = 5000L
        )
        val karachiPost = PropertyPost(
            id = 3L,
            title = "Karachi Dukan",
            propertyType = PropertyType.DUKAN.name,
            country = "Pakistan",
            countryFlag = "🇵🇰",
            city = "Karachi",
            area = "Gulshan",
            currencyCode = "PKR",
            currencySymbol = "₨",
            price = 65000.0,
            description = "Shop",
            phoneNumber = "+923211234567",
            whatsappNumber = "+923211234567",
            imageUris = "img",
            updatedAt = 1000L
        )

        val locality = DeviceLocality(
            countryName = "Pakistan",
            countryIso = "PK",
            city = "Karachi",
            isReady = true
        )

        val ranked = RentalViewModel.rankAndFilterPosts(
            posts = listOf(lahorePost, dubaiPost, karachiPost),
            filter = FilterState(),
            locality = locality
        )

        assertEquals(listOf("Karachi", "Lahore", "Dubai"), ranked.map { it.city })
    }

    @Test
    fun liveLocationHelper_extractsCityFromTimeZoneAndComputesDistance() {
        assertEquals("Karachi", LiveLocationHelper.extractCityFromTimeZoneId("Asia/Karachi"))
        assertEquals("New York", LiveLocationHelper.extractCityFromTimeZoneId("America/New_York"))
        assertEquals("Kolkata", LiveLocationHelper.extractCityFromTimeZoneId("Asia/Calcutta"))
        assertEquals("", LiveLocationHelper.extractCityFromTimeZoneId("UTC"))

        val samePointKm = LiveLocationHelper.haversineKm(24.8607, 67.0011, 24.8607, 67.0011)
        assertTrue(samePointKm < 0.01)
    }

    @Test
    fun liveLocationHelper_parsesIpGeolocationJson() {
        val sampleJson = """
            {
              "success": true,
              "country": "Pakistan",
              "country_code": "PK",
              "region": "Sindh",
              "city": "Karachi",
              "latitude": 24.8607,
              "longitude": 67.0011
            }
        """.trimIndent()
        val parsed = LiveLocationHelper.parseIpGeolocationJson(sampleJson)
        assertNotNull(parsed)
        assertEquals("Karachi", parsed?.city)
        assertEquals("Pakistan", parsed?.countryName)
        assertEquals("PK", parsed?.countryIso)
        assertEquals(LocationSource.NETWORK, parsed?.source)
    }

    @Test
    fun rentalViewModel_formatsCompactEngagementCounts() {
        assertEquals("0", RentalViewModel.formatCompactCount(0))
        assertEquals("950", RentalViewModel.formatCompactCount(950))
        assertEquals("1.2K", RentalViewModel.formatCompactCount(1200))
        assertEquals("1M", RentalViewModel.formatCompactCount(1_000_000))
    }
}

