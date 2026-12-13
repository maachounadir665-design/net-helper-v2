package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.InMemoryPreferencesStore
import com.example.data.UserPreferencesStore
import com.example.domain.DeviceScanReadiness
import com.example.domain.NearbyFhNetwork
import com.example.domain.SmartStatusAlert
import com.example.domain.SmartStatusResolver
import com.example.domain.SsidConverter
import com.example.domain.SsidConverter.ConversionFormat
import com.example.domain.SsidConverter.ConversionResult
import com.example.domain.WifiScanOutcome
import com.example.domain.WifiSignalSnapshot
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppSection {
  SCANNER,
  CONVERTER,
  SIGNAL,
}

enum class AppLanguage(
  val code: String,
  val shortLabel: String,
  val isRtl: Boolean,
  val locale: Locale,
) {
  EN("en", "EN", false, Locale.ENGLISH),
  FR("fr", "FR", false, Locale.FRENCH),
  AR("ar", "AR", true, Locale.forLanguageTag("ar"));

  companion object {
    fun fromLocale(locale: Locale): AppLanguage = fromCode(locale.language)

    fun fromCode(code: String): AppLanguage = when (code.lowercase(Locale.ROOT)) {
      "ar" -> AR
      "fr" -> FR
      else -> EN
    }
  }
}

sealed interface WifiScanUiState {
  data object Idle : WifiScanUiState
  data class Scanning(val previousNetworks: List<NearbyFhNetwork> = emptyList()) : WifiScanUiState
  data class Results(
    val networks: List<NearbyFhNetwork>,
    val isRateLimited: Boolean = false,
  ) : WifiScanUiState

  data class Empty(val isRateLimited: Boolean = false) : WifiScanUiState
  data class PermissionRequired(val needsPreciseLocation: Boolean = false) : WifiScanUiState
  data object WifiDisabled : WifiScanUiState
  data object LocationDisabled : WifiScanUiState
}

data class ConversionHistoryItem(
  val input: String,
  val output: String,
  val format: ConversionFormat,
)

data class InspectorUiState(
  val selectedSection: AppSection = AppSection.SCANNER,
  val input: String = "",
  val selectedFormat: ConversionFormat = ConversionFormat.FH_TO_WLAN,
  val result: ConversionResult = ConversionResult.Empty,
  val lastScannedSsid: String? = null,
  val lastScannedResult: ConversionResult = ConversionResult.Empty,
  val conversionTick: Int = 0,
  val resultHighlightTick: Int = 0,
  val scanState: WifiScanUiState = WifiScanUiState.Idle,
  val isRadarExpanded: Boolean = true,
  val history: List<ConversionHistoryItem> = emptyList(),
  val selectedLanguage: AppLanguage = AppLanguage.fromLocale(Locale.getDefault()),
  val wifiSignal: WifiSignalSnapshot = WifiSignalSnapshot(),
  val deviceReadiness: DeviceScanReadiness = DeviceScanReadiness(),
) {
  val smartStatusAlert: SmartStatusAlert?
    get() = SmartStatusResolver.resolve(deviceReadiness, wifiSignal.isConnected)
}

class InspectorViewModel(
  private val preferencesStore: UserPreferencesStore = InMemoryPreferencesStore(),
) : ViewModel() {
  private val initialPrefs = preferencesStore.load()
  private val _uiState = MutableStateFlow(
    InspectorUiState(
      selectedFormat = ConversionFormat.FH_TO_WLAN,
      isRadarExpanded = initialPrefs.isRadarExpanded,
      selectedLanguage = AppLanguage.fromCode(initialPrefs.languageCode),
    ),
  )
  val uiState: StateFlow<InspectorUiState> = _uiState.asStateFlow()
  private var scanJob: Job? = null

  fun onSelectSection(section: AppSection) {
    _uiState.update { state ->
      if (state.selectedSection == section) state else state.copy(selectedSection = section)
    }
  }

  fun onInputChanged(value: String) {
    val bounded = value.take(SsidConverter.MAX_INPUT_LENGTH + 1)
    _uiState.update { state ->
      state.copy(
        input = bounded,
        result = if (bounded.isBlank()) ConversionResult.Empty else state.result,
      )
    }
  }

  fun onSelectFormat(format: ConversionFormat) {
    // One-way fh -> wlan only: reverse conversion is disabled.
    val enforced = ConversionFormat.FH_TO_WLAN
    if (_uiState.value.selectedFormat != enforced) {
      preferencesStore.setConversionFormat(enforced)
      _uiState.update { it.copy(selectedFormat = enforced) }
    }
  }

  fun onConvert() {
    val state = _uiState.value
    val conversion = SsidConverter.convert(state.input, ConversionFormat.FH_TO_WLAN)
    _uiState.update { current ->
      current.copy(
        selectedFormat = ConversionFormat.FH_TO_WLAN,
        result = conversion,
        conversionTick = current.conversionTick + 1,
        history = appendHistory(current.history, conversion),
      )
    }
  }

  fun onSelectScannedNetwork(ssid: String) {
    val bounded = ssid.trim().take(SsidConverter.MAX_INPUT_LENGTH + 1)
    val format = ConversionFormat.FH_TO_WLAN
    preferencesStore.setConversionFormat(format)
    val conversion = SsidConverter.convert(bounded, format)
    _uiState.update { current ->
      current.copy(
        selectedFormat = format,
        input = bounded,
        result = conversion,
        lastScannedSsid = bounded.ifEmpty { null },
        lastScannedResult = conversion,
        conversionTick = current.conversionTick + 1,
        resultHighlightTick = current.resultHighlightTick + 1,
        history = appendHistory(current.history, conversion),
      )
    }
  }

  fun onToggleRadarExpanded() {
    val next = !_uiState.value.isRadarExpanded
    preferencesStore.setRadarExpanded(next)
    _uiState.update { it.copy(isRadarExpanded = next) }
  }

  fun onStartWifiScan(performScan: suspend () -> WifiScanOutcome) {
    val currentScan = _uiState.value.scanState
    if (currentScan is WifiScanUiState.Scanning) return
    val previousNetworks = (currentScan as? WifiScanUiState.Results)?.networks.orEmpty()
    preferencesStore.setRadarExpanded(true)
    scanJob?.cancel()
    scanJob = viewModelScope.launch {
      _uiState.update {
        it.copy(
          isRadarExpanded = true,
          scanState = WifiScanUiState.Scanning(previousNetworks = previousNetworks),
        )
      }
      val nextState = when (val outcome = performScan()) {
        is WifiScanOutcome.Success -> {
          val sorted = sortStrongestFirst(outcome.networks)
          if (sorted.isEmpty()) {
            WifiScanUiState.Empty(isRateLimited = outcome.isRateLimited)
          } else {
            WifiScanUiState.Results(
              networks = sorted,
              isRateLimited = outcome.isRateLimited,
            )
          }
        }
        is WifiScanOutcome.PermissionRequired ->
          WifiScanUiState.PermissionRequired(needsPreciseLocation = outcome.needsPreciseLocation)
        WifiScanOutcome.WifiDisabled -> WifiScanUiState.WifiDisabled
        WifiScanOutcome.LocationDisabled -> WifiScanUiState.LocationDisabled
      }
      _uiState.update { it.copy(scanState = nextState) }
    }
  }

  fun onScanPermissionDenied(needsPreciseLocation: Boolean = false) {
    scanJob?.cancel()
    _uiState.update {
      it.copy(
        scanState = WifiScanUiState.PermissionRequired(needsPreciseLocation = needsPreciseLocation),
        deviceReadiness = it.deviceReadiness.copy(
          hasScanPermission = false,
          hasOnlyApproximateLocation = needsPreciseLocation,
        ),
      )
    }
  }

  fun onPasteText(pasted: String) {
    val bounded = pasted.trim().take(SsidConverter.MAX_INPUT_LENGTH + 1)
    preferencesStore.setConversionFormat(ConversionFormat.FH_TO_WLAN)
    _uiState.update {
      it.copy(
        input = bounded,
        selectedFormat = ConversionFormat.FH_TO_WLAN,
      )
    }
    onConvert()
  }

  fun onClearInput() {
    _uiState.update { it.copy(input = "", result = ConversionResult.Empty) }
  }

  fun onSelectHistoryItem(item: ConversionHistoryItem) {
    preferencesStore.setConversionFormat(ConversionFormat.FH_TO_WLAN)
    _uiState.update {
      it.copy(
        input = item.input,
        selectedFormat = ConversionFormat.FH_TO_WLAN,
      )
    }
    onConvert()
  }

  fun onClearHistory() {
    _uiState.update { it.copy(history = emptyList()) }
  }

  fun onSelectLanguage(language: AppLanguage) {
    if (_uiState.value.selectedLanguage == language) return
    preferencesStore.setLanguageCode(language.code)
    _uiState.update { it.copy(selectedLanguage = language) }
  }

  fun onWifiSignalUpdated(snapshot: WifiSignalSnapshot) {
    _uiState.update { state ->
      if (state.wifiSignal == snapshot) state else state.copy(wifiSignal = snapshot)
    }
  }

  fun onDeviceReadinessUpdated(readiness: DeviceScanReadiness) {
    _uiState.update { state ->
      val clearedScanState = when (state.scanState) {
        WifiScanUiState.WifiDisabled ->
          if (readiness.isWifiEnabled) WifiScanUiState.Idle else state.scanState
        WifiScanUiState.LocationDisabled ->
          if (readiness.isLocationEnabled) WifiScanUiState.Idle else state.scanState
        is WifiScanUiState.PermissionRequired ->
          if (readiness.hasScanPermission) {
            WifiScanUiState.Idle
          } else {
            WifiScanUiState.PermissionRequired(readiness.hasOnlyApproximateLocation)
          }
        else -> state.scanState
      }
      if (state.deviceReadiness == readiness && state.scanState == clearedScanState) {
        state
      } else {
        state.copy(deviceReadiness = readiness, scanState = clearedScanState)
      }
    }
  }

  private fun sortStrongestFirst(networks: List<NearbyFhNetwork>): List<NearbyFhNetwork> {
    return networks.sortedWith(
      compareByDescending<NearbyFhNetwork> { it.rssiDbm }
        .thenBy { it.ssid.lowercase(Locale.ROOT) },
    )
  }

  private fun appendHistory(
    current: List<ConversionHistoryItem>,
    conversion: ConversionResult,
  ): List<ConversionHistoryItem> {
    if (conversion !is ConversionResult.Success) return current
    val newItem = ConversionHistoryItem(
      input = conversion.cleanedInput,
      output = conversion.output,
      format = conversion.format,
    )
    return (listOf(newItem) + current.filterNot {
      it.input == newItem.input && it.format == newItem.format
    }).take(MAX_HISTORY)
  }

  companion object {
    private const val MAX_HISTORY = 12

    fun factory(preferencesStore: UserPreferencesStore): ViewModelProvider.Factory {
      return object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return InspectorViewModel(preferencesStore) as T
        }
      }
    }
  }
}
