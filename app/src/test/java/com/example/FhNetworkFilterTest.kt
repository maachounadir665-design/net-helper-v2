package com.example

import com.example.domain.FhNetworkFilter
import com.example.domain.NearbyFhNetwork
import com.example.domain.RawScannedWifi
import com.example.domain.SignalQuality
import com.example.domain.SsidConverter
import com.example.domain.SsidConverter.ConversionFormat
import com.example.domain.SsidConverter.ConversionResult
import com.example.ui.InspectorViewModel
import com.example.ui.RadarBlipMapper
import com.example.ui.WifiScanUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FhNetworkFilterTest {

  @Test
  fun `normalizes quoted vendor ssids and rejects unknown ssid token`() {
    assertEquals("fh_55d4f0", FhNetworkFilter.normalizeSsid("\"fh_55d4f0\""))
    assertNull(FhNetworkFilter.normalizeSsid("<unknown ssid>"))
    assertNull(FhNetworkFilter.normalizeSsid("\"<unknown ssid>\""))
    assertNull(FhNetworkFilter.normalizeSsid("   "))
  }

  @Test
  fun `filters strictly for ssids starting with fh_ ignoring case`() {
    val raw = listOf(
      RawScannedWifi("\"fh_55d4f0\"", -58, 2437),
      RawScannedWifi("FH_A3C910", -67, 5180),
      RawScannedWifi("Fh_001122", -81, 2412),
      RawScannedWifi("a3c910_fh", -50),
      RawScannedWifi("HomeWifi", -44),
      RawScannedWifi("fh55d4f0", -52),
      RawScannedWifi("my_fh_55d4f0", -49),
      RawScannedWifi("", -60),
    )

    val filtered = FhNetworkFilter.filterAndSort(raw)
    assertEquals(listOf("fh_55d4f0", "FH_A3C910", "Fh_001122"), filtered.map { it.ssid })
    assertEquals(SignalQuality.STRONG, filtered[0].quality)
    assertEquals(2437, filtered[0].frequencyMhz)
    assertEquals(SignalQuality.MEDIUM, filtered[1].quality)
    assertEquals(SignalQuality.WEAK, filtered[2].quality)
  }

  @Test
  fun `deduplicates case-insensitively keeping strongest signal and sorting descending`() {
    val raw = listOf(
      RawScannedWifi("fh_55d4f0", -74),
      RawScannedWifi("FH_55D4F0", -55),
      RawScannedWifi("fh_123456", -62),
      RawScannedWifi("fh_abcdef", -127),
      RawScannedWifi("fh_" + "a".repeat(SsidConverter.MAX_INPUT_LENGTH), -50),
    )

    val filtered = FhNetworkFilter.filterAndSort(raw)
    assertEquals(2, filtered.size)
    assertEquals("FH_55D4F0", filtered[0].ssid)
    assertEquals(-55, filtered[0].rssiDbm)
    assertEquals("fh_123456", filtered[1].ssid)
    assertEquals(-62, filtered[1].rssiDbm)
  }

  @Test
  fun `radar blip mapper is deterministic and places stronger signals nearer the center`() {
    val strong = NearbyFhNetwork("fh_55d4f0", -42, SignalQuality.STRONG)
    val weak = NearbyFhNetwork("fh_99aabb", -88, SignalQuality.WEAK)

    val first = RadarBlipMapper.mapNetworks(listOf(strong, weak))
    val second = RadarBlipMapper.mapNetworks(listOf(strong, weak))

    assertEquals(first, second)
    assertTrue(first[0].angleDegrees in 0f..<360f)
    assertTrue(first[1].angleDegrees in 0f..<360f)
    assertTrue(first[0].radiusFraction < first[1].radiusFraction)
    assertEquals(
      RadarBlipMapper.stableAngleDegrees("fh_55d4f0"),
      RadarBlipMapper.stableAngleDegrees("FH_55D4F0"),
      0.001f,
    )
  }

  @Test
  fun `selecting scanned fh network switches format to fh-to-wlan and converts immediately`() {
    val viewModel = InspectorViewModel()
    viewModel.onSelectFormat(ConversionFormat.WLAN_TO_FH)

    viewModel.onSelectScannedNetwork("fh_55d4f0")

    val state = viewModel.uiState.value
    assertEquals(ConversionFormat.FH_TO_WLAN, state.selectedFormat)
    assertEquals("fh_55d4f0", state.input)
    assertEquals("fh_55d4f0", state.lastScannedSsid)
    assertTrue(state.result is ConversionResult.Success)
    assertTrue(state.lastScannedResult is ConversionResult.Success)
    assertEquals("wlanaa2b0f", (state.result as ConversionResult.Success).output)
    assertEquals("wlanaa2b0f", (state.lastScannedResult as ConversionResult.Success).output)
    assertEquals(1, state.resultHighlightTick)
    assertEquals(1, state.history.size)
  }

  @Test
  fun `radar panel toggles cleanly, switches sections, and tracks precise location denial flag`() {
    val viewModel = InspectorViewModel()
    assertEquals(com.example.ui.AppSection.SCANNER, viewModel.uiState.value.selectedSection)

    viewModel.onSelectSection(com.example.ui.AppSection.CONVERTER)
    assertEquals(com.example.ui.AppSection.CONVERTER, viewModel.uiState.value.selectedSection)

    viewModel.onSelectSection(com.example.ui.AppSection.SIGNAL)
    assertEquals(com.example.ui.AppSection.SIGNAL, viewModel.uiState.value.selectedSection)

    assertTrue(viewModel.uiState.value.isRadarExpanded)
    viewModel.onToggleRadarExpanded()
    assertFalse(viewModel.uiState.value.isRadarExpanded)
    viewModel.onToggleRadarExpanded()
    assertTrue(viewModel.uiState.value.isRadarExpanded)

    viewModel.onScanPermissionDenied(needsPreciseLocation = true)
    assertEquals(
      WifiScanUiState.PermissionRequired(needsPreciseLocation = true),
      viewModel.uiState.value.scanState,
    )
  }
}
