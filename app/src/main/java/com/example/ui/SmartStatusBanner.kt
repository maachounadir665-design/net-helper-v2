package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.DeviceScanReadiness
import com.example.domain.SmartStatusAlert
import com.example.ui.theme.NetHelperTheme

private sealed interface BannerUiModel {
  data object PermissionGrantedActive : BannerUiModel
  data class Alert(val alert: SmartStatusAlert, val hasPermission: Boolean) : BannerUiModel
}

private enum class BannerTone {
  WARNING,
  NEUTRAL,
  GRANTED,
}

private data class BannerPresentation(
  val icon: ImageVector,
  val title: String,
  val subtitle: String,
  val statusPillLabel: String?,
  val statusPillIcon: ImageVector?,
  val actionLabel: String?,
  val actionTag: String?,
  val tone: BannerTone,
  val showLockedScopes: Boolean,
  val onAction: (() -> Unit)?,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartStatusBanner(
  alert: SmartStatusAlert?,
  readiness: DeviceScanReadiness,
  onEnableWifi: () -> Unit,
  onEnableLocation: () -> Unit,
  onGrantPermission: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val telemetry = NetHelperTheme.telemetry
  val colorScheme = MaterialTheme.colorScheme

  val model: BannerUiModel? = when {
    alert != null -> BannerUiModel.Alert(alert, hasPermission = readiness.hasScanPermission)
    readiness.hasScanPermission -> BannerUiModel.PermissionGrantedActive
    else -> null
  }

  AnimatedVisibility(
    visible = model != null,
    enter = expandVertically(tween(220, easing = EaseOutCubic)) +
      slideInVertically(tween(220, easing = EaseOutCubic)) { -it / 3 } +
      fadeIn(tween(190, easing = EaseOutCubic)),
    exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) +
      slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { -it / 3 } +
      fadeOut(tween(130, easing = FastOutSlowInEasing)),
    modifier = modifier.fillMaxWidth(),
  ) {
    AnimatedContent(
      targetState = model,
      transitionSpec = {
        fadeIn(tween(210, easing = EaseOutCubic)) togetherWith
          fadeOut(tween(120, easing = FastOutSlowInEasing))
      },
      label = "smart_status_banner_content",
    ) { current ->
      if (current == null) return@AnimatedContent

      val presentation = when (current) {
        BannerUiModel.PermissionGrantedActive -> BannerPresentation(
          icon = Icons.Rounded.VerifiedUser,
          title = stringResource(R.string.permission_active_title),
          subtitle = stringResource(R.string.permission_active_body),
          statusPillLabel = stringResource(R.string.permission_active_ready_pill),
          statusPillIcon = Icons.Rounded.CheckCircle,
          actionLabel = null,
          actionTag = null,
          tone = BannerTone.GRANTED,
          showLockedScopes = false,
          onAction = null,
        )

        is BannerUiModel.Alert -> when (val item = current.alert) {
          SmartStatusAlert.WifiDisabled -> BannerPresentation(
            icon = Icons.Rounded.WifiOff,
            title = stringResource(R.string.banner_wifi_off_title),
            subtitle = stringResource(R.string.banner_wifi_off_body),
            statusPillLabel = if (current.hasPermission) stringResource(R.string.permission_state_granted_pill) else null,
            statusPillIcon = if (current.hasPermission) Icons.Rounded.CheckCircle else null,
            actionLabel = stringResource(R.string.banner_action_enable_wifi),
            actionTag = "banner_action_enable_wifi",
            tone = BannerTone.WARNING,
            showLockedScopes = false,
            onAction = onEnableWifi,
          )

          SmartStatusAlert.LocationDisabled -> BannerPresentation(
            icon = Icons.Rounded.LocationOff,
            title = stringResource(R.string.banner_location_off_title),
            subtitle = stringResource(R.string.banner_location_off_body),
            statusPillLabel = if (current.hasPermission) stringResource(R.string.permission_state_granted_pill) else null,
            statusPillIcon = if (current.hasPermission) Icons.Rounded.CheckCircle else null,
            actionLabel = stringResource(R.string.banner_action_enable_location),
            actionTag = "banner_action_enable_location",
            tone = BannerTone.WARNING,
            showLockedScopes = false,
            onAction = onEnableLocation,
          )

          is SmartStatusAlert.PermissionMissing -> BannerPresentation(
            icon = Icons.Rounded.GppMaybe,
            title = stringResource(R.string.banner_permission_title),
            subtitle = stringResource(
              if (item.needsPreciseLocation) {
                R.string.scanner_state_precise_location
              } else {
                R.string.banner_permission_body
              },
            ),
            statusPillLabel = stringResource(R.string.permission_state_locked_pill),
            statusPillIcon = Icons.Rounded.Lock,
            actionLabel = stringResource(R.string.banner_action_grant_permission),
            actionTag = "banner_action_grant_permission",
            tone = BannerTone.WARNING,
            showLockedScopes = true,
            onAction = onGrantPermission,
          )

          SmartStatusAlert.OfflineDisconnected -> BannerPresentation(
            icon = Icons.Rounded.CloudOff,
            title = stringResource(R.string.banner_offline_title),
            subtitle = stringResource(R.string.banner_offline_body),
            statusPillLabel = if (current.hasPermission) stringResource(R.string.permission_state_granted_pill) else null,
            statusPillIcon = if (current.hasPermission) Icons.Rounded.CheckCircle else null,
            actionLabel = stringResource(R.string.banner_action_connect_wifi),
            actionTag = "banner_action_connect_wifi",
            tone = BannerTone.NEUTRAL,
            showLockedScopes = false,
            onAction = onEnableWifi,
          )
        }
      }

      val targetBgColor = when (presentation.tone) {
        BannerTone.WARNING -> telemetry.warningContainer.copy(alpha = if (telemetry.isDark) 0.62f else 0.94f)
        BannerTone.GRANTED -> telemetry.successContainer.copy(alpha = if (telemetry.isDark) 0.56f else 0.92f)
        BannerTone.NEUTRAL -> telemetry.glassSurface
      }
      val targetBorderColor = when (presentation.tone) {
        BannerTone.WARNING -> telemetry.warning.copy(alpha = 0.55f)
        BannerTone.GRANTED -> telemetry.success.copy(alpha = 0.52f)
        BannerTone.NEUTRAL -> telemetry.border
      }
      val bgColor by animateColorAsState(
        targetValue = targetBgColor,
        animationSpec = tween(durationMillis = 220),
        label = "banner_bg_color",
      )
      val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = 220),
        label = "banner_border_color",
      )

      val accentColor: Color = when (presentation.tone) {
        BannerTone.WARNING -> telemetry.warning
        BannerTone.GRANTED -> telemetry.success
        BannerTone.NEUTRAL -> colorScheme.primary
      }
      val titleColor = when (presentation.tone) {
        BannerTone.WARNING -> telemetry.onWarningContainer
        BannerTone.GRANTED -> telemetry.onSuccessContainer
        BannerTone.NEUTRAL -> colorScheme.onSurface
      }
      val subtitleColor = when (presentation.tone) {
        BannerTone.WARNING -> telemetry.onWarningContainer.copy(alpha = 0.90f)
        BannerTone.GRANTED -> telemetry.onSuccessContainer.copy(alpha = 0.88f)
        BannerTone.NEUTRAL -> colorScheme.onSurfaceVariant
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 12.dp)
          .clip(MaterialTheme.shapes.medium)
          .background(bgColor)
          .border(1.dp, borderColor, MaterialTheme.shapes.medium)
          .padding(
            start = 12.dp,
            end = if (presentation.actionLabel != null) 10.dp else 12.dp,
            top = 10.dp,
            bottom = 10.dp,
          )
          .testTag("smart_status_banner"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(RoundedCornerShape(9.dp))
              .background(accentColor.copy(alpha = 0.18f))
              .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = presentation.icon,
              contentDescription = null,
              tint = accentColor,
              modifier = Modifier.size(18.dp),
            )
          }

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = presentation.title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
              )
              if (presentation.statusPillLabel != null) {
                val pillToneColor = if (
                  presentation.tone == BannerTone.GRANTED ||
                  (presentation.tone != BannerTone.WARNING && current is BannerUiModel.Alert && current.hasPermission) ||
                  (presentation.tone == BannerTone.WARNING && current is BannerUiModel.Alert && current.hasPermission)
                ) {
                  telemetry.success
                } else {
                  telemetry.warning
                }
                val pillTextColor = if (pillToneColor == telemetry.success) {
                  telemetry.onSuccessContainer
                } else {
                  telemetry.onWarningContainer
                }
                Surface(
                  shape = CircleShape,
                  color = pillToneColor.copy(alpha = if (telemetry.isDark) 0.22f else 0.14f),
                  border = BorderStroke(1.dp, pillToneColor.copy(alpha = 0.50f)),
                  modifier = Modifier.testTag(
                    if (pillToneColor == telemetry.success) {
                      "permission_status_granted_pill"
                    } else {
                      "permission_status_locked_pill"
                    },
                  ),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    if (presentation.statusPillIcon != null) {
                      Icon(
                        imageVector = presentation.statusPillIcon,
                        contentDescription = null,
                        tint = pillToneColor,
                        modifier = Modifier.size(11.dp),
                      )
                    }
                    Text(
                      text = presentation.statusPillLabel,
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                      ),
                      color = pillTextColor,
                      maxLines = 1,
                    )
                  }
                }
              }
            }

            Text(
              text = presentation.subtitle,
              style = MaterialTheme.typography.bodyMedium,
              color = subtitleColor,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }

          if (presentation.actionLabel != null && presentation.onAction != null && presentation.actionTag != null) {
            val interactionSource = remember { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(
              targetValue = if (pressed) 0.96f else 1f,
              animationSpec = tween(durationMillis = 100),
              label = "banner_action_scale",
            )
            Surface(
              onClick = presentation.onAction,
              interactionSource = interactionSource,
              shape = RoundedCornerShape(10.dp),
              color = if (presentation.tone == BannerTone.WARNING) {
                telemetry.warning
              } else {
                colorScheme.primary
              },
              modifier = Modifier
                .heightIn(min = 42.dp)
                .graphicsLayer {
                  scaleX = scale
                  scaleY = scale
                }
                .testTag(presentation.actionTag),
            ) {
              Box(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = presentation.actionLabel,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (presentation.tone == BannerTone.WARNING) {
                    colorScheme.onTertiary
                  } else {
                    colorScheme.onPrimary
                  },
                  maxLines = 1,
                )
              }
            }
          }
        }

        if (presentation.showLockedScopes) {
          val lockedLabel = stringResource(R.string.telemetry_locked_pill)
          FlowRow(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("permission_locked_scopes"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            LockedTelemetryScopeChip(label = "${stringResource(R.string.permission_scope_radar)}: $lockedLabel")
            LockedTelemetryScopeChip(label = "${stringResource(R.string.permission_scope_signal)}: $lockedLabel")
            LockedTelemetryScopeChip(label = "${stringResource(R.string.permission_scope_ip)}: $lockedLabel")
          }
        }
      }
    }
  }
}

@Composable
private fun LockedTelemetryScopeChip(label: String) {
  val telemetry = NetHelperTheme.telemetry
  Surface(
    shape = RoundedCornerShape(7.dp),
    color = telemetry.recessedSurface.copy(alpha = if (telemetry.isDark) 0.72f else 0.90f),
    border = BorderStroke(1.dp, telemetry.warning.copy(alpha = 0.38f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Lock,
        contentDescription = null,
        tint = telemetry.warning,
        modifier = Modifier.size(11.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
          fontSize = 10.sp,
          fontWeight = FontWeight.SemiBold,
        ),
        color = telemetry.onWarningContainer,
        maxLines = 1,
      )
    }
  }
}
