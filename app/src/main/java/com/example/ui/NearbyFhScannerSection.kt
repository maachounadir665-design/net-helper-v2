package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.FrequencyBand
import com.example.domain.NearbyFhNetwork
import com.example.domain.SignalQuality
import com.example.domain.SsidConverter.ConversionResult
import com.example.domain.WifiTelemetryCalculator
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.MonoValueStyle
import com.example.ui.theme.NetHelperTheme
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
fun ScannerSectionCard(
  scanState: WifiScanUiState,
  hasScanPermission: Boolean,
  isRadarExpanded: Boolean,
  selectedSsid: String?,
  instantResult: ConversionResult,
  resultHighlightTick: Int,
  copiedJustNow: Boolean,
  onScanClick: () -> Unit,
  onToggleRadarExpanded: () -> Unit,
  onSelectNetwork: (String) -> Unit,
  onCopyOutput: (String) -> Unit,
  onRequestPermission: () -> Unit,
  onOpenWifiSettings: () -> Unit,
  onOpenLocationSettings: () -> Unit,
  suppressHardwareNotice: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val telemetry = NetHelperTheme.telemetry
  val colorScheme = MaterialTheme.colorScheme
  val isScanning = scanState is WifiScanUiState.Scanning
  val activeSelection = selectedSsid.orEmpty()

  val scanInteraction = remember { MutableInteractionSource() }
  val scanPressed by scanInteraction.collectIsPressedAsState()
  val scanScale by animateFloatAsState(
    targetValue = if (scanPressed && !isScanning) 0.97f else 1f,
    animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
    label = "scan_primary_button_scale",
  )

  val radarAngle = if (isScanning) {
    val spinTransition = rememberInfiniteTransition(label = "scanner_header_spin")
    val animated by spinTransition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 1_100, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "scanner_header_spin_angle",
    )
    animated
  } else {
    0f
  }

  val showDetailsBelowRadar = when (scanState) {
    WifiScanUiState.Idle -> false
    is WifiScanUiState.Scanning -> !isRadarExpanded || scanState.previousNetworks.isNotEmpty()
    is WifiScanUiState.PermissionRequired,
    WifiScanUiState.WifiDisabled,
    WifiScanUiState.LocationDisabled,
    -> !suppressHardwareNotice
    is WifiScanUiState.Empty,
    is WifiScanUiState.Results,
    -> true
  }

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("scanner_section_card"),
    shape = MaterialTheme.shapes.large,
    color = telemetry.glassSurface,
    border = smokedGlassBorder(),
    shadowElevation = telemetry.cardElevation,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Dedicated Section 1 header with animated radar emblem and restore toggle
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(MaterialTheme.shapes.small)
              .background(colorScheme.primaryContainer)
              .border(1.dp, colorScheme.primary.copy(alpha = 0.35f), MaterialTheme.shapes.small),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Radar,
              contentDescription = null,
              tint = colorScheme.primary,
              modifier = Modifier
                .size(20.dp)
                .graphicsLayer { rotationZ = radarAngle },
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = stringResource(R.string.scanner_section_title),
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
              )
              if (scanState is WifiScanUiState.Results) {
                Surface(
                  shape = CircleShape,
                  color = colorScheme.primary.copy(alpha = 0.15f),
                ) {
                  Text(
                    text = scanState.networks.size.toString(),
                    style = MonoCaptionStyle.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
            }
            Text(
              text = stringResource(R.string.scanner_section_subtitle),
              style = MaterialTheme.typography.bodyMedium,
              color = colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        AnimatedVisibility(
          visible = !isRadarExpanded,
          enter = fadeIn(tween(160)),
          exit = fadeOut(tween(110)),
        ) {
          Surface(
            onClick = onToggleRadarExpanded,
            shape = CircleShape,
            color = telemetry.recessedSurface,
            border = BorderStroke(1.dp, telemetry.borderSubtle),
            modifier = Modifier
              .padding(start = 8.dp)
              .heightIn(min = 40.dp)
              .testTag("radar_expand_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = stringResource(R.string.radar_show),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colorScheme.onSurfaceVariant,
              )
              Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(R.string.radar_show_cd),
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }

      // Collapsible rotating circular radar display (000..350 ticks + pulsing fh_ blips)
      CollapsibleRadarPanel(
        visible = isRadarExpanded,
        scanState = scanState,
        hasScanPermission = hasScanPermission,
        activeInput = activeSelection,
        onSelectNetwork = onSelectNetwork,
        onMinimize = onToggleRadarExpanded,
      )

      // Primary Scan fh_ action CTA
      Button(
        onClick = onScanClick,
        enabled = !isScanning,
        interactionSource = scanInteraction,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .graphicsLayer {
            scaleX = scanScale
            scaleY = scanScale
          }
          .testTag("scan_fh_button"),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = colorScheme.primary,
          contentColor = colorScheme.onPrimary,
          disabledContainerColor = colorScheme.primaryContainer,
          disabledContentColor = colorScheme.onPrimaryContainer,
        ),
        elevation = ButtonDefaults.buttonElevation(
          defaultElevation = 0.dp,
          pressedElevation = 0.dp,
        ),
      ) {
        AnimatedContent(
          targetState = isScanning,
          transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
          label = "scan_button_icon",
        ) { scanning ->
          if (scanning) {
            CircularProgressIndicator(
              modifier = Modifier.size(17.dp),
              strokeWidth = 2.dp,
              color = colorScheme.primary,
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.Radar,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
          }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(
            if (isScanning) R.string.scanner_button_scanning else R.string.scanner_button_scan,
          ),
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
      }

      // Contextual status notices and strictly filtered fh_ results list
      AnimatedVisibility(
        visible = showDetailsBelowRadar,
        enter = expandVertically(tween(210, easing = EaseOutCubic)) +
          fadeIn(tween(180, easing = EaseOutCubic)),
        exit = shrinkVertically(tween(170, easing = FastOutSlowInEasing)) +
          fadeOut(tween(120)),
      ) {
        AnimatedContent(
          targetState = scanState,
          transitionSpec = {
            fadeIn(tween(180, easing = EaseOutCubic)) togetherWith
              fadeOut(tween(120, easing = FastOutSlowInEasing))
          },
          label = "scan_state_content",
        ) { state ->
          when (state) {
            WifiScanUiState.Idle -> Unit

            is WifiScanUiState.Scanning -> {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!isRadarExpanded) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(10.dp))
                      .background(telemetry.recessedSurface)
                      .border(1.dp, colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                      .padding(horizontal = 12.dp, vertical = 10.dp)
                      .testTag("scan_status_scanning"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(14.dp),
                      strokeWidth = 2.dp,
                      color = colorScheme.primary,
                    )
                    Text(
                      text = stringResource(R.string.scanner_state_scanning),
                      style = MaterialTheme.typography.bodyMedium,
                      color = colorScheme.onSurfaceVariant,
                    )
                  }
                }
                if (state.previousNetworks.isNotEmpty()) {
                  SortedFhNetworkList(
                    networks = state.previousNetworks,
                    activeSelection = activeSelection,
                    onSelectNetwork = onSelectNetwork,
                  )
                }
              }
            }

            is WifiScanUiState.Empty -> {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(telemetry.recessedSurface)
                    .border(1.dp, telemetry.borderSubtle, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("scan_status_empty"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.WifiFind,
                    contentDescription = null,
                    tint = telemetry.inkMuted,
                    modifier = Modifier.size(17.dp),
                  )
                  Text(
                    text = stringResource(R.string.scanner_state_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = telemetry.inkMuted,
                  )
                }
                if (state.isRateLimited) {
                  RateLimitNoticeRow()
                }
              }
            }

            is WifiScanUiState.PermissionRequired -> {
              val messageRes = if (state.needsPreciseLocation) {
                R.string.scanner_state_precise_location
              } else {
                R.string.scanner_state_permission
              }
              ScannerNoticeRow(
                icon = Icons.Rounded.LocationOff,
                message = stringResource(messageRes),
                actionLabel = stringResource(R.string.scanner_action_allow),
                onAction = onRequestPermission,
                actionTag = "scan_allow_permission_button",
                modifier = Modifier.testTag("scan_status_permission"),
              )
            }

            WifiScanUiState.WifiDisabled -> {
              ScannerNoticeRow(
                icon = Icons.Rounded.WifiOff,
                message = stringResource(R.string.scanner_state_wifi_off),
                actionLabel = stringResource(R.string.scanner_action_settings),
                onAction = onOpenWifiSettings,
                actionTag = "scan_open_wifi_settings_button",
                modifier = Modifier.testTag("scan_status_wifi_off"),
              )
            }

            WifiScanUiState.LocationDisabled -> {
              ScannerNoticeRow(
                icon = Icons.Rounded.LocationOff,
                message = stringResource(R.string.scanner_state_location_off),
                actionLabel = stringResource(R.string.scanner_action_settings),
                onAction = onOpenLocationSettings,
                actionTag = "scan_open_location_settings_button",
                modifier = Modifier.testTag("scan_status_location_off"),
              )
            }

            is WifiScanUiState.Results -> {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("scan_results_list"),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                if (state.isRateLimited) {
                  RateLimitNoticeRow()
                }
                if (state.networks.size > 1) {
                  Text(
                    text = stringResource(R.string.scanner_sorted_by_signal_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = telemetry.inkMuted,
                    modifier = Modifier.padding(horizontal = 2.dp),
                  )
                }
                SortedFhNetworkList(
                  networks = state.networks,
                  activeSelection = activeSelection,
                  onSelectNetwork = onSelectNetwork,
                )
              }
            }
          }
        }
      }

      // Dedicated instant conversion output box right inside the Scanner card
      ConverterResultBox(
        result = instantResult,
        highlightTick = resultHighlightTick,
        copiedJustNow = copiedJustNow,
        onCopyOutput = onCopyOutput,
        titleOverride = stringResource(R.string.scanner_instant_result_title),
        emptyHintOverride = stringResource(R.string.scanner_instant_result_hint),
        sourceChipLabel = selectedSsid?.let { "$it → wlan" },
        outputTag = "scan_result_output",
        copyButtonTag = "scan_copy_button",
      )
    }
  }
}

@Composable
private fun RateLimitNoticeRow() {
  val telemetry = NetHelperTheme.telemetry
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(9.dp))
      .background(telemetry.warningContainer.copy(alpha = if (telemetry.isDark) 0.42f else 0.88f))
      .border(1.dp, telemetry.warning.copy(alpha = 0.36f), RoundedCornerShape(9.dp))
      .padding(horizontal = 10.dp, vertical = 7.dp)
      .testTag("scan_rate_limit_notice"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = Icons.Rounded.Schedule,
      contentDescription = null,
      tint = telemetry.warning,
      modifier = Modifier.size(15.dp),
    )
    Text(
      text = stringResource(R.string.scanner_rate_limited_notice),
      style = MaterialTheme.typography.labelSmall,
      color = telemetry.onWarningContainer,
    )
  }
}

@Composable
private fun SortedFhNetworkList(
  networks: List<NearbyFhNetwork>,
  activeSelection: String,
  onSelectNetwork: (String) -> Unit,
) {
  val sorted = remember(networks) {
    networks.sortedWith(
      compareByDescending<NearbyFhNetwork> { it.rssiDbm }
        .thenBy { it.ssid.lowercase(Locale.ROOT) },
    )
  }
  val trimmedSelection = activeSelection.trim()
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    sorted.forEachIndexed { index, network ->
      key(network.ssid.lowercase(Locale.ROOT)) {
        NearbyFhNetworkRow(
          network = network,
          isNearest = index == 0,
          isSelected = trimmedSelection.equals(network.ssid, ignoreCase = true),
          onClick = { onSelectNetwork(network.ssid) },
          modifier = Modifier.animateVerticalReorder(),
        )
      }
    }
  }
}

private fun Modifier.animateVerticalReorder(): Modifier = composed {
  val scope = rememberCoroutineScope()
  var lastParentY by remember { mutableFloatStateOf(Float.NaN) }
  val translationYAnim = remember { Animatable(0f) }

  this
    .onPlaced { coordinates ->
      val currentY = coordinates.positionInParent().y
      if (!lastParentY.isNaN()) {
        val delta = lastParentY - currentY
        if (abs(delta) > 0.5f) {
          scope.launch {
            translationYAnim.snapTo(translationYAnim.value + delta)
            translationYAnim.animateTo(
              targetValue = 0f,
              animationSpec = tween(durationMillis = 210, easing = EaseOutCubic),
            )
          }
        }
      }
      lastParentY = currentY
    }
    .graphicsLayer {
      translationY = translationYAnim.value
    }
}

@Composable
private fun NearbyFhNetworkRow(
  network: NearbyFhNetwork,
  isNearest: Boolean,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val telemetry = NetHelperTheme.telemetry
  val colorScheme = MaterialTheme.colorScheme
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.985f else 1f,
    animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
    label = "fh_row_scale",
  )
  val animatedRssi by animateIntAsState(
    targetValue = network.rssiDbm,
    animationSpec = tween(durationMillis = 200, easing = EaseOutCubic),
    label = "fh_row_rssi",
  )

  val signalColor = when (network.quality) {
    SignalQuality.STRONG -> telemetry.success
    SignalQuality.MEDIUM -> telemetry.warning
    SignalQuality.WEAK -> telemetry.danger
    SignalQuality.UNAVAILABLE -> telemetry.inkMuted
  }
  val signalBg = when (network.quality) {
    SignalQuality.STRONG -> telemetry.successContainer
    SignalQuality.MEDIUM -> telemetry.warningContainer
    SignalQuality.WEAK -> telemetry.dangerContainer
    SignalQuality.UNAVAILABLE -> colorScheme.surface
  }
  val bandTag = when (WifiTelemetryCalculator.frequencyToBand(network.frequencyMhz)) {
    FrequencyBand.BAND_2_4_GHZ -> "2.4 GHz"
    FrequencyBand.BAND_5_GHZ -> "5 GHz"
    FrequencyBand.BAND_6_GHZ -> "6 GHz"
    FrequencyBand.UNKNOWN -> null
  }

  val rowBg by animateColorAsState(
    targetValue = when {
      isSelected -> colorScheme.primaryContainer.copy(alpha = if (telemetry.isDark) 0.54f else 0.74f)
      isNearest -> signalBg.copy(alpha = if (telemetry.isDark) 0.34f else 0.62f)
      else -> telemetry.recessedSurface
    },
    animationSpec = tween(durationMillis = 200),
    label = "fh_row_bg",
  )
  val rowBorder by animateColorAsState(
    targetValue = when {
      isSelected || isPressed -> colorScheme.primary.copy(alpha = 0.65f)
      isNearest -> signalColor.copy(alpha = 0.45f)
      else -> telemetry.borderSubtle
    },
    animationSpec = tween(durationMillis = 200),
    label = "fh_row_border",
  )

  Row(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 48.dp)
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .clip(RoundedCornerShape(16.dp))
      .background(rowBg)
      .border(1.dp, rowBorder, RoundedCornerShape(16.dp))
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = onClick,
      )
      .padding(horizontal = 13.dp, vertical = 10.dp)
      .testTag("scanned_network_${network.ssid}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier.weight(1f),
      ) {
        Text(
          text = network.ssid,
          style = MonoValueStyle.copy(
            fontSize = 14.sp,
            fontWeight = if (isSelected || isNearest) FontWeight.Bold else FontWeight.SemiBold,
          ),
          color = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false),
        )
        if (bandTag != null) {
          Surface(
            shape = CircleShape,
            color = colorScheme.primaryContainer.copy(alpha = 0.72f),
          ) {
            Text(
              text = bandTag,
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              color = colorScheme.onPrimaryContainer,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
        }
        if (isNearest) {
          Surface(
            shape = CircleShape,
            color = signalColor.copy(alpha = if (telemetry.isDark) 0.18f else 0.12f),
            border = BorderStroke(1.dp, signalColor.copy(alpha = 0.38f)),
            modifier = Modifier.testTag("nearest_network_badge"),
          ) {
            Text(
              text = stringResource(R.string.scanner_nearest_badge),
              style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
              ),
              color = signalColor,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
            )
          }
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier.padding(start = 8.dp),
      ) {
        SignalStrengthMiniBars(
          rssiDbm = network.rssiDbm,
          activeColor = signalColor,
          inactiveColor = telemetry.border.copy(alpha = 0.55f),
        )
        Text(
          text = "$animatedRssi dBm",
          style = MonoCaptionStyle.copy(
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
          ),
          color = signalColor,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun SignalStrengthMiniBars(
  rssiDbm: Int,
  activeColor: Color,
  inactiveColor: Color,
) {
  val litBars = when {
    rssiDbm >= -55 -> 4
    rssiDbm >= -67 -> 3
    rssiDbm >= -76 -> 2
    else -> 1
  }
  val heights = listOf(6.dp, 9.dp, 12.dp, 15.dp)
  Row(
    verticalAlignment = Alignment.Bottom,
    horizontalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    heights.forEachIndexed { index, barHeight ->
      Box(
        modifier = Modifier
          .width(3.dp)
          .height(barHeight)
          .clip(RoundedCornerShape(1.5.dp))
          .background(if (index < litBars) activeColor else inactiveColor),
      )
    }
  }
}

@Composable
private fun ScannerNoticeRow(
  icon: ImageVector,
  message: String,
  actionLabel: String,
  onAction: () -> Unit,
  actionTag: String,
  modifier: Modifier = Modifier,
) {
  val telemetry = NetHelperTheme.telemetry
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.96f else 1f,
    animationSpec = tween(durationMillis = 100),
    label = "scanner_notice_btn_scale",
  )

  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(telemetry.warningContainer.copy(alpha = if (telemetry.isDark) 0.55f else 0.92f))
      .border(1.dp, telemetry.warning.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
      .padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = telemetry.warning,
      modifier = Modifier.size(17.dp),
    )
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = telemetry.onWarningContainer,
      modifier = Modifier.weight(1f),
    )
    Surface(
      onClick = onAction,
      interactionSource = interactionSource,
      shape = RoundedCornerShape(8.dp),
      color = telemetry.warning.copy(alpha = 0.16f),
      border = BorderStroke(1.dp, telemetry.warning.copy(alpha = 0.45f)),
      modifier = Modifier
        .heightIn(min = 38.dp)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .testTag(actionTag),
    ) {
      Box(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = actionLabel,
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          color = telemetry.onWarningContainer,
        )
      }
    }
  }
}
