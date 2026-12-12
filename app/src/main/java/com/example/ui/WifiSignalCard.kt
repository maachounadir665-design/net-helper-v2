package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.FrequencyBand
import com.example.domain.SignalQuality
import com.example.domain.WifiSignalSnapshot
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.MonoValueStyle
import com.example.ui.theme.NetHelperTheme

@Composable
fun WifiSignalCard(
  snapshot: WifiSignalSnapshot,
  hasPermission: Boolean,
  onRefresh: () -> Unit,
  onRequestPermission: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val telemetry = NetHelperTheme.telemetry
  val colorScheme = MaterialTheme.colorScheme
  var refreshTick by remember { mutableIntStateOf(0) }

  val isTelemetryActive = hasPermission && snapshot.isConnected
  val effectiveQuality = if (hasPermission) snapshot.quality else SignalQuality.UNAVAILABLE
  val effectiveRssi = if (hasPermission) snapshot.rssiDbm else null
  val effectiveBand = if (hasPermission) snapshot.band else FrequencyBand.UNKNOWN
  val effectiveFreqMhz = if (hasPermission) snapshot.frequencyMhz else null
  val effectiveSpeedMbps = if (hasPermission) snapshot.linkSpeedMbps else null

  val refreshRotation by animateFloatAsState(
    targetValue = refreshTick * 360f,
    animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
    label = "wifi_refresh_rotation",
  )

  val targetStatusColor = when {
    !hasPermission -> telemetry.warning
    effectiveQuality == SignalQuality.STRONG -> telemetry.success
    effectiveQuality == SignalQuality.MEDIUM -> telemetry.warning
    effectiveQuality == SignalQuality.WEAK -> telemetry.danger
    else -> telemetry.inkMuted
  }
  val targetBadgeBg = when {
    !hasPermission -> telemetry.warningContainer
    effectiveQuality == SignalQuality.STRONG -> telemetry.successContainer
    effectiveQuality == SignalQuality.MEDIUM -> telemetry.warningContainer
    effectiveQuality == SignalQuality.WEAK -> telemetry.dangerContainer
    else -> telemetry.recessedSurface
  }

  val statusColor by animateColorAsState(
    targetValue = targetStatusColor,
    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
    label = "signal_status_color",
  )
  val badgeBg by animateColorAsState(
    targetValue = targetBadgeBg,
    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
    label = "signal_badge_bg",
  )
  val animatedFraction by animateFloatAsState(
    targetValue = if (isTelemetryActive) snapshot.signalPercent / 100f else 0f,
    animationSpec = spring(dampingRatio = 0.78f, stiffness = 260f),
    label = "signal_arc_fraction",
  )
  val arcColor by animateColorAsState(
    targetValue = when {
      !hasPermission -> telemetry.warning
      effectiveQuality == SignalQuality.STRONG -> colorScheme.primary
      effectiveQuality == SignalQuality.MEDIUM -> telemetry.warning
      effectiveQuality == SignalQuality.WEAK -> telemetry.danger
      else -> telemetry.inkMuted
    },
    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
    label = "signal_arc_color",
  )
  val animatedPercent by animateIntAsState(
    targetValue = if (isTelemetryActive) snapshot.signalPercent else 0,
    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
    label = "signal_percent_value",
  )

  val qualityLabel = when {
    !hasPermission -> stringResource(R.string.telemetry_awaiting_permission)
    effectiveQuality == SignalQuality.STRONG -> stringResource(R.string.signal_quality_strong)
    effectiveQuality == SignalQuality.MEDIUM -> stringResource(R.string.signal_quality_medium)
    effectiveQuality == SignalQuality.WEAK -> stringResource(R.string.signal_quality_weak)
    else -> stringResource(R.string.signal_quality_offline)
  }

  val bandLabel = when (effectiveBand) {
    FrequencyBand.BAND_2_4_GHZ -> "2.4 GHz"
    FrequencyBand.BAND_5_GHZ -> "5 GHz"
    FrequencyBand.BAND_6_GHZ -> "6 GHz"
    FrequencyBand.UNKNOWN -> stringResource(R.string.metric_unavailable)
  }

  val frequencySubLabel = effectiveFreqMhz?.let { "$it MHz" }
    ?: stringResource(R.string.signal_band_hint)

  val linkSpeedLabel = effectiveSpeedMbps?.let { "$it Mbps" }
    ?: stringResource(R.string.metric_unavailable)

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("wifi_signal_card"),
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
      // Header with Live / Locked status badge + Refresh action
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
              .background(badgeBg)
              .border(1.dp, statusColor.copy(alpha = 0.45f), MaterialTheme.shapes.small),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = when {
                !hasPermission -> Icons.Rounded.Lock
                isTelemetryActive -> Icons.Rounded.Wifi
                else -> Icons.Rounded.WifiOff
              },
              contentDescription = null,
              tint = statusColor,
              modifier = Modifier.size(19.dp),
            )
          }
          Column {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = stringResource(R.string.wifi_card_title),
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              val badgeTextRes = when {
                !hasPermission -> R.string.telemetry_locked_pill
                isTelemetryActive -> R.string.wifi_card_badge_live
                else -> R.string.signal_quality_offline
              }
              val headerBadgeBg = when {
                !hasPermission -> telemetry.warning.copy(alpha = 0.16f)
                isTelemetryActive -> telemetry.success.copy(alpha = 0.16f)
                else -> telemetry.recessedSurface
              }
              val headerBadgeBorder = when {
                !hasPermission -> telemetry.warning.copy(alpha = 0.48f)
                isTelemetryActive -> telemetry.success.copy(alpha = 0.42f)
                else -> telemetry.borderSubtle
              }
              val headerDotColor = when {
                !hasPermission -> telemetry.warning
                isTelemetryActive -> telemetry.success
                else -> telemetry.inkMuted
              }
              val headerTextColor = when {
                !hasPermission -> telemetry.onWarningContainer
                isTelemetryActive -> colorScheme.onSurface
                else -> telemetry.inkMuted
              }

              Surface(
                shape = CircleShape,
                color = headerBadgeBg,
                border = BorderStroke(1.dp, headerBadgeBorder),
                modifier = Modifier.testTag("wifi_signal_status_badge"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(6.dp)
                      .clip(CircleShape)
                      .background(headerDotColor),
                  )
                  Text(
                    text = stringResource(badgeTextRes),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = headerTextColor,
                  )
                }
              }
            }
            Text(
              text = stringResource(R.string.wifi_card_subtitle),
              style = MaterialTheme.typography.bodyMedium,
              color = colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        val refreshInteraction = remember { MutableInteractionSource() }
        val refreshPressed by refreshInteraction.collectIsPressedAsState()
        val refreshScale by animateFloatAsState(
          targetValue = if (refreshPressed) 0.94f else 1f,
          animationSpec = tween(durationMillis = 110),
          label = "wifi_refresh_scale",
        )

        IconButton(
          onClick = {
            refreshTick += 1
            onRefresh()
          },
          interactionSource = refreshInteraction,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
              scaleX = refreshScale
              scaleY = refreshScale
            }
            .testTag("wifi_refresh_button"),
        ) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(telemetry.recessedSurface)
              .border(1.dp, telemetry.borderSubtle, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = stringResource(R.string.wifi_refresh_cd),
              tint = colorScheme.primary,
              modifier = Modifier
                .size(18.dp)
                .graphicsLayer { rotationZ = refreshRotation },
            )
          }
        }
      }

      // Recessed Semi-Circular RSSI Telemetry Arc Meter
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(telemetry.recessedSurface)
          .border(1.dp, telemetry.borderSubtle, RoundedCornerShape(16.dp))
          .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
              text = if (isTelemetryActive) {
                "~$animatedPercent%"
              } else {
                stringResource(R.string.metric_unavailable)
              },
              style = MonoMetricStyle,
              color = if (isTelemetryActive) arcColor else telemetry.inkMuted,
              modifier = Modifier.testTag("wifi_percent_value"),
            )
          }

          Surface(
            shape = CircleShape,
            color = badgeBg,
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              if (!hasPermission) {
                Icon(
                  imageVector = Icons.Rounded.Lock,
                  contentDescription = null,
                  tint = statusColor,
                  modifier = Modifier.size(12.dp),
                )
              } else {
                Box(
                  modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(statusColor),
                )
              }
              Text(
                text = qualityLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = when {
                  !hasPermission -> telemetry.onWarningContainer
                  isTelemetryActive -> colorScheme.onSurface
                  else -> colorScheme.onSurfaceVariant
                },
              )
            }
          }
        }

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
          contentAlignment = Alignment.BottomCenter,
        ) {
          TelemetryArcGauge(
            fraction = animatedFraction,
            activeColor = arcColor,
            trackColor = if (telemetry.isDark) telemetry.switchThumb.copy(alpha = 0.55f) else telemetry.elevatedSurface,
          )
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 4.dp),
          ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
              Row(verticalAlignment = Alignment.Bottom) {
                Text(
                  text = effectiveRssi?.toString() ?: stringResource(R.string.metric_unavailable),
                  style = MaterialTheme.typography.displaySmall,
                  color = if (isTelemetryActive) colorScheme.onSurface else telemetry.inkMuted,
                  modifier = Modifier.testTag("wifi_rssi_value"),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = "dBm",
                  style = MonoValueStyle,
                  color = colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(bottom = 5.dp),
                )
              }
            }
            Text(
              text = stringResource(R.string.signal_rssi_label),
              style = MaterialTheme.typography.bodySmall,
              color = colorScheme.onSurfaceVariant,
            )
          }
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "-100 dBm",
              style = MonoCaptionStyle,
              color = telemetry.inkMuted,
            )
            Text(
              text = stringResource(R.string.signal_approx_label),
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
              color = telemetry.inkMuted,
            )
            Text(
              text = "-50 dBm",
              style = MonoCaptionStyle,
              color = telemetry.inkMuted,
            )
          }
        }
      }

      // Frequency Band & Link Speed Metric Tiles
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        TelemetryMetricTile(
          icon = Icons.Rounded.CellTower,
          label = stringResource(R.string.signal_band_label),
          value = bandLabel,
          caption = frequencySubLabel,
          valueColor = if (effectiveFreqMhz != null) colorScheme.primary else telemetry.inkMuted,
          modifier = Modifier
            .weight(1f)
            .testTag("wifi_band_tile"),
        )
        TelemetryMetricTile(
          icon = Icons.Rounded.Speed,
          label = stringResource(R.string.signal_speed_label),
          value = linkSpeedLabel,
          caption = stringResource(R.string.signal_speed_hint),
          valueColor = if (effectiveSpeedMbps != null) colorScheme.onSurface else telemetry.inkMuted,
          modifier = Modifier
            .weight(1f)
            .testTag("wifi_speed_tile"),
        )
      }

      // Compact threshold legend for quick diagnostic interpretation
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(MaterialTheme.shapes.small)
          .background(telemetry.recessedSurface)
          .border(1.dp, telemetry.borderSubtle, MaterialTheme.shapes.small)
          .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        SignalLegendItem(
          color = telemetry.success,
          label = stringResource(R.string.signal_quality_strong),
          range = "≥ -60",
        )
        SignalLegendItem(
          color = telemetry.warning,
          label = stringResource(R.string.signal_quality_medium),
          range = "-60..-75",
        )
        SignalLegendItem(
          color = telemetry.danger,
          label = stringResource(R.string.signal_quality_weak),
          range = "< -75",
        )
      }

      // Honest permission-aware status prompt / caption
      if (!hasPermission) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(telemetry.warningContainer.copy(alpha = if (telemetry.isDark) 0.50f else 0.90f))
            .border(1.dp, telemetry.warning.copy(alpha = 0.48f), MaterialTheme.shapes.medium)
            .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
            .testTag("wifi_permission_locked_notice"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = telemetry.warning,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = stringResource(R.string.wifi_status_permission_note),
            style = MaterialTheme.typography.bodyMedium,
            color = telemetry.onWarningContainer,
            modifier = Modifier.weight(1f),
          )
          Surface(
            onClick = onRequestPermission,
            shape = RoundedCornerShape(9.dp),
            color = telemetry.warning,
            modifier = Modifier
              .heightIn(min = 42.dp)
              .testTag("wifi_grant_permission_button"),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = stringResource(R.string.banner_action_grant_permission),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.onTertiary,
              )
            }
          }
        }
      } else {
        Text(
          text = stringResource(
            if (isTelemetryActive) R.string.wifi_status_live_note else R.string.wifi_status_offline_note,
          ),
          style = MaterialTheme.typography.bodyMedium,
          color = telemetry.inkMuted,
        )
      }
    }
  }
}

@Composable
private fun SignalLegendItem(
  color: Color,
  label: String,
  range: String,
) {
  val telemetry = NetHelperTheme.telemetry
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Box(
        modifier = Modifier
          .size(6.dp)
          .clip(CircleShape)
          .background(color),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
      Text(
        text = "$range dBm",
        style = MonoCaptionStyle,
        color = telemetry.inkMuted,
      )
    }
  }
}

@Composable
private fun TelemetryArcGauge(
  fraction: Float,
  activeColor: Color,
  trackColor: Color,
) {
  Canvas(
    modifier = Modifier
      .width(216.dp)
      .height(124.dp),
  ) {
    val strokePx = 12.dp.toPx()
    val halfStroke = strokePx / 2f
    val diameter = (size.width - strokePx).coerceAtLeast(1f)
    val arcSize = Size(diameter, diameter)
    val topLeft = Offset(x = halfStroke, y = halfStroke)
    val strokeStyle = Stroke(width = strokePx, cap = StrokeCap.Round)

    drawArc(
      color = trackColor,
      startAngle = 180f,
      sweepAngle = 180f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = strokeStyle,
    )
    val clampedSweep = 180f * fraction.coerceIn(0f, 1f)
    if (clampedSweep > 0.5f) {
      drawArc(
        color = activeColor,
        startAngle = 180f,
        sweepAngle = clampedSweep,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = strokeStyle,
      )
    }
  }
}

@Composable
private fun TelemetryMetricTile(
  icon: ImageVector,
  label: String,
  value: String,
  caption: String,
  valueColor: Color,
  modifier: Modifier = Modifier,
) {
  val telemetry = NetHelperTheme.telemetry
  val colorScheme = MaterialTheme.colorScheme

  Column(
    modifier = modifier
      .clip(MaterialTheme.shapes.medium)
      .background(telemetry.recessedSurface)
      .border(1.dp, telemetry.borderSubtle, MaterialTheme.shapes.medium)
      .padding(horizontal = 12.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = colorScheme.primary,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
      Text(
        text = value,
        style = MonoMetricStyle,
        color = valueColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Text(
      text = caption,
      style = MonoCaptionStyle,
      color = telemetry.inkMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
