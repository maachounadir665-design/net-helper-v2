package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Router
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.domain.SignalQuality
import com.example.domain.WifiSignalSnapshot
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.MonoValueStyle
import com.example.ui.theme.NetHelperTheme

private enum class ConnectionInfoBodyState {
  PERMISSION_LOCKED,
  OFFLINE,
  CONNECTED,
}

@Composable
fun CurrentConnectionInfoCard(
  snapshot: WifiSignalSnapshot,
  hasPermission: Boolean,
  ipCopiedJustNow: Boolean,
  gatewayCopiedJustNow: Boolean,
  onCopyIp: (String) -> Unit,
  onCopyGateway: (String) -> Unit,
  onRequestPermission: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val telemetry = NetHelperTheme.telemetry
  val colorScheme = MaterialTheme.colorScheme

  val bodyState = when {
    !hasPermission -> ConnectionInfoBodyState.PERMISSION_LOCKED
    snapshot.isConnected -> ConnectionInfoBodyState.CONNECTED
    else -> ConnectionInfoBodyState.OFFLINE
  }

  val statusColor by animateColorAsState(
    targetValue = when {
      !hasPermission -> telemetry.warning
      snapshot.quality == SignalQuality.STRONG -> telemetry.success
      snapshot.quality == SignalQuality.MEDIUM -> telemetry.warning
      snapshot.quality == SignalQuality.WEAK -> telemetry.danger
      else -> telemetry.inkMuted
    },
    animationSpec = tween(durationMillis = 200),
    label = "conn_info_status_color",
  )
  val statusBg by animateColorAsState(
    targetValue = when {
      !hasPermission -> telemetry.warningContainer
      snapshot.quality == SignalQuality.STRONG -> telemetry.successContainer
      snapshot.quality == SignalQuality.MEDIUM -> telemetry.warningContainer
      snapshot.quality == SignalQuality.WEAK -> telemetry.dangerContainer
      else -> telemetry.recessedSurface
    },
    animationSpec = tween(durationMillis = 200),
    label = "conn_info_status_bg",
  )

  val qualityLabel = stringResource(
    when (snapshot.quality) {
      SignalQuality.STRONG -> R.string.signal_quality_strong
      SignalQuality.MEDIUM -> R.string.signal_quality_medium
      SignalQuality.WEAK -> R.string.signal_quality_weak
      SignalQuality.UNAVAILABLE -> R.string.signal_quality_offline
    },
  )
  val unavailable = stringResource(R.string.metric_unavailable)
  val bandValue = when (snapshot.band) {
    FrequencyBand.BAND_2_4_GHZ -> "2.4 GHz"
    FrequencyBand.BAND_5_GHZ -> "5 GHz"
    FrequencyBand.BAND_6_GHZ -> "6 GHz"
    FrequencyBand.UNKNOWN -> unavailable
  }
  val speedValue = snapshot.linkSpeedMbps?.let { "$it Mbps" } ?: unavailable

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("current_connection_card"),
    shape = MaterialTheme.shapes.large,
    color = telemetry.glassSurface,
    border = smokedGlassBorder(),
    shadowElevation = telemetry.cardElevation,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Card Header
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
              .background(if (hasPermission) colorScheme.primaryContainer else telemetry.warningContainer)
              .border(
                width = 1.dp,
                color = (if (hasPermission) colorScheme.primary else telemetry.warning).copy(alpha = 0.4f),
                shape = MaterialTheme.shapes.small,
              ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (hasPermission) Icons.Rounded.Lan else Icons.Rounded.Lock,
              contentDescription = null,
              tint = if (hasPermission) colorScheme.primary else telemetry.warning,
              modifier = Modifier.size(19.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.connection_info_title),
              style = MaterialTheme.typography.titleMedium,
              color = colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = stringResource(R.string.connection_info_subtitle),
              style = MaterialTheme.typography.bodyMedium,
              color = colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (!hasPermission) {
          Surface(
            shape = CircleShape,
            color = telemetry.warning.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, telemetry.warning.copy(alpha = 0.48f)),
            modifier = Modifier.padding(start = 8.dp),
          ) {
            Text(
              text = stringResource(R.string.telemetry_locked_pill),
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = telemetry.onWarningContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
      }

      AnimatedContent(
        targetState = bodyState,
        transitionSpec = {
          fadeIn(tween(200, easing = EaseOutCubic)) togetherWith
            fadeOut(tween(130, easing = FastOutSlowInEasing))
        },
        label = "connection_info_body",
      ) { state ->
        when (state) {
          ConnectionInfoBodyState.PERMISSION_LOCKED -> {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(telemetry.warningContainer.copy(alpha = if (telemetry.isDark) 0.50f else 0.90f))
                .border(1.dp, telemetry.warning.copy(alpha = 0.48f), MaterialTheme.shapes.medium)
                .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)
                .testTag("connection_info_permission_locked"),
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
                text = stringResource(R.string.connection_info_permission_locked),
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
                  .testTag("connection_grant_permission_button"),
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
          }

          ConnectionInfoBodyState.OFFLINE -> {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(telemetry.recessedSurface)
                .border(1.dp, telemetry.borderSubtle, MaterialTheme.shapes.medium)
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .testTag("connection_info_offline"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = null,
                tint = telemetry.inkMuted,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = stringResource(R.string.connection_info_offline),
                style = MaterialTheme.typography.bodyMedium,
                color = telemetry.inkMuted,
              )
            }
          }

          ConnectionInfoBodyState.CONNECTED -> {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Connected SSID & live signal summary
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(telemetry.recessedSurface)
                .border(1.dp, telemetry.borderSubtle, MaterialTheme.shapes.medium)
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Wifi,
                  contentDescription = null,
                  tint = statusColor,
                  modifier = Modifier.size(17.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = stringResource(R.string.connection_ssid_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = telemetry.inkMuted,
                  )
                  val ssidDir = if (snapshot.ssid != null) {
                    LayoutDirection.Ltr
                  } else {
                    LocalLayoutDirection.current
                  }
                  CompositionLocalProvider(LocalLayoutDirection provides ssidDir) {
                    Text(
                      text = snapshot.ssid ?: stringResource(R.string.connection_ssid_hidden),
                      style = if (snapshot.ssid != null) {
                        MonoValueStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold)
                      } else {
                        MaterialTheme.typography.bodyMedium
                      },
                      color = if (snapshot.ssid != null) colorScheme.onSurface else telemetry.inkMuted,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.testTag("connection_ssid_value"),
                    )
                  }
                }
              }

              snapshot.rssiDbm?.let { rssi ->
                Surface(
                  shape = RoundedCornerShape(7.dp),
                  color = statusBg,
                  border = BorderStroke(1.dp, statusColor.copy(alpha = 0.38f)),
                  modifier = Modifier.padding(start = 8.dp),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    Box(
                      modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(statusColor),
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                      Text(
                        text = "$rssi dBm",
                        style = MonoCaptionStyle.copy(fontWeight = FontWeight.Bold),
                        color = statusColor,
                      )
                    }
                    Text(
                      text = "· $qualityLabel",
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                      color = statusColor,
                    )
                  }
                }
              }
            }

            // Local IP Address (monospace + one-tap copy)
            CopyableEndpointRow(
              icon = Icons.Rounded.Devices,
              label = stringResource(R.string.connection_local_ip_label),
              value = snapshot.localIpAddress,
              unavailableText = unavailable,
              isCopied = ipCopiedJustNow,
              copyCd = stringResource(R.string.connection_copy_ip_cd),
              valueTag = "connection_ip_value",
              copyTag = "copy_local_ip_button",
              onCopy = onCopyIp,
            )

            // Default Gateway Address (monospace + one-tap copy)
            CopyableEndpointRow(
              icon = Icons.Rounded.Router,
              label = stringResource(R.string.connection_gateway_label),
              value = snapshot.gatewayAddress,
              unavailableText = unavailable,
              isCopied = gatewayCopiedJustNow,
              copyCd = stringResource(R.string.connection_copy_gateway_cd),
              valueTag = "connection_gateway_value",
              copyTag = "copy_gateway_button",
              onCopy = onCopyGateway,
            )

            // Compact Band & Link Speed strip
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                CompactStatCell(
                  label = stringResource(R.string.signal_band_label),
                  value = snapshot.frequencyMhz?.let { "$bandValue · $it MHz" } ?: bandValue,
                  modifier = Modifier.weight(1f),
                )
                CompactStatCell(
                  label = stringResource(R.string.signal_speed_label),
                  value = speedValue,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CopyableEndpointRow(
  icon: ImageVector,
  label: String,
  value: String?,
  unavailableText: String,
  isCopied: Boolean,
  copyCd: String,
  valueTag: String,
  copyTag: String,
  onCopy: (String) -> Unit,
) {
  val telemetry = NetHelperTheme.telemetry
  val colorScheme = MaterialTheme.colorScheme
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed) 0.92f else 1f,
    animationSpec = tween(durationMillis = 100),
    label = "endpoint_copy_scale",
  )
  val borderColor by animateColorAsState(
    targetValue = if (isCopied) telemetry.success.copy(alpha = 0.55f) else telemetry.borderSubtle,
    animationSpec = tween(durationMillis = 170),
    label = "endpoint_row_border",
  )
  val copyTint by animateColorAsState(
    targetValue = if (isCopied) telemetry.success else colorScheme.primary,
    animationSpec = tween(durationMillis = 170),
    label = "endpoint_copy_tint",
  )

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 52.dp)
      .clip(MaterialTheme.shapes.medium)
      .background(telemetry.recessedSurface)
      .border(1.dp, borderColor, MaterialTheme.shapes.medium)
      .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(9.dp),
      modifier = Modifier.weight(1f),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = colorScheme.primary,
        modifier = Modifier.size(17.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = telemetry.inkMuted,
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          Text(
            text = value ?: unavailableText,
            style = MonoValueStyle.copy(
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold,
            ),
            color = if (value != null) colorScheme.onSurface else telemetry.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag(valueTag),
          )
        }
      }
    }

    if (value != null) {
      IconButton(
        onClick = { onCopy(value) },
        interactionSource = interactionSource,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .graphicsLayer {
            scaleX = scale
            scaleY = scale
          }
          .testTag(copyTag),
      ) {
        AnimatedContent(
          targetState = isCopied,
          transitionSpec = {
            (scaleIn(tween(180, easing = EaseOutCubic), initialScale = 0.55f) +
              fadeIn(tween(140))) togetherWith
              (scaleOut(tween(110), targetScale = 0.55f) + fadeOut(tween(90)))
          },
          label = "endpoint_copy_icon",
        ) { copied ->
          Icon(
            imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
            contentDescription = copyCd,
            tint = copyTint,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun CompactStatCell(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  val telemetry = NetHelperTheme.telemetry
  Column(
    modifier = modifier
      .clip(MaterialTheme.shapes.small)
      .background(telemetry.recessedSurface)
      .border(1.dp, telemetry.borderSubtle, MaterialTheme.shapes.small)
      .padding(horizontal = 11.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = telemetry.inkMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
      Text(
        text = value,
        style = MonoCaptionStyle.copy(
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
        ),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
