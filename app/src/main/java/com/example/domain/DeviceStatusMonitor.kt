package com.example.domain

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

data class DeviceScanReadiness(
  val isWifiEnabled: Boolean = true,
  val isLocationEnabled: Boolean = true,
  val hasScanPermission: Boolean = true,
  val hasOnlyApproximateLocation: Boolean = false,
)

sealed interface SmartStatusAlert {
  data object WifiDisabled : SmartStatusAlert
  data object LocationDisabled : SmartStatusAlert
  data class PermissionMissing(val needsPreciseLocation: Boolean = false) : SmartStatusAlert
  data object OfflineDisconnected : SmartStatusAlert
}

object SmartStatusResolver {
  fun resolve(
    readiness: DeviceScanReadiness,
    isWifiConnected: Boolean,
  ): SmartStatusAlert? = when {
    !readiness.isWifiEnabled -> SmartStatusAlert.WifiDisabled
    !readiness.isLocationEnabled -> SmartStatusAlert.LocationDisabled
    !readiness.hasScanPermission -> SmartStatusAlert.PermissionMissing(
      needsPreciseLocation = readiness.hasOnlyApproximateLocation,
    )
    !isWifiConnected -> SmartStatusAlert.OfflineDisconnected
    else -> null
  }
}

class AndroidDeviceStatusMonitor(
  context: Context,
  private val scanner: AndroidWifiScanner,
) {
  private val appContext = context.applicationContext

  fun readCurrent(): DeviceScanReadiness = DeviceScanReadiness(
    isWifiEnabled = scanner.isWifiEnabled(),
    isLocationEnabled = scanner.isLocationEnabled(),
    hasScanPermission = scanner.hasScanPermission(),
    hasOnlyApproximateLocation = scanner.hasOnlyApproximateLocation(),
  )

  fun observe(): Flow<DeviceScanReadiness> = callbackFlow {
    trySend(readCurrent())

    val receiver = object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        trySend(readCurrent())
      }
    }

    val filter = IntentFilter().apply {
      addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
      addAction(LocationManager.PROVIDERS_CHANGED_ACTION)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        addAction(LocationManager.MODE_CHANGED_ACTION)
      }
    }

    ContextCompat.registerReceiver(
      appContext,
      receiver,
      filter,
      ContextCompat.RECEIVER_NOT_EXPORTED,
    )

    awaitClose {
      try {
        appContext.unregisterReceiver(receiver)
      } catch (_: IllegalArgumentException) {
        // Receiver already unregistered.
      }
    }
  }.distinctUntilChanged()
}
