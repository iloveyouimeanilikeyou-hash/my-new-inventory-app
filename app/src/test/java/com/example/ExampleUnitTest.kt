package com.example

import com.example.data.BarcodeLookupService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testBarcodeLookupService_withElectronics() = runBlocking {
    val result = BarcodeLookupService.lookup("4901301036437")
    assertEquals("Electronics", result.category)
    assertTrue(result.name.isNotEmpty())
    assertTrue(result.notes.contains("Local Lookup Decoded") || result.notes.contains("barcode"))
  }

  @Test
  fun testBarcodeLookupService_withApparel() = runBlocking {
    val result = BarcodeLookupService.lookup("8801234567890")
    assertEquals("Apparel", result.category)
    assertTrue(result.name.isNotEmpty())
    assertTrue(result.notes.contains("Local Lookup Decoded") || result.notes.contains("barcode"))
  }

  @Test
  fun testBarcodeLookupService_withEmptyInput() = runBlocking {
    val result = BarcodeLookupService.lookup("")
    assertEquals("Others", result.category)
    assertEquals("", result.name)
    assertEquals("", result.notes)
  }
}
