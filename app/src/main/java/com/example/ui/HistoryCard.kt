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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.MonoValueStyle
import com.example.ui.theme.NetHelperTheme

@Composable
fun HistoryCard(
  history: List<ConversionHistoryItem>,
  lastCopiedKey: String?,
  onSelectItem: (ConversionHistoryItem) -> Unit,
  onCopyOutput: (key: String, output: String) -> Unit,
  onClearHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val telemetry = NetHelperTheme.telemetry
  val colorScheme = MaterialTheme.colorScheme

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("history_card"),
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
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(MaterialTheme.shapes.small)
              .background(telemetry.recessedSurface)
              .border(1.dp, telemetry.borderSubtle, MaterialTheme.shapes.small),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.History,
              contentDescription = null,
              tint = colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
          }
          Text(
            text = stringResource(R.string.history_title),
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onSurface,
          )
          if (history.isNotEmpty()) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = telemetry.recessedSurface,
              border = BorderStroke(1.dp, telemetry.borderSubtle),
            ) {
              Text(
                text = history.size.toString(),
                style = MonoCaptionStyle,
                color = colorScheme.primary,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              )
            }
          }
        }

        if (history.isNotEmpty()) {
          val clearInteraction = remember { MutableInteractionSource() }
          val clearPressed by clearInteraction.collectIsPressedAsState()
          val clearScale by animateFloatAsState(
            targetValue = if (clearPressed) 0.96f else 1f,
            animationSpec = tween(durationMillis = 110),
            label = "clear_history_scale",
          )
          TextButton(
            onClick = onClearHistory,
            interactionSource = clearInteraction,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .graphicsLayer {
                scaleX = clearScale
                scaleY = clearScale
              }
              .testTag("clear_history_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteSweep,
              contentDescription = null,
              tint = colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = stringResource(R.string.clear_history),
              style = MaterialTheme.typography.labelMedium,
              color = colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      AnimatedContent(
        targetState = history.isEmpty(),
        transitionSpec = {
          fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
            fadeOut(tween(120, easing = FastOutSlowInEasing))
        },
        label = "history_empty_transition",
      ) { isEmpty ->
        if (isEmpty) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(MaterialTheme.shapes.medium)
              .background(telemetry.recessedSurface)
              .border(1.dp, telemetry.borderSubtle, MaterialTheme.shapes.medium)
              .padding(horizontal = 14.dp, vertical = 16.dp),
          ) {
            Text(
              text = stringResource(R.string.history_empty),
              style = MaterialTheme.typography.bodyMedium,
              color = telemetry.inkMuted,
            )
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            history.forEach { item ->
              val rowKey = "${item.format.name}:${item.input}"
              HistoryRow(
                item = item,
                isCopied = lastCopiedKey == rowKey,
                onSelect = { onSelectItem(item) },
                onCopy = { onCopyOutput(rowKey, item.output) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HistoryRow(
  item: ConversionHistoryItem,
  isCopied: Boolean,
  onSelect: () -> Unit,
  onCopy: () -> Unit,
) {
  val telemetry = NetHelperTheme.telemetry
  val colorScheme = MaterialTheme.colorScheme
  val rowInteraction = remember { MutableInteractionSource() }
  val rowPressed by rowInteraction.collectIsPressedAsState()
  val rowScale by animateFloatAsState(
    targetValue = if (rowPressed) 0.985f else 1f,
    animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
    label = "history_row_scale",
  )

  val copyInteraction = remember { MutableInteractionSource() }
  val copyPressed by copyInteraction.collectIsPressedAsState()
  val copyScale by animateFloatAsState(
    targetValue = if (copyPressed) 0.92f else 1f,
    animationSpec = tween(durationMillis = 110),
    label = "history_copy_scale",
  )

  val copyTint by animateColorAsState(
    targetValue = if (isCopied) telemetry.success else colorScheme.onSurfaceVariant,
    animationSpec = tween(durationMillis = 160),
    label = "history_copy_tint",
  )
  val rowBorder by animateColorAsState(
    targetValue = if (isCopied) telemetry.success.copy(alpha = 0.55f) else telemetry.borderSubtle,
    animationSpec = tween(durationMillis = 160),
    label = "history_row_border",
  )

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .graphicsLayer {
        scaleX = rowScale
        scaleY = rowScale
      }
      .clip(MaterialTheme.shapes.medium)
      .background(telemetry.recessedSurface)
      .border(1.dp, rowBorder, MaterialTheme.shapes.medium)
      .clickable(
        interactionSource = rowInteraction,
        indication = ripple(),
        onClick = onSelect,
      )
      .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
      .heightIn(min = 48.dp)
      .testTag("history_item_${item.input}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = item.input,
          style = MonoValueStyle.copy(fontSize = 13.sp),
          color = colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false),
        )
        Text(
          text = "→",
          style = MonoValueStyle.copy(fontSize = 13.sp),
          color = colorScheme.primary,
        )
        Text(
          text = item.output,
          style = MonoValueStyle.copy(
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
          ),
          color = telemetry.onSuccessContainer,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false),
        )
      }
    }

    IconButton(
      onClick = onCopy,
      interactionSource = copyInteraction,
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .graphicsLayer {
          scaleX = copyScale
          scaleY = copyScale
        }
        .testTag("history_copy_${item.input}"),
    ) {
      AnimatedContent(
        targetState = isCopied,
        transitionSpec = {
          (scaleIn(tween(180, easing = EaseOutCubic), initialScale = 0.55f) +
            fadeIn(tween(140))) togetherWith
            (scaleOut(tween(110), targetScale = 0.55f) + fadeOut(tween(100)))
        },
        label = "history_copy_icon_morph",
      ) { copied ->
        Icon(
          imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
          contentDescription = stringResource(R.string.copy_button),
          tint = copyTint,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}
