package com.example.domain

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class SignalQuality {
  STRONG,
  MEDIUM,
  WEAK,
  UNAVAILABLE,
}

enum class FrequencyBand {
  BAND_2_4_GHZ,
  BAND_5_GHZ,
  BAND_6_GHZ,
  UNKNOWN,
}

data class WifiSignalSnapshot(
  val isConnected: Boolean = false,
  val ssid: String? = null,
  val rssiDbm: Int? = null,
  val signalPercent: Int = 0,
  val frequencyMhz: Int? = null,
  val band: FrequencyBand = FrequencyBand.UNKNOWN,
  val linkSpeedMbps: Int? = null,
  val localIpAddress: String? = null,
  val gatewayAddress: String? = null,
  val quality: SignalQuality = SignalQuality.UNAVAILABLE,
)

object LinkAddressExtractor {
  fun pickPreferredIp(addresses: List<InetAddress>): String? {
    val usable = addresses.filter { !it.isLoopbackAddress && !it.isAnyLocalAddress }
    val ipv4 = usable.firstOrNull { it is Inet4Address && !it.isLinkLocalAddress }
      ?: usable.firstOrNull { it is Inet4Address }
    if (ipv4 != null) return formatAddress(ipv4)
    val ipv6 = usable.firstOrNull { it is Inet6Address && !it.isLinkLocalAddress }
      ?: usable.firstOrNull { it is Inet6Address }
    return ipv6?.let(::formatAddress)
  }

  fun pickPreferredGateway(
    defaultGateways: List<InetAddress>,
    fallbackGateways: List<InetAddress>,
  ): String? {
    return pickGatewayCandidate(defaultGateways) ?: pickGatewayCandidate(fallbackGateways)
  }

  private fun pickGatewayCandidate(candidates: List<InetAddress>): String? {
    val usable = candidates.filter { !it.isLoopbackAddress && !it.isAnyLocalAddress }
    val ipv4 = usable.firstOrNull { it is Inet4Address }
    if (ipv4 != null) return formatAddress(ipv4)
    val ipv6 = usable.firstOrNull { it is Inet6Address }
    return ipv6?.let(::formatAddress)
  }

  private fun formatAddress(address: InetAddress): String? {
    val host = address.hostAddress?.substringBefore('%')?.trim()
    return host?.takeIf { it.isNotEmpty() }
  }
}

object WifiTelemetryCalculator {
  private const val MIN_RSSI_DBM = -100
  private const val MAX_RSSI_DBM = -50
  private const val STRONG_THRESHOLD_DBM = -60
  private const val MEDIUM_THRESHOLD_DBM = -75

  fun isValidRssi(rssiDbm: Int): Boolean = rssiDbm in -126..0

  fun rssiToPercent(rssiDbm: Int): Int {
    if (!isValidRssi(rssiDbm)) return 0
    return when {
      rssiDbm <= MIN_RSSI_DBM -> 0
      rssiDbm >= MAX_RSSI_DBM -> 100
      else -> ((rssiDbm - MIN_RSSI_DBM) * 100) / (MAX_RSSI_DBM - MIN_RSSI_DBM)
    }
  }

  fun classifyStrength(rssiDbm: Int?): SignalQuality {
    if (rssiDbm == null || !isValidRssi(rssiDbm)) return SignalQuality.UNAVAILABLE
    return when {
      rssiDbm >= STRONG_THRESHOLD_DBM -> SignalQuality.STRONG
      rssiDbm >= MEDIUM_THRESHOLD_DBM -> SignalQuality.MEDIUM
      else -> SignalQuality.WEAK
    }
  }

  fun frequencyToBand(frequencyMhz: Int?): FrequencyBand {
    if (frequencyMhz == null || frequencyMhz <= 0) return FrequencyBand.UNKNOWN
    return when (frequencyMhz) {
      in 2400..2500 -> FrequencyBand.BAND_2_4_GHZ
      in 4900..5899 -> FrequencyBand.BAND_5_GHZ
      in 5925..7125 -> FrequencyBand.BAND_6_GHZ
      else -> FrequencyBand.UNKNOWN
    }
  }

  fun fromRawMetrics(
    rssiDbm: Int?,
    frequencyMhz: Int?,
    linkSpeedMbps: Int?,
    ssid: String? = null,
    localIpAddress: String? = null,
    gatewayAddress: String? = null,
  ): WifiSignalSnapshot {
    val validRssi = rssiDbm?.takeIf(::isValidRssi) ?: return WifiSignalSnapshot()
    val validFrequency = frequencyMhz?.takeIf { it > 0 }
    val validLinkSpeed = linkSpeedMbps?.takeIf { it > 0 }
    return WifiSignalSnapshot(
      isConnected = true,
      ssid = FhNetworkFilter.normalizeSsid(ssid),
      rssiDbm = validRssi,
      signalPercent = rssiToPercent(validRssi),
      frequencyMhz = validFrequency,
      band = frequencyToBand(validFrequency),
      linkSpeedMbps = validLinkSpeed,
      localIpAddress = localIpAddress?.takeIf { it.isNotBlank() },
      gatewayAddress = gatewayAddress?.takeIf { it.isNotBlank() },
      quality = classifyStrength(validRssi),
    )
  }
}

class AndroidWifiSignalReader(context: Context) {
  private val appContext = context.applicationContext
  private val connectivityManager =
    appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
  private val wifiManager =
    appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

  fun readCurrent(): WifiSignalSnapshot {
    val cm = connectivityManager ?: return WifiSignalSnapshot()
    return try {
      val activeNetwork = cm.activeNetwork ?: return WifiSignalSnapshot()
      val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return WifiSignalSnapshot()
      if (!capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
        return WifiSignalSnapshot()
      }
      val info = extractWifiInfo(capabilities) ?: readLegacyWifiInfo()
      val linkProperties = cm.getLinkProperties(activeNetwork)
      snapshotFromWifiInfo(info, linkProperties)
    } catch (_: SecurityException) {
      WifiSignalSnapshot()
    }
  }

  fun observe(pollIntervalMs: Long = DEFAULT_POLL_INTERVAL_MS): Flow<WifiSignalSnapshot> =
    callbackFlow {
      trySend(readCurrent())

      val cm = connectivityManager
      val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
          trySend(readCurrent())
        }

        override fun onCapabilitiesChanged(
          network: Network,
          networkCapabilities: NetworkCapabilities,
        ) {
          if (networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            val info = extractWifiInfo(networkCapabilities) ?: readLegacyWifiInfo()
            val linkProperties = safeLinkProperties(cm, network)
            trySend(snapshotFromWifiInfo(info, linkProperties))
          } else {
            trySend(WifiSignalSnapshot())
          }
        }

        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
          val capabilities = safeCapabilities(cm, network) ?: return
          if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            val info = extractWifiInfo(capabilities) ?: readLegacyWifiInfo()
            trySend(snapshotFromWifiInfo(info, linkProperties))
          }
        }

        override fun onLost(network: Network) {
          trySend(readCurrent())
        }
      }

      val registered = if (cm != null) {
        try {
          val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()
          cm.registerNetworkCallback(request, callback)
          true
        } catch (_: SecurityException) {
          false
        }
      } else {
        false
      }

      val pollJob = launch {
        while (isActive) {
          delay(pollIntervalMs)
          trySend(readCurrent())
        }
      }

      awaitClose {
        pollJob.cancel()
        if (registered && cm != null) {
          try {
            cm.unregisterNetworkCallback(callback)
          } catch (_: IllegalArgumentException) {
            // Callback already unregistered.
          }
        }
      }
    }.distinctUntilChanged()

  private fun safeLinkProperties(cm: ConnectivityManager?, network: Network): LinkProperties? {
    return try {
      cm?.getLinkProperties(network)
    } catch (_: SecurityException) {
      null
    }
  }

  private fun safeCapabilities(cm: ConnectivityManager?, network: Network): NetworkCapabilities? {
    return try {
      cm?.getNetworkCapabilities(network)
    } catch (_: SecurityException) {
      null
    }
  }

  private fun extractWifiInfo(capabilities: NetworkCapabilities): WifiInfo? {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      capabilities.transportInfo as? WifiInfo
    } else {
      null
    }
  }

  @Suppress("DEPRECATION")
  private fun readLegacyWifiInfo(): WifiInfo? {
    return try {
      wifiManager?.connectionInfo
    } catch (_: SecurityException) {
      null
    }
  }

  private fun snapshotFromWifiInfo(
    info: WifiInfo?,
    linkProperties: LinkProperties?,
  ): WifiSignalSnapshot {
    if (info == null) return WifiSignalSnapshot()
    val localIp = linkProperties
      ?.linkAddresses
      ?.mapNotNull { it.address }
      ?.let(LinkAddressExtractor::pickPreferredIp)

    val routes = linkProperties?.routes.orEmpty()
    val defaultGateways = routes.filter { it.isDefaultRoute }.mapNotNull { it.gateway }
    val fallbackGateways = routes.filterNot { it.isDefaultRoute }.mapNotNull { it.gateway }
    val gateway = LinkAddressExtractor.pickPreferredGateway(defaultGateways, fallbackGateways)

    val rawSsid = try {
      FhNetworkFilter.normalizeSsid(info.ssid)
        ?: readLegacyWifiInfo()?.ssid?.let(FhNetworkFilter::normalizeSsid)
    } catch (_: SecurityException) {
      null
    }

    return WifiTelemetryCalculator.fromRawMetrics(
      rssiDbm = info.rssi,
      frequencyMhz = info.frequency,
      linkSpeedMbps = info.linkSpeed,
      ssid = rawSsid,
      localIpAddress = localIp,
      gatewayAddress = gateway,
    )
  }

  private companion object {
    const val DEFAULT_POLL_INTERVAL_MS = 3_000L
  }
}
