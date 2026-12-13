package com.example

import com.example.domain.FrequencyBand
import com.example.domain.SignalQuality
import com.example.domain.WifiTelemetryCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiTelemetryCalculatorTest {

  @Test
  fun `maps rssi values to clamped percentages`() {
    assertEquals(100, WifiTelemetryCalculator.rssiToPercent(-42))
    assertEquals(100, WifiTelemetryCalculator.rssiToPercent(-50))
    assertEquals(70, WifiTelemetryCalculator.rssiToPercent(-65))
    assertEquals(0, WifiTelemetryCalculator.rssiToPercent(-100))
    assertEquals(0, WifiTelemetryCalculator.rssiToPercent(-127))
  }

  @Test
  fun `classifies signal quality using telemetry thresholds`() {
    assertEquals(SignalQuality.STRONG, WifiTelemetryCalculator.classifyStrength(-55))
    assertEquals(SignalQuality.STRONG, WifiTelemetryCalculator.classifyStrength(-60))
    assertEquals(SignalQuality.MEDIUM, WifiTelemetryCalculator.classifyStrength(-61))
    assertEquals(SignalQuality.MEDIUM, WifiTelemetryCalculator.classifyStrength(-75))
    assertEquals(SignalQuality.WEAK, WifiTelemetryCalculator.classifyStrength(-76))
    assertEquals(SignalQuality.UNAVAILABLE, WifiTelemetryCalculator.classifyStrength(-127))
    assertEquals(SignalQuality.UNAVAILABLE, WifiTelemetryCalculator.classifyStrength(null))
  }

  @Test
  fun `identifies frequency bands accurately`() {
    assertEquals(FrequencyBand.BAND_2_4_GHZ, WifiTelemetryCalculator.frequencyToBand(2437))
    assertEquals(FrequencyBand.BAND_5_GHZ, WifiTelemetryCalculator.frequencyToBand(5180))
    assertEquals(FrequencyBand.BAND_6_GHZ, WifiTelemetryCalculator.frequencyToBand(6115))
    assertEquals(FrequencyBand.UNKNOWN, WifiTelemetryCalculator.frequencyToBand(0))
    assertEquals(FrequencyBand.UNKNOWN, WifiTelemetryCalculator.frequencyToBand(null))
  }

  @Test
  fun `builds disconnected snapshot for invalid rssi`() {
    val snapshot = WifiTelemetryCalculator.fromRawMetrics(-127, 5180, 433)
    assertFalse(snapshot.isConnected)
    assertEquals(SignalQuality.UNAVAILABLE, snapshot.quality)
    assertEquals(0, snapshot.signalPercent)
  }

  @Test
  fun `builds connected snapshot for valid wifi metrics`() {
    val snapshot = WifiTelemetryCalculator.fromRawMetrics(-54, 5180, 433)
    assertTrue(snapshot.isConnected)
    assertEquals(-54, snapshot.rssiDbm)
    assertEquals(92, snapshot.signalPercent)
    assertEquals(5180, snapshot.frequencyMhz)
    assertEquals(FrequencyBand.BAND_5_GHZ, snapshot.band)
    assertEquals(433, snapshot.linkSpeedMbps)
    assertEquals(SignalQuality.STRONG, snapshot.quality)
  }
}
