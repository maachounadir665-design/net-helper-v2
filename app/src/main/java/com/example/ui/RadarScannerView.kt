package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.NearbyFhNetwork
import com.example.domain.SignalQuality
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.NetHelperTheme
import com.example.ui.theme.TABULAR_NUMS_FEATURE
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

data class RadarBlip(
  val network: NearbyFhNetwork,
  val angleDegrees: Float,
  val radiusFraction: Float,
)

object RadarBlipMapper {
  private const val MIN_RADIUS_FRACTION = 0.22f
  private const val MAX_RADIUS_FRACTION = 0.85f
  private const val STRONG_RSSI_DBM = -35f
  private const val WEAK_RSSI_DBM = -95f
  private const val MIN_ANGLE_SEPARATION_DEG = 22f
  private const val RADIUS_COLLISION_BAND = 0.16f
  private const val COLLISION_STEP_DEG = 26f
  private const val MAX_SEPARATION_ATTEMPTS = 12
  private const val FNV_OFFSET_BASIS = 0x811c9dc5.toInt()
  private const val FNV_PRIME = 0x01000193

  fun mapNetworks(networks: List<NearbyFhNetwork>): List<RadarBlip> {
    if (networks.isEmpty()) return emptyList()
    val placed = ArrayList<RadarBlip>(networks.size)
    for (network in networks) {
      val radius = rssiToRadiusFraction(network.rssiDbm)
      var angle = stableAngleDegrees(network.ssid)
      var attempts = 0
      while (attempts < MAX_SEPARATION_ATTEMPTS && hasCollision(placed, angle, radius)) {
        angle = (angle + COLLISION_STEP_DEG) % 360f
        attempts += 1
      }
      placed.add(
        RadarBlip(
          network = network,
          angleDegrees = angle,
          radiusFraction = radius,
        ),
      )
    }
    return placed
  }

  fun rssiToRadiusFraction(rssiDbm: Int): Float {
    val clamped = rssiDbm.toFloat().coerceIn(WEAK_RSSI_DBM, STRONG_RSSI_DBM)
    val closeness = (clamped - WEAK_RSSI_DBM) / (STRONG_RSSI_DBM - WEAK_RSSI_DBM)
    return MAX_RADIUS_FRACTION - closeness * (MAX_RADIUS_FRACTION - MIN_RADIUS_FRACTION)
  }

  fun stableAngleDegrees(ssid: String): Float {
    val normalized = ssid.trim().lowercase(Locale.ROOT)
    var hash = FNV_OFFSET_BASIS
    for (ch in normalized) {
      hash = hash xor ch.code
      hash *= FNV_PRIME
    }
    val unsigned = hash.toLong() and 0xFFFFFFFFL
    return (unsigned % 360L).toFloat()
  }

  private fun hasCollision(existing: List<RadarBlip>, angle: Float, radius: Float): Boolean {
    return existing.any { other ->
      val delta = angularDistance(other.angleDegrees, angle)
      delta < MIN_ANGLE_SEPARATION_DEG && abs(other.radiusFraction - radius) < RADIUS_COLLISION_BAND
    }
  }

  private fun angularDistance(a: Float, b: Float): Float {
    val diff = abs(a - b) % 360f
    return if (diff > 180f) 360f - diff else diff
  }
}

private const val SCOPE_RADIUS_RATIO = 0.372f
private const val TICK_OUTER_RATIO = 0.398f
private const val LABEL_RING_RATIO = 0.444f
private const val OUTER_RIM_RATIO = 0.492f
private const val MAX_LABELED_BLIPS = 5

@Composable
fun CollapsibleRadarPanel(
  visible: Boolean,
  scanState: WifiScanUiState,
  hasScanPermission: Boolean,
  activeInput: String,
  onSelectNetwork: (String) -> Unit,
  onMinimize: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val telemetry = NetHelperTheme.telemetry
  val colorScheme = MaterialTheme.colorScheme

  AnimatedVisibility(
    visible = visible,
    enter = expandVertically(tween(240, easing = EaseOutCubic)) +
      fadeIn(tween(200, easing = EaseOutCubic)),
    exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) +
      fadeOut(tween(140)),
    modifier = modifier.fillMaxWidth(),
  ) {
    val isScanning = scanState is WifiScanUiState.Scanning
    val displayedNetworks = when (scanState) {
      is WifiScanUiState.Results -> scanState.networks
      is WifiScanUiState.Scanning -> scanState.previousNetworks
      else -> emptyList()
    }
    val blips = remember(displayedNetworks) {
      RadarBlipMapper.mapNetworks(displayedNetworks)
    }
    val isRateLimited = when (scanState) {
      is WifiScanUiState.Results -> scanState.isRateLimited
      is WifiScanUiState.Empty -> scanState.isRateLimited
      else -> false
    }

    var lastSweepAngle by remember { mutableFloatStateOf(32f) }
    val sweepAngle = if (isScanning) {
      val transition = rememberInfiniteTransition(label = "radar_sweep_transition")
      val animated by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
          animation = tween(durationMillis = 2_100, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
        label = "radar_sweep_degrees",
      )
      lastSweepAngle = animated
      animated
    } else {
      lastSweepAngle
    }

    val pulseProgress = if (isScanning || blips.isNotEmpty()) {
      val pulseTransition = rememberInfiniteTransition(label = "radar_pulse_transition")
      val animated by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
          animation = tween(durationMillis = 1_650, easing = EaseOutCubic),
          repeatMode = RepeatMode.Restart,
        ),
        label = "radar_pulse_progress",
      )
      animated
    } else {
      0f
    }

    val sweepAlpha by animateFloatAsState(
      targetValue = if (isScanning) 1f else 0f,
      animationSpec = tween(durationMillis = 280, easing = EaseOutCubic),
      label = "radar_sweep_alpha",
    )

    val statusDotColor = when {
      scanState is WifiScanUiState.Scanning -> colorScheme.primary
      scanState is WifiScanUiState.Results -> telemetry.success
      scanState is WifiScanUiState.PermissionRequired ||
        scanState == WifiScanUiState.WifiDisabled ||
        scanState == WifiScanUiState.LocationDisabled ||
        !hasScanPermission -> telemetry.warning
      else -> telemetry.inkMuted
    }
    val statusText = when (scanState) {
      WifiScanUiState.Idle -> stringResource(
        if (hasScanPermission) R.string.radar_status_ready else R.string.radar_status_blocked,
      )
      is WifiScanUiState.Scanning -> stringResource(R.string.radar_status_sweeping)
      is WifiScanUiState.Results -> stringResource(R.string.radar_status_detected, scanState.networks.size)
      is WifiScanUiState.Empty -> stringResource(R.string.scanner_state_empty)
      is WifiScanUiState.PermissionRequired -> stringResource(R.string.radar_status_blocked)
      WifiScanUiState.WifiDisabled -> stringResource(R.string.radar_status_wifi_off)
      WifiScanUiState.LocationDisabled -> stringResource(R.string.radar_status_location_off)
    }

    val scopeBg = lerp(
      start = telemetry.recessedSurface,
      stop = colorScheme.background,
      fraction = if (telemetry.isDark) 0.42f else 0.12f,
    )
    val panelBorder = if (isScanning) {
      colorScheme.primary.copy(alpha = 0.45f)
    } else {
      telemetry.borderSubtle
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.medium)
        .background(scopeBg)
        .border(1.dp, panelBorder, MaterialTheme.shapes.medium)
        .padding(horizontal = 12.dp, vertical = 10.dp)
        .testTag("radar_panel"),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      // Compact top telemetry header inside radar housing
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
          modifier = Modifier.weight(1f),
        ) {
          Box(
            modifier = Modifier
              .size(7.dp)
              .clip(CircleShape)
              .background(statusDotColor),
          )
          Text(
            text = statusText,
            style = MonoCaptionStyle.copy(fontSize = 11.sp),
            color = colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (isRateLimited) {
            Surface(
              shape = RoundedCornerShape(5.dp),
              color = telemetry.warningContainer,
              border = BorderStroke(1.dp, telemetry.warning.copy(alpha = 0.4f)),
            ) {
              Text(
                text = stringResource(R.string.radar_cached_badge),
                style = MonoCaptionStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = telemetry.onWarningContainer,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
              )
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (isScanning) {
            val bearing = ((sweepAngle.roundToInt() % 360) + 360) % 360
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
              Text(
                text = String.format(Locale.US, "%03d°", bearing),
                style = MonoCaptionStyle.copy(
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                ),
                color = colorScheme.primary,
                modifier = Modifier.testTag("radar_bearing_readout"),
              )
            }
          }

          Surface(
            onClick = onMinimize,
            shape = RoundedCornerShape(8.dp),
            color = colorScheme.surface.copy(alpha = if (telemetry.isDark) 0.72f else 0.92f),
            border = BorderStroke(1.dp, telemetry.borderSubtle),
            modifier = Modifier
              .heightIn(min = 32.dp)
              .testTag("radar_minimize_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = stringResource(R.string.radar_minimize),
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
              )
              Icon(
                imageVector = Icons.Rounded.KeyboardArrowUp,
                contentDescription = stringResource(R.string.radar_minimize_cd),
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
              )
            }
          }
        }
      }

      // Circular radar scope locked to LTR so bearings 000..350 run clockwise in all languages
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        CircularRadarScope(
          blips = blips,
          activeInput = activeInput,
          isScanning = isScanning,
          isDimmed = scanState is WifiScanUiState.Scanning && blips.isNotEmpty(),
          sweepAngle = sweepAngle,
          sweepAlpha = sweepAlpha,
          pulseProgress = pulseProgress,
          onSelectNetwork = onSelectNetwork,
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 264.dp)
            .aspectRatio(1f),
        )
      }
    }
  }
}

@Composable
private fun CircularRadarScope(
  blips: List<RadarBlip>,
  activeInput: String,
  isScanning: Boolean,
  isDimmed: Boolean,
  sweepAngle: Float,
  sweepAlpha: Float,
  pulseProgress: Float,
  onSelectNetwork: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val telemetry = NetHelperTheme.telemetry
  val colorScheme = MaterialTheme.colorScheme
  val isDark = telemetry.isDark
  val density = LocalDensity.current
  val textMeasurer = rememberTextMeasurer()
  var canvasSize by remember { mutableStateOf(IntSize.Zero) }
  val radarCd = stringResource(R.string.radar_scope_cd)

  val majorTickStyle = remember {
    TextStyle(
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 7.sp,
      fontWeight = FontWeight.Bold,
      fontFeatureSettings = TABULAR_NUMS_FEATURE,
    )
  }
  val minorTickStyle = remember {
    TextStyle(
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 6.sp,
      fontWeight = FontWeight.Medium,
      fontFeatureSettings = TABULAR_NUMS_FEATURE,
    )
  }
  val rangeLabelStyle = remember {
    TextStyle(
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 7.sp,
      fontWeight = FontWeight.Medium,
      fontFeatureSettings = TABULAR_NUMS_FEATURE,
    )
  }
  val blipLabelStyle = remember {
    TextStyle(
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 8.sp,
      fontWeight = FontWeight.SemiBold,
      fontFeatureSettings = TABULAR_NUMS_FEATURE,
    )
  }

  val degreeLayouts = remember(textMeasurer, density) {
    (0 until 360 step 10).associateWith { deg ->
      val style = if (deg % 30 == 0) majorTickStyle else minorTickStyle
      textMeasurer.measure(text = String.format(Locale.US, "%03d", deg), style = style)
    }
  }
  val rangeLayouts = remember(textMeasurer, density) {
    listOf(
      0.25f to "-45",
      0.50f to "-65",
      0.75f to "-85",
    ).map { (fraction, label) ->
      fraction to textMeasurer.measure(text = label, style = rangeLabelStyle)
    }
  }
  val blipLayouts = remember(blips, activeInput, textMeasurer, density) {
    val prioritized = blips
      .sortedByDescending { activeInput.trim().equals(it.network.ssid, ignoreCase = true) }
      .take(MAX_LABELED_BLIPS)
    prioritized.associate { blip ->
      blip.network.ssid to textMeasurer.measure(
        text = blip.network.ssid.take(14),
        style = blipLabelStyle,
        maxLines = 1,
      )
    }
  }

  val dialCore = lerp(
    start = telemetry.recessedSurface,
    stop = colorScheme.primaryContainer,
    fraction = if (isDark) 0.42f else 0.56f,
  )
  val dialMid = lerp(
    start = telemetry.recessedSurface,
    stop = colorScheme.background,
    fraction = if (isDark) 0.36f else 0.14f,
  )
  val dialEdge = if (isDark) colorScheme.background else colorScheme.surface
  val bezelFill = lerp(
    start = colorScheme.surface,
    stop = telemetry.recessedSurface,
    fraction = if (isDark) 0.72f else 0.55f,
  )
  val primary = colorScheme.primary
  val accentBright = telemetry.accentBright
  val gridColor = if (isDark) primary.copy(alpha = 0.24f) else primary.copy(alpha = 0.22f)
  val cardinalGridColor = if (isDark) primary.copy(alpha = 0.38f) else primary.copy(alpha = 0.34f)
  val ringOuterColor = if (isDark) primary.copy(alpha = 0.62f) else primary.copy(alpha = 0.52f)
  val bezelStroke = telemetry.border
  val majorTickColor = if (isDark) accentBright.copy(alpha = 0.85f) else primary.copy(alpha = 0.88f)
  val minorTickColor = if (isDark) primary.copy(alpha = 0.46f) else colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
  val subTickColor = if (isDark) telemetry.border.copy(alpha = 0.7f) else telemetry.border
  val majorLabelColor = if (isDark) colorScheme.onSurface.copy(alpha = 0.86f) else colorScheme.onSurface.copy(alpha = 0.84f)
  val minorLabelColor = if (isDark) telemetry.inkMuted.copy(alpha = 0.85f) else colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
  val chipBg = colorScheme.surface.copy(alpha = if (isDark) 0.88f else 0.94f)
  val chipText = colorScheme.onSurface
  val strongColor = telemetry.success
  val mediumColor = telemetry.warning
  val weakColor = telemetry.danger
  val unavailableColor = telemetry.inkMuted
  val dashedEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }

  Canvas(
    modifier = modifier
      .semantics { contentDescription = radarCd }
      .onSizeChanged { canvasSize = it }
      .pointerInput(blips, canvasSize) {
        if (blips.isEmpty()) return@pointerInput
        detectTapGestures { tapOffset ->
          val minDim = minOf(canvasSize.width, canvasSize.height).toFloat()
          if (minDim <= 0f) return@detectTapGestures
          val center = Offset(canvasSize.width / 2f, canvasSize.height / 2f)
          val scopeRadius = minDim * SCOPE_RADIUS_RATIO
          val hitRadiusPx = 30.dp.toPx()

          var closest: RadarBlip? = null
          var closestDist = Float.MAX_VALUE
          for (blip in blips) {
            val pos = polarToOffset(center, scopeRadius * blip.radiusFraction, blip.angleDegrees)
            val dist = hypot(tapOffset.x - pos.x, tapOffset.y - pos.y)
            if (dist <= hitRadiusPx && dist < closestDist) {
              closest = blip
              closestDist = dist
            }
          }
          closest?.let { onSelectNetwork(it.network.ssid) }
        }
      }
      .testTag("radar_scanner_canvas"),
  ) {
    val minDim = size.minDimension
    val center = Offset(size.width / 2f, size.height / 2f)
    val outerRimRadius = minDim * OUTER_RIM_RATIO
    val labelRingRadius = minDim * LABEL_RING_RATIO
    val tickOuterRadius = minDim * TICK_OUTER_RATIO
    val scopeRadius = minDim * SCOPE_RADIUS_RATIO

    // Outer compass bezel dial
    drawCircle(
      color = bezelFill,
      radius = outerRimRadius,
      center = center,
    )
    drawCircle(
      color = bezelStroke,
      radius = outerRimRadius,
      center = center,
      style = Stroke(width = 1.dp.toPx()),
    )

    // Recessed inner scope face with radial telemetry depth
    drawCircle(
      brush = Brush.radialGradient(
        colorStops = arrayOf(
          0.0f to dialCore,
          0.62f to dialMid,
          1.0f to dialEdge,
        ),
        center = center,
        radius = scopeRadius,
      ),
      radius = scopeRadius,
      center = center,
    )

    // Concentric range rings (25%, 50%, 75%)
    listOf(0.25f, 0.50f, 0.75f).forEachIndexed { index, fraction ->
      drawCircle(
        color = gridColor,
        radius = scopeRadius * fraction,
        center = center,
        style = Stroke(
          width = 0.9.dp.toPx(),
          pathEffect = if (index == 1) dashedEffect else null,
        ),
      )
    }

    // 12 radial azimuth spokes (every 30 deg) with slightly brighter cardinals
    for (deg in 0 until 360 step 30) {
      val isCardinal = deg % 90 == 0
      val edge = polarToOffset(center, scopeRadius, deg.toFloat())
      drawLine(
        color = if (isCardinal) cardinalGridColor else gridColor.copy(alpha = gridColor.alpha * 0.75f),
        start = center,
        end = edge,
        strokeWidth = if (isCardinal) 1.dp.toPx() else 0.75.dp.toPx(),
      )
    }

    // Evenly spaced perimeter degree ticks (every 2 deg on normal dials, 5 deg on compact ones)
    val tickStep = if (minDim >= 190.dp.toPx()) 2 else 5
    val shortTickLen = (tickOuterRadius - scopeRadius) * 0.44f
    val medTickLen = (tickOuterRadius - scopeRadius) * 0.78f
    val majorInward = 3.dp.toPx()
    for (deg in 0 until 360 step tickStep) {
      val isMajor = deg % 30 == 0
      val isTen = deg % 10 == 0

      val startR = if (isMajor) scopeRadius - majorInward else scopeRadius
      val endR = when {
        isMajor -> tickOuterRadius + 1.5.dp.toPx()
        isTen -> scopeRadius + medTickLen
        else -> scopeRadius + shortTickLen
      }
      drawLine(
        color = when {
          isMajor -> majorTickColor
          isTen -> minorTickColor
          else -> subTickColor
        },
        start = polarToOffset(center, startR, deg.toFloat()),
        end = polarToOffset(center, endR, deg.toFloat()),
        strokeWidth = when {
          isMajor -> 1.35.dp.toPx()
          isTen -> 1.dp.toPx()
          else -> 0.7.dp.toPx()
        },
        cap = StrokeCap.Round,
      )
    }

    // Zero-padded perimeter bearing labels (000 to 350), dynamically stepping only if cramped
    drawDegreeLabels(
      center = center,
      labelRingRadius = labelRingRadius,
      degreeLayouts = degreeLayouts,
      majorColor = majorLabelColor,
      minorColor = minorLabelColor,
    )

    // Scope perimeter ring
    drawCircle(
      color = ringOuterColor,
      radius = scopeRadius,
      center = center,
      style = Stroke(width = 1.35.dp.toPx()),
    )

    // Subtle RSSI ring labels tucked just right of the 000 meridian
    val labelOffsetX = 3.5.dp.toPx()
    for ((fraction, layout) in rangeLayouts) {
      val y = center.y - scopeRadius * fraction - layout.size.height * 0.5f
      drawText(
        textLayoutResult = layout,
        color = minorLabelColor.copy(alpha = 0.78f),
        topLeft = Offset(center.x + labelOffsetX, y),
      )
    }

    // Active transmit pulse ring + glowing sweeping radar cone
    if (sweepAlpha > 0.005f) {
      val sonarRadius = scopeRadius * (0.08f + 0.92f * pulseProgress)
      val sonarAlpha = (1f - pulseProgress) * (if (isDark) 0.34f else 0.28f) * sweepAlpha
      drawCircle(
        color = accentBright.copy(alpha = sonarAlpha),
        radius = sonarRadius,
        center = center,
        style = Stroke(width = 1.25.dp.toPx()),
      )

      rotate(degrees = sweepAngle - 90f, pivot = center) {
        val peakTailAlpha = (if (isDark) 0.44f else 0.32f) * sweepAlpha
        val midTailAlpha = (if (isDark) 0.16f else 0.12f) * sweepAlpha
        val sweepBrush = Brush.sweepGradient(
          colorStops = arrayOf(
            0.0f to Color.Transparent,
            0.73f to Color.Transparent,
            0.88f to primary.copy(alpha = midTailAlpha),
            0.988f to accentBright.copy(alpha = peakTailAlpha),
            0.998f to accentBright.copy(alpha = peakTailAlpha * 1.15f),
            1.0f to Color.Transparent,
          ),
          center = center,
        )
        drawCircle(
          brush = sweepBrush,
          radius = scopeRadius,
          center = center,
        )

        // Luminous trailing rim arc along perimeter
        drawArc(
          brush = Brush.sweepGradient(
            colorStops = arrayOf(
              0.0f to Color.Transparent,
              0.81f to Color.Transparent,
              0.996f to accentBright.copy(alpha = 0.9f * sweepAlpha),
              1.0f to Color.Transparent,
            ),
            center = center,
          ),
          startAngle = -68f,
          sweepAngle = 68f,
          useCenter = false,
          topLeft = Offset(center.x - scopeRadius, center.y - scopeRadius),
          size = Size(scopeRadius * 2f, scopeRadius * 2f),
          style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
        )

        val beamEnd = Offset(center.x + scopeRadius, center.y)
        // Soft outer beam glow
        drawLine(
          color = accentBright.copy(alpha = (if (isDark) 0.34f else 0.24f) * sweepAlpha),
          start = center,
          end = beamEnd,
          strokeWidth = 5.dp.toPx(),
          cap = StrokeCap.Round,
        )
        // Crisp luminous leading edge
        drawLine(
          color = (if (isDark) accentBright else primary).copy(alpha = 0.96f * sweepAlpha),
          start = center,
          end = beamEnd,
          strokeWidth = 1.8.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }
    }

    // Detected fh_ network pulsing blips
    val baseBlipAlpha = if (isDimmed) 0.58f else 1f
    val normalizedInput = activeInput.trim()
    blips.forEachIndexed { index, blip ->
      val blipPos = polarToOffset(center, scopeRadius * blip.radiusFraction, blip.angleDegrees)
      val blipColor = when (blip.network.quality) {
        SignalQuality.STRONG -> strongColor
        SignalQuality.MEDIUM -> mediumColor
        SignalQuality.WEAK -> weakColor
        SignalQuality.UNAVAILABLE -> unavailableColor
      }
      val isSelected = normalizedInput.isNotEmpty() &&
        normalizedInput.equals(blip.network.ssid, ignoreCase = true)

      val staggeredPulse = (pulseProgress + index * 0.23f) % 1f
      val sweepLag = ((sweepAngle - blip.angleDegrees) % 360f + 360f) % 360f
      val sweepFlare = if (isScanning && sweepLag < 85f) {
        (1f - sweepLag / 85f) * (1f - sweepLag / 85f)
      } else {
        0f
      }

      // Expanding echo ring around detected node
      val echoRadius = (5f + staggeredPulse * 11f + sweepFlare * 4f).dp.toPx()
      val echoAlpha = ((1f - staggeredPulse) * 0.48f + sweepFlare * 0.35f).coerceAtMost(0.85f) * baseBlipAlpha
      drawCircle(
        color = blipColor.copy(alpha = echoAlpha),
        radius = echoRadius,
        center = blipPos,
        style = Stroke(width = 1.2.dp.toPx()),
      )

      // Ambient phosphor halo
      val haloRadius = (8.5f + sweepFlare * 4.5f).dp.toPx()
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            blipColor.copy(alpha = (0.42f + sweepFlare * 0.34f) * baseBlipAlpha),
            Color.Transparent,
          ),
          center = blipPos,
          radius = haloRadius,
        ),
        radius = haloRadius,
        center = blipPos,
      )

      if (isSelected) {
        drawCircle(
          color = primary,
          radius = 7.5.dp.toPx(),
          center = blipPos,
          style = Stroke(width = 1.5.dp.toPx()),
        )
      }

      // Solid signal dot & crisp specular core
      val dotRadius = (if (isSelected) 4.4f else 3.7f).dp.toPx()
      drawCircle(
        color = blipColor.copy(alpha = baseBlipAlpha),
        radius = dotRadius,
        center = blipPos,
      )
      drawCircle(
        color = Color.White.copy(alpha = 0.85f * baseBlipAlpha),
        radius = dotRadius * 0.38f,
        center = blipPos,
      )

      // Compact tag next to prioritized blips clamped safely inside the scope canvas
      blipLayouts[blip.network.ssid]?.let { layout ->
        val padH = 3.5.dp.toPx()
        val padV = 1.5.dp.toPx()
        val pillW = layout.size.width + padH * 2f
        val pillH = layout.size.height + padV * 2f
        val placeLeft = blipPos.x > center.x
        val rawX = if (placeLeft) blipPos.x - 8.dp.toPx() - pillW else blipPos.x + 8.dp.toPx()
        val rawY = blipPos.y - pillH * 0.5f
        val margin = 4.dp.toPx()
        val clampedX = rawX.coerceIn(margin, (size.width - pillW - margin).coerceAtLeast(margin))
        val clampedY = rawY.coerceIn(margin, (size.height - pillH - margin).coerceAtLeast(margin))

        drawRoundRect(
          color = chipBg.copy(alpha = if (isSelected) 0.96f else 0.84f * baseBlipAlpha),
          topLeft = Offset(clampedX, clampedY),
          size = Size(pillW, pillH),
          cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        )
        drawRoundRect(
          color = (if (isSelected) primary else blipColor).copy(alpha = 0.55f * baseBlipAlpha),
          topLeft = Offset(clampedX, clampedY),
          size = Size(pillW, pillH),
          cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
          style = Stroke(width = 0.8.dp.toPx()),
        )
        drawText(
          textLayoutResult = layout,
          color = chipText.copy(alpha = baseBlipAlpha),
          topLeft = Offset(clampedX + padH, clampedY + padV),
        )
      }
    }

    // Center hub emitter reticle
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          accentBright.copy(alpha = if (isScanning) 0.52f else 0.25f),
          Color.Transparent,
        ),
        center = center,
        radius = 11.dp.toPx(),
      ),
      radius = 11.dp.toPx(),
      center = center,
    )
    drawCircle(
      color = primary.copy(alpha = 0.55f),
      radius = 5.5.dp.toPx(),
      center = center,
      style = Stroke(width = 1.dp.toPx()),
    )
    drawCircle(
      color = if (isDark) accentBright else primary,
      radius = 2.8.dp.toPx(),
      center = center,
    )
  }
}

private fun DrawScope.drawDegreeLabels(
  center: Offset,
  labelRingRadius: Float,
  degreeLayouts: Map<Int, TextLayoutResult>,
  majorColor: Color,
  minorColor: Color,
) {
  val sampleWidth = degreeLayouts[0]?.size?.width?.toFloat() ?: return
  val circumference = (2.0 * PI * labelRingRadius).toFloat()
  val labelStep = when {
    circumference / 36f >= sampleWidth * 1.12f -> 10
    circumference / 18f >= sampleWidth * 1.12f -> 20
    else -> 30
  }

  for (deg in 0 until 360 step labelStep) {
    val layout = degreeLayouts[deg] ?: continue
    val isMajor = deg % 30 == 0
    val anchor = polarToOffset(center, labelRingRadius, deg.toFloat())
    val topLeft = Offset(
      x = anchor.x - layout.size.width * 0.5f,
      y = anchor.y - layout.size.height * 0.5f,
    )
    withTransform({
      rotate(degrees = deg.toFloat(), pivot = anchor)
    }) {
      drawText(
        textLayoutResult = layout,
        color = if (isMajor) majorColor else minorColor,
        topLeft = topLeft,
      )
    }
  }
}

private fun polarToOffset(center: Offset, radius: Float, bearingDegrees: Float): Offset {
  val rad = Math.toRadians(bearingDegrees.toDouble())
  return Offset(
    x = center.x + (radius * sin(rad)).toFloat(),
    y = center.y - (radius * cos(rad)).toFloat(),
  )
}
