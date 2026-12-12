package com.example

import com.example.data.InMemoryPreferencesStore
import com.example.data.UserPreferences
import com.example.domain.DeviceScanReadiness
import com.example.domain.LinkAddressExtractor
import com.example.domain.SmartStatusAlert
import com.example.domain.SmartStatusResolver
import com.example.domain.SsidConverter.ConversionFormat
import com.example.ui.AppLanguage
import com.example.ui.InspectorViewModel
import com.example.ui.WifiScanUiState
import java.net.InetAddress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class PreferencesAndStatusTest {

  @Test
  fun `restores language and radar state while enforcing one-way fh to wlan conversion`() {
    val store = InMemoryPreferencesStore(
      UserPreferences(
        isDarkTheme = false,
        languageCode = "ar",
        conversionFormat = ConversionFormat.WLAN_TO_FH,
        isRadarExpanded = false,
      ),
    )

    val initialVm = InspectorViewModel(store)
    assertEquals(AppLanguage.AR, initialVm.uiState.value.selectedLanguage)
    assertEquals(ConversionFormat.FH_TO_WLAN, initialVm.uiState.value.selectedFormat)
    assertFalse(initialVm.uiState.value.isRadarExpanded)

    initialVm.onSelectLanguage(AppLanguage.FR)
    initialVm.onSelectFormat(ConversionFormat.WLAN_TO_FH)
    initialVm.onPasteText("wlanaa2b0f")
    initialVm.onToggleRadarExpanded()

    assertEquals(ConversionFormat.FH_TO_WLAN, initialVm.uiState.value.selectedFormat)

    val restoredVm = InspectorViewModel(store)
    assertEquals(AppLanguage.FR, restoredVm.uiState.value.selectedLanguage)
    assertEquals(ConversionFormat.FH_TO_WLAN, restoredVm.uiState.value.selectedFormat)
    assertEquals(true, restoredVm.uiState.value.isRadarExpanded)
  }

  @Test
  fun `smart status resolver enforces strict actionable priority order`() {
    assertEquals(
      SmartStatusAlert.WifiDisabled,
      SmartStatusResolver.resolve(
        DeviceScanReadiness(isWifiEnabled = false, isLocationEnabled = false, hasScanPermission = false),
        isWifiConnected = false,
      ),
    )
    assertEquals(
      SmartStatusAlert.LocationDisabled,
      SmartStatusResolver.resolve(
        DeviceScanReadiness(isWifiEnabled = true, isLocationEnabled = false, hasScanPermission = false),
        isWifiConnected = false,
      ),
    )
    assertEquals(
      SmartStatusAlert.PermissionMissing(needsPreciseLocation = true),
      SmartStatusResolver.resolve(
        DeviceScanReadiness(
          isWifiEnabled = true,
          isLocationEnabled = true,
          hasScanPermission = false,
          hasOnlyApproximateLocation = true,
        ),
        isWifiConnected = false,
      ),
    )
    assertEquals(
      SmartStatusAlert.OfflineDisconnected,
      SmartStatusResolver.resolve(
        DeviceScanReadiness(isWifiEnabled = true, isLocationEnabled = true, hasScanPermission = true),
        isWifiConnected = false,
      ),
    )
    assertNull(
      SmartStatusResolver.resolve(
        DeviceScanReadiness(isWifiEnabled = true, isLocationEnabled = true, hasScanPermission = true),
        isWifiConnected = true,
      ),
    )
  }

  @Test
  fun `clears stale permission blocker automatically once permission is restored`() {
    val vm = InspectorViewModel()
    vm.onScanPermissionDenied(needsPreciseLocation = true)
    assertEquals(
      WifiScanUiState.PermissionRequired(needsPreciseLocation = true),
      vm.uiState.value.scanState,
    )

    vm.onDeviceReadinessUpdated(
      DeviceScanReadiness(isWifiEnabled = true, isLocationEnabled = true, hasScanPermission = true),
    )
    assertEquals(WifiScanUiState.Idle, vm.uiState.value.scanState)
  }

  @Test
  fun `link address extractor prefers non-loopback IPv4 for IP and default gateway`() {
    val loopback = InetAddress.getByName("127.0.0.1")
    val ipv6 = InetAddress.getByName("2001:db8::10")
    val ipv4 = InetAddress.getByName("192.168.1.42")
    assertEquals("192.168.1.42", LinkAddressExtractor.pickPreferredIp(listOf(loopback, ipv6, ipv4)))

    val defaultGw = InetAddress.getByName("192.168.1.1")
    val fallbackGw = InetAddress.getByName("10.0.0.1")
    assertEquals("192.168.1.1", LinkAddressExtractor.pickPreferredGateway(listOf(defaultGw), listOf(fallbackGw)))
    assertEquals("10.0.0.1", LinkAddressExtractor.pickPreferredGateway(emptyList(), listOf(fallbackGw)))
  }
}
