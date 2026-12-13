package com.example.domain

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import android.os.SystemClock
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

data class RawScannedWifi(
  val ssid: String,
  val rssiDbm: Int,
  val frequencyMhz: Int? = null,
)

data class NearbyFhNetwork(
  val ssid: String,
  val rssiDbm: Int,
  val quality: SignalQuality,
  val signalPercent: Int = WifiTelemetryCalculator.rssiToPercent(rssiDbm),
  val frequencyMhz: Int? = null,
)

sealed interface WifiScanOutcome {
  data class Success(
    val networks: List<NearbyFhNetwork>,
    val isRateLimited: Boolean = false,
  ) : WifiScanOutcome

  data class PermissionRequired(
    val needsPreciseLocation: Boolean = false,
  ) : WifiScanOutcome

  data object WifiDisabled : WifiScanOutcome
  data object LocationDisabled : WifiScanOutcome
}

private enum class ScanTriggerStatus {
  FRESH_RESULTS,
  RATE_LIMITED,
  TIMED_OUT,
}

object FhNetworkFilter {
  private const val REQUIRED_PREFIX = "fh_"
  private const val UNKNOWN_SSID_TOKEN = "<unknown ssid>"

  fun normalizeSsid(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val trimmed = raw.trim()
    val unquoted = if (trimmed.length >= 2 && trimmed.startsWith('"') && trimmed.endsWith('"')) {
      trimmed.substring(1, trimmed.length - 1).trim()
    } else {
      trimmed
    }
    if (unquoted.isEmpty() || unquoted.equals(UNKNOWN_SSID_TOKEN, ignoreCase = true)) {
      return null
    }
    return unquoted
  }

  fun filterAndSort(rawResults: List<RawScannedWifi>): List<NearbyFhNetwork> {
    if (rawResults.isEmpty()) return emptyList()

    val strongestByKey = LinkedHashMap<String, NearbyFhNetwork>()
    for (entry in rawResults) {
      val ssid = normalizeSsid(entry.ssid) ?: continue
      if (!ssid.startsWith(REQUIRED_PREFIX, ignoreCase = true)) continue
      if (ssid.length > SsidConverter.MAX_INPUT_LENGTH) continue
      if (!WifiTelemetryCalculator.isValidRssi(entry.rssiDbm)) continue

      val key = ssid.lowercase(Locale.ROOT)
      val existing = strongestByKey[key]
      if (existing == null || entry.rssiDbm > existing.rssiDbm) {
        strongestByKey[key] = NearbyFhNetwork(
          ssid = ssid,
          rssiDbm = entry.rssiDbm,
          quality = WifiTelemetryCalculator.classifyStrength(entry.rssiDbm),
          signalPercent = WifiTelemetryCalculator.rssiToPercent(entry.rssiDbm),
          frequencyMhz = entry.frequencyMhz?.takeIf { it > 0 },
        )
      }
    }

    return strongestByKey.values.sortedWith(
      compareByDescending<NearbyFhNetwork> { it.rssiDbm }
        .thenBy { it.ssid.lowercase(Locale.ROOT) },
    )
  }
}

class AndroidWifiScanner(context: Context) {
  private val appContext = context.applicationContext
  private val wifiManager =
    appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
  private val locationManager =
    appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

  fun requiredPermissions(): Array<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    arrayOf(
      Manifest.permission.ACCESS_FINE_LOCATION,
      Manifest.permission.ACCESS_COARSE_LOCATION,
      Manifest.permission.NEARBY_WIFI_DEVICES,
    )
  } else {
    arrayOf(
      Manifest.permission.ACCESS_FINE_LOCATION,
      Manifest.permission.ACCESS_COARSE_LOCATION,
    )
  }

  fun hasScanPermission(): Boolean {
    val fineGranted = isPermissionGranted(Manifest.permission.ACCESS_FINE_LOCATION)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      return fineGranted
    }
    return fineGranted || isPermissionGranted(Manifest.permission.ACCESS_COARSE_LOCATION)
  }

  fun hasOnlyApproximateLocation(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
    val fineGranted = isPermissionGranted(Manifest.permission.ACCESS_FINE_LOCATION)
    val coarseGranted = isPermissionGranted(Manifest.permission.ACCESS_COARSE_LOCATION)
    return coarseGranted && !fineGranted
  }

  fun isWifiEnabled(): Boolean {
    val manager = wifiManager ?: return false
    return try {
      manager.isWifiEnabled
    } catch (_: SecurityException) {
      false
    }
  }

  fun isLocationEnabled(): Boolean {
    val manager = locationManager ?: return true
    return LocationManagerCompat.isLocationEnabled(manager)
  }

  fun isReadyToScan(): Boolean = hasScanPermission() && isWifiEnabled() && isLocationEnabled()

  suspend fun scanNearbyFhNetworks(timeoutMs: Long = SCAN_TIMEOUT_MS): WifiScanOutcome {
    if (!hasScanPermission()) {
      return WifiScanOutcome.PermissionRequired(
        needsPreciseLocation = hasOnlyApproximateLocation(),
      )
    }
    val manager = wifiManager ?: return WifiScanOutcome.WifiDisabled
    val wifiEnabled = try {
      manager.isWifiEnabled
    } catch (_: SecurityException) {
      return WifiScanOutcome.PermissionRequired(
        needsPreciseLocation = hasOnlyApproximateLocation(),
      )
    }
    if (!wifiEnabled) {
      return WifiScanOutcome.WifiDisabled
    }
    if (!isLocationEnabled()) {
      return WifiScanOutcome.LocationDisabled
    }

    val startedAtMs = SystemClock.elapsedRealtime()
    return try {
      val triggerStatus = awaitScanTrigger(manager, timeoutMs)
      val elapsedMs = SystemClock.elapsedRealtime() - startedAtMs
      if (elapsedMs < MIN_SWEEP_DURATION_MS) {
        delay(MIN_SWEEP_DURATION_MS - elapsedMs)
      }
      val raw = readCachedResults(manager)
      WifiScanOutcome.Success(
        networks = FhNetworkFilter.filterAndSort(raw),
        isRateLimited = triggerStatus != ScanTriggerStatus.FRESH_RESULTS,
      )
    } catch (_: SecurityException) {
      WifiScanOutcome.PermissionRequired(
        needsPreciseLocation = hasOnlyApproximateLocation(),
      )
    }
  }

  private suspend fun awaitScanTrigger(
    manager: WifiManager,
    timeoutMs: Long,
  ): ScanTriggerStatus {
    val result = withTimeoutOrNull(timeoutMs) {
      suspendCancellableCoroutine<ScanTriggerStatus> { continuation ->
        val finished = AtomicBoolean(false)
        var unregisterApi30Callback: (() -> Unit)? = null

        lateinit var receiver: BroadcastReceiver
        fun complete(status: ScanTriggerStatus) {
          if (finished.compareAndSet(false, true)) {
            safeUnregister(receiver)
            unregisterApi30Callback?.invoke()
            if (continuation.isActive) {
              continuation.resume(status)
            }
          }
        }

        receiver = object : BroadcastReceiver() {
          override fun onReceive(context: Context?, intent: Intent?) {
            val updated = intent?.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, true) ?: true
            complete(
              if (updated) ScanTriggerStatus.FRESH_RESULTS else ScanTriggerStatus.RATE_LIMITED,
            )
          }
        }

        val filter = IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
        ContextCompat.registerReceiver(
          appContext,
          receiver,
          filter,
          ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          unregisterApi30Callback = registerScanCallbackApi30(manager) {
            complete(ScanTriggerStatus.FRESH_RESULTS)
          }
        }

        continuation.invokeOnCancellation {
          if (finished.compareAndSet(false, true)) {
            safeUnregister(receiver)
            unregisterApi30Callback?.invoke()
          }
        }

        @Suppress("DEPRECATION")
        val started = try {
          manager.startScan()
        } catch (_: SecurityException) {
          false
        }

        // Android 9+ throttles foreground apps to 4 scans per 2 minutes and returns false.
        if (!started) {
          complete(ScanTriggerStatus.RATE_LIMITED)
        }
      }
    }
    return result ?: ScanTriggerStatus.TIMED_OUT
  }

  @RequiresApi(Build.VERSION_CODES.R)
  private fun registerScanCallbackApi30(
    manager: WifiManager,
    onAvailable: () -> Unit,
  ): (() -> Unit)? {
    val callback = object : WifiManager.ScanResultsCallback() {
      override fun onScanResultsAvailable() {
        onAvailable()
      }
    }
    return try {
      manager.registerScanResultsCallback(ContextCompat.getMainExecutor(appContext), callback)
      val unregister: () -> Unit = {
        try {
          manager.unregisterScanResultsCallback(callback)
        } catch (_: IllegalArgumentException) {
          // Callback already unregistered.
        }
      }
      unregister
    } catch (_: SecurityException) {
      null
    }
  }

  private fun readCachedResults(manager: WifiManager): List<RawScannedWifi> {
    val scanResults = try {
      manager.scanResults.orEmpty()
    } catch (_: SecurityException) {
      throw SecurityException("Precise location permission required to read Wi-Fi scan results")
    }
    return scanResults.mapNotNull { result ->
      val ssid = FhNetworkFilter.normalizeSsid(extractSsid(result)) ?: return@mapNotNull null
      RawScannedWifi(
        ssid = ssid,
        rssiDbm = result.level,
        frequencyMhz = result.frequency,
      )
    }
  }

  private fun extractSsid(result: ScanResult): String? {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      result.wifiSsid?.bytes?.toString(Charsets.UTF_8)
    } else {
      @Suppress("DEPRECATION")
      result.SSID
    }
  }

  private fun isPermissionGranted(permission: String): Boolean {
    return ContextCompat.checkSelfPermission(appContext, permission) ==
      PackageManager.PERMISSION_GRANTED
  }

  private fun safeUnregister(receiver: BroadcastReceiver) {
    try {
      appContext.unregisterReceiver(receiver)
    } catch (_: IllegalArgumentException) {
      // Receiver already unregistered.
    }
  }

  private companion object {
    const val SCAN_TIMEOUT_MS = 4_500L
    const val MIN_SWEEP_DURATION_MS = 900L
  }
}
