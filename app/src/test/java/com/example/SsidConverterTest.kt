package com.example

import com.example.domain.SsidConverter
import com.example.domain.SsidConverter.ConversionFormat
import com.example.domain.SsidConverter.ConversionResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SsidConverterTest {

  @Test
  fun `converts fh_ prefix ssid accurately`() {
    val result = SsidConverter.convert("fh_55d4f0")
    assertTrue(result is ConversionResult.Success)
    val success = result as ConversionResult.Success
    assertEquals("wlanaa2b0f", success.output)
    assertEquals(SsidConverter.PrefixMode.PREFIX_FH, success.prefixMode)
  }

  @Test
  fun `converts uppercase and whitespace trimmed input`() {
    val result = SsidConverter.convert("  FH_55D4F0  ")
    assertTrue(result is ConversionResult.Success)
    assertEquals("wlanaa2b0f", (result as ConversionResult.Success).output)
  }

  @Test
  fun `converts _fh suffix ssid accurately`() {
    val result = SsidConverter.convert("a3c910_fh")
    assertTrue(result is ConversionResult.Success)
    val success = result as ConversionResult.Success
    assertEquals("wlan5c36ef", success.output)
    assertEquals(SsidConverter.PrefixMode.SUFFIX_FH, success.prefixMode)
  }

  @Test
  fun `converts wlan prefix back to fh_ prefix accurately`() {
    val result = SsidConverter.convert("wlanaa2b0f", ConversionFormat.WLAN_TO_FH)
    assertTrue(result is ConversionResult.Success)
    val success = result as ConversionResult.Success
    assertEquals("fh_55d4f0", success.output)
    assertEquals(SsidConverter.PrefixMode.PREFIX_WLAN, success.prefixMode)
  }

  @Test
  fun `converts wlan suffix back to fh_ prefix accurately`() {
    val result = SsidConverter.convert("5c36ef_wlan", ConversionFormat.WLAN_TO_FH)
    assertTrue(result is ConversionResult.Success)
    val success = result as ConversionResult.Success
    assertEquals("fh_a3c910", success.output)
    assertEquals(SsidConverter.PrefixMode.SUFFIX_WLAN, success.prefixMode)
  }

  @Test
  fun `converts raw segment without prefix or suffix`() {
    val result = SsidConverter.convert("0123456789abcdef")
    assertTrue(result is ConversionResult.Success)
    assertEquals("wlanfedcba9876543210", (result as ConversionResult.Success).output)
  }

  @Test
  fun `returns empty for blank input`() {
    assertEquals(ConversionResult.Empty, SsidConverter.convert("   "))
  }

  @Test
  fun `returns missing segment warning for bare prefix or suffix`() {
    assertEquals(ConversionResult.Warning.MissingSegment, SsidConverter.convert("fh_"))
    assertEquals(ConversionResult.Warning.MissingSegment, SsidConverter.convert("_fh"))
    assertEquals(
      ConversionResult.Warning.MissingSegment,
      SsidConverter.convert("wlan", ConversionFormat.WLAN_TO_FH),
    )
    assertEquals(
      ConversionResult.Warning.MissingSegment,
      SsidConverter.convert("_wlan", ConversionFormat.WLAN_TO_FH),
    )
  }

  @Test
  fun `returns invalid character warning for non-hex character`() {
    val result = SsidConverter.convert("fh_55g4f0")
    assertEquals(ConversionResult.Warning.InvalidCharacter('g'), result)
  }

  @Test
  fun `rejects oversized input safely`() {
    val oversized = "fh_" + "a".repeat(SsidConverter.MAX_INPUT_LENGTH)
    assertEquals(ConversionResult.Warning.InputTooLong, SsidConverter.convert(oversized))
  }

  @Test
  fun `rejects untrusted url and path traversal payloads safely`() {
    assertEquals(
      ConversionResult.Warning.InvalidCharacter('h'),
      SsidConverter.convert("http://169.254.169.254/latest/meta-data/"),
    )
    assertEquals(
      ConversionResult.Warning.InvalidCharacter('.'),
      SsidConverter.convert("../../etc/passwd"),
    )
  }
}
