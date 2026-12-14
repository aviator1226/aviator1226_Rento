package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.location.WorldLocationRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Rento", appName)
  }

  @Test
  fun `world location catalog loads at least 300 countries and auto-detects currency`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = WorldLocationRepository(context)
    val countries = repo.getCountries()
    assertTrue("Expected at least 300 countries, got ${countries.size}", countries.size >= 300)

    val pk = repo.findCountry(countries, "Pakistan")
    assertEquals("PKR", pk?.currencyCode)
    assertTrue((pk?.cities?.size ?: 0) > 20)

    val uae = repo.findCountry(countries, "United Arab Emirates")
    assertEquals("AED", uae?.currencyCode)
  }
}
