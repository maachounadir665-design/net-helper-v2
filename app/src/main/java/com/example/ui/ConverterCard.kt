package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.SsidConverter
import com.example.domain.SsidConverter.ConversionFormat
import com.example.domain.SsidConverter.ConversionResult
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoValueStyle
import com.example.ui.theme.NetHelperTheme
import com.example.ui.theme.TABULAR_NUMS_FEATURE
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConverterCard(
  input: String,
  selectedFormat: ConversionFormat,
  result: ConversionResult,
  conversionTick: Int,
  resultHighlightTick: Int,
  copiedJustNow: Boolean,
  isRtl: Boolean,
  onInputChanged: (String) -> Unit,
  onSelectFormat: (ConversionFormat) -> Unit,
  onConvert: () -> Unit,
  onPaste: () -> Unit,
  onClear: () -> Unit,
  onCopyOutput: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val telemetry = NetHelperTheme.telemetry
  val colorScheme = MaterialTheme.colorScheme
  val bringIntoViewRequester = remember { BringIntoViewRequester() }
  val coroutineScope = rememberCoroutineScope()
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current

  val convertInteraction = remember { MutableInteractionSource() }
  val convertPressed by convertInteraction.collectIsPressedAsState()
  val convertScale by animateFloatAsState(
    targetValue = if (convertPressed) 0.97f else 1f,
    animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
    label = "convert_button_scale",
  )

  val headerIconRotation by animateFloatAsState(
    targetValue = conversionTick * 180f,
    animationSpec = tween(durationMillis = 260, easing = EaseOutCubic),
    label = "converter_header_icon_rotation",
  )
  val headerIconPulse = remember { Animatable(1f) }
  LaunchedEffect(conversionTick) {
    if (conversionTick > 0) {
      headerIconPulse.animateTo(1.16f, animationSpec = tween(90, easing = EaseOutCubic))
      headerIconPulse.animateTo(1f, animationSpec = tween(140, easing = FastOutSlowInEasing))
    }
  }

  val submitAndDismissKeyboard = {
    keyboardController?.hide()
    focusManager.clearFocus()
    onConvert()
  }

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .bringIntoViewRequester(bringIntoViewRequester)
      .testTag("manual_converter_card"),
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
      // Card Header with animated network sync emblem + locked one-way direction badge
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
              imageVector = Icons.Rounded.Sync,
              contentDescription = null,
              tint = colorScheme.primary,
              modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                  rotationZ = headerIconRotation
                  scaleX = headerIconPulse.value
                  scaleY = headerIconPulse.value
                },
            )
          }
          Column {
            Text(
              text = stringResource(R.string.converter_card_title),
              style = MaterialTheme.typography.titleMedium,
              color = colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = stringResource(R.string.converter_card_subtitle),
              style = MaterialTheme.typography.bodyMedium,
              color = colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          Surface(
            shape = CircleShape,
            color = telemetry.badgeBg,
            border = BorderStroke(1.dp, telemetry.badgeBorder),
            modifier = Modifier
              .padding(start = 8.dp)
              .testTag("converter_one_way_badge"),
          ) {
            Text(
              text = stringResource(R.string.converter_one_way_badge),
              style = MonoValueStyle.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
              ),
              color = telemetry.badgeText,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
        }
      }

      // SSID Input Field (forced LTR for crisp network identifier editing)
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        OutlinedTextField(
          value = input,
          onValueChange = onInputChanged,
          modifier = Modifier
            .fillMaxWidth()
            .onFocusEvent { focusState ->
              if (focusState.isFocused) {
                coroutineScope.launch {
                  delay(200)
                  bringIntoViewRequester.bringIntoView()
                }
              }
            }
            .testTag("ssid_input"),
          singleLine = true,
          textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 16.sp,
            fontFeatureSettings = TABULAR_NUMS_FEATURE,
            textDirection = TextDirection.Ltr,
            textAlign = TextAlign.Start,
            color = colorScheme.onSurface,
          ),
          placeholder = {
            val placeholderDir = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides placeholderDir) {
              Text(
                text = stringResource(R.string.input_placeholder_fh),
                style = MaterialTheme.typography.bodyMedium,
                color = telemetry.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Router,
              contentDescription = null,
              tint = colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          },
          trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              AnimatedVisibility(
                visible = input.isNotEmpty(),
                enter = fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.85f),
                exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.85f),
              ) {
                IconButton(
                  onClick = onClear,
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("clear_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Clear,
                    contentDescription = stringResource(R.string.clear_input_cd),
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                  )
                }
              }
              IconButton(
                onClick = onPaste,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("paste_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ContentPaste,
                  contentDescription = stringResource(R.string.paste_button_cd),
                  tint = colorScheme.primary,
                  modifier = Modifier.size(19.dp),
                )
              }
            }
          },
          keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Done,
          ),
          keyboardActions = KeyboardActions(
            onDone = { submitAndDismissKeyboard() },
          ),
          shape = MaterialTheme.shapes.medium,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colorScheme.primary,
            unfocusedBorderColor = telemetry.inputBorder,
            cursorColor = colorScheme.primary,
            focusedContainerColor = telemetry.recessedSurface,
            unfocusedContainerColor = telemetry.recessedSurface,
          ),
        )
      }

      Text(
        text = stringResource(R.string.converter_one_way_hint),
        style = MaterialTheme.typography.labelSmall,
        color = telemetry.inkMuted,
      )

      // Primary Convert Button with tactile press scale & flipping swap icon
      Button(
        onClick = submitAndDismissKeyboard,
        interactionSource = convertInteraction,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .graphicsLayer {
            scaleX = convertScale
            scaleY = convertScale
          }
          .testTag("convert_button"),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = colorScheme.primary,
          contentColor = colorScheme.onPrimary,
        ),
        elevation = ButtonDefaults.buttonElevation(
          defaultElevation = 0.dp,
          pressedElevation = 0.dp,
        ),
      ) {
        Icon(
          imageVector = Icons.Rounded.SwapHoriz,
          contentDescription = null,
          modifier = Modifier
            .size(20.dp)
            .graphicsLayer { rotationZ = headerIconRotation },
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.convert_button),
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
      }

      // Recessed Inline Result Output Box
      ConverterResultBox(
        result = result,
        highlightTick = resultHighlightTick,
        copiedJustNow = copiedJustNow,
        onCopyOutput = onCopyOutput,
      )
    }
  }
}

@Composable
internal fun ConverterResultBox(
  result: ConversionResult,
  highlightTick: Int,
  copiedJustNow: Boolean,
  onCopyOutput: (String) -> Unit,
  modifier: Modifier = Modifier,
  titleOverride: String? = null,
  emptyHintOverride: String? = null,
  sourceChipLabel: String? = null,
  outputTag: String = "result_output",
  copyButtonTag: String = "copy_button",
) {
  val telemetry = NetHelperTheme.telemetry
  val colorScheme = MaterialTheme.colorScheme

  val highlightFlash = remember { Animatable(0f) }
  val highlightScale = remember { Animatable(1f) }
  LaunchedEffect(highlightTick) {
    if (highlightTick > 0) {
      highlightFlash.snapTo(1f)
      highlightScale.snapTo(1.016f)
      launch {
        highlightFlash.animateTo(0f, animationSpec = tween(durationMillis = 360, easing = EaseOutCubic))
      }
      highlightScale.animateTo(1f, animationSpec = tween(durationMillis = 220, easing = EaseOutCubic))
    }
  }

  val targetBorderColor = when (result) {
    is ConversionResult.Success -> telemetry.success.copy(alpha = 0.55f)
    ConversionResult.Warning.MissingSegment,
    ConversionResult.Warning.InputTooLong,
    -> telemetry.warning.copy(alpha = 0.55f)
    is ConversionResult.Warning.InvalidCharacter -> telemetry.danger.copy(alpha = 0.6f)
    ConversionResult.Empty -> telemetry.borderSubtle
  }
  val targetBgColor = when (result) {
    is ConversionResult.Success -> telemetry.successContainer.copy(alpha = if (telemetry.isDark) 0.55f else 0.9f)
    ConversionResult.Warning.MissingSegment,
    ConversionResult.Warning.InputTooLong,
    -> telemetry.warningContainer.copy(alpha = if (telemetry.isDark) 0.55f else 0.95f)
    is ConversionResult.Warning.InvalidCharacter -> telemetry.dangerContainer.copy(alpha = if (telemetry.isDark) 0.55f else 0.95f)
    ConversionResult.Empty -> telemetry.recessedSurface
  }
  val highlightAccent = when (result) {
    is ConversionResult.Success -> telemetry.success
    is ConversionResult.Warning.InvalidCharacter -> telemetry.danger
    else -> colorScheme.primary
  }

  val animatedBorder by animateColorAsState(
    targetValue = targetBorderColor,
    animationSpec = tween(durationMillis = 200),
    label = "result_border_color",
  )
  val animatedBg by animateColorAsState(
    targetValue = targetBgColor,
    animationSpec = tween(durationMillis = 200),
    label = "result_bg_color",
  )
  val effectiveBorder = androidx.compose.ui.graphics.lerp(
    start = animatedBorder,
    stop = highlightAccent,
    fraction = highlightFlash.value,
  )
  val effectiveBg = androidx.compose.ui.graphics.lerp(
    start = animatedBg,
    stop = highlightAccent.copy(alpha = if (telemetry.isDark) 0.24f else 0.16f),
    fraction = highlightFlash.value * 0.7f,
  )

  Column(
    modifier = modifier
      .fillMaxWidth()
      .graphicsLayer {
        scaleX = highlightScale.value
        scaleY = highlightScale.value
      }
      .clip(MaterialTheme.shapes.medium)
      .background(effectiveBg)
      .border(1.dp + (0.75.dp * highlightFlash.value), effectiveBorder, MaterialTheme.shapes.medium)
      .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = titleOverride ?: stringResource(R.string.result_section_title),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = when (result) {
          is ConversionResult.Success -> telemetry.success
          ConversionResult.Warning.MissingSegment,
          ConversionResult.Warning.InputTooLong,
          -> telemetry.warning
          is ConversionResult.Warning.InvalidCharacter -> telemetry.danger
          ConversionResult.Empty -> telemetry.inkMuted
        },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
      )

      if (result is ConversionResult.Success) {
        val badgeText = sourceChipLabel ?: stringResource(
          when (result.prefixMode) {
            SsidConverter.PrefixMode.PREFIX_FH -> R.string.prefix_mode_prefix
            SsidConverter.PrefixMode.SUFFIX_FH -> R.string.prefix_mode_suffix
            SsidConverter.PrefixMode.PREFIX_WLAN -> R.string.prefix_mode_wlan_prefix
            SsidConverter.PrefixMode.SUFFIX_WLAN -> R.string.prefix_mode_wlan_suffix
            SsidConverter.PrefixMode.RAW_SEGMENT -> R.string.prefix_mode_raw
          },
        )
        Surface(
          shape = CircleShape,
          color = telemetry.success.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, telemetry.success.copy(alpha = 0.36f)),
        ) {
          val badgeDir = if (sourceChipLabel != null) LayoutDirection.Ltr else LocalLayoutDirection.current
          CompositionLocalProvider(LocalLayoutDirection provides badgeDir) {
            Text(
              text = badgeText,
              style = if (sourceChipLabel != null) {
                MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFontFamily,
                  fontFeatureSettings = TABULAR_NUMS_FEATURE,
                )
              } else {
                MaterialTheme.typography.labelSmall
              },
              color = telemetry.onSuccessContainer,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
      }
    }

    AnimatedContent(
      targetState = result,
      transitionSpec = {
        (fadeIn(tween(190, easing = EaseOutCubic)) +
          slideInVertically(tween(190, easing = EaseOutCubic)) { it / 5 }) togetherWith
          fadeOut(tween(110, easing = FastOutSlowInEasing))
      },
      label = "conversion_result_content",
    ) { current ->
      when (current) {
        ConversionResult.Empty -> {
          Text(
            text = emptyHintOverride ?: stringResource(R.string.result_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = telemetry.inkMuted,
            modifier = Modifier.padding(vertical = 4.dp),
          )
        }

        is ConversionResult.Warning -> {
          val isError = current is ConversionResult.Warning.InvalidCharacter
          val message = when (current) {
            ConversionResult.Warning.MissingSegment ->
              stringResource(R.string.warning_missing_segment)
            ConversionResult.Warning.InputTooLong ->
              stringResource(R.string.warning_input_too_long)
            is ConversionResult.Warning.InvalidCharacter ->
              stringResource(R.string.warning_invalid_char, current.invalidChar.toString())
          }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 2.dp)
              .testTag("warning_output"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.WarningAmber,
              contentDescription = stringResource(R.string.warning_title),
              tint = if (isError) telemetry.danger else telemetry.warning,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = message,
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
              color = if (isError) telemetry.onDangerContainer else telemetry.onWarningContainer,
            )
          }
        }

        is ConversionResult.Success -> {
          val copyInteraction = remember { MutableInteractionSource() }
          val copyPressed by copyInteraction.collectIsPressedAsState()
          val copyScale by animateFloatAsState(
            targetValue = if (copyPressed) 0.97f else 1f,
            animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
            label = "copy_button_scale",
          )
          val copyBg by animateColorAsState(
            targetValue = if (copiedJustNow) telemetry.success else telemetry.elevatedSurface,
            animationSpec = tween(durationMillis = 180),
            label = "copy_btn_bg",
          )
          val copyFg by animateColorAsState(
            targetValue = if (copiedJustNow) colorScheme.onSecondary else colorScheme.onSurface,
            animationSpec = tween(durationMillis = 180),
            label = "copy_btn_fg",
          )
          val copyBorder by animateColorAsState(
            targetValue = if (copiedJustNow) telemetry.success else telemetry.border,
            animationSpec = tween(durationMillis = 180),
            label = "copy_btn_border",
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
              SelectionContainer(modifier = Modifier.weight(1f)) {
                Text(
                  text = current.output,
                  style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = TABULAR_NUMS_FEATURE,
                    textDirection = TextDirection.Ltr,
                  ),
                  color = telemetry.onSuccessContainer,
                  modifier = Modifier.testTag(outputTag),
                )
              }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Surface(
              onClick = { onCopyOutput(current.output) },
              interactionSource = copyInteraction,
              shape = CircleShape,
              color = copyBg,
              contentColor = copyFg,
              border = BorderStroke(1.dp, copyBorder),
              shadowElevation = if (copiedJustNow) 0.dp else telemetry.pillElevation,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .graphicsLayer {
                  scaleX = copyScale
                  scaleY = copyScale
                }
                .testTag(copyButtonTag),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                AnimatedContent(
                  targetState = copiedJustNow,
                  transitionSpec = {
                    (scaleIn(tween(180, easing = EaseOutCubic), initialScale = 0.55f) +
                      fadeIn(tween(150))) togetherWith
                      (scaleOut(tween(120), targetScale = 0.55f) + fadeOut(tween(100)))
                  },
                  label = "copy_icon_morph",
                ) { copied ->
                  Icon(
                    imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.copy_button),
                    modifier = Modifier.size(17.dp),
                  )
                }
                AnimatedContent(
                  targetState = copiedJustNow,
                  transitionSpec = {
                    fadeIn(tween(160)) togetherWith fadeOut(tween(100))
                  },
                  label = "copy_label_morph",
                ) { copied ->
                  Text(
                    text = stringResource(
                      if (copied) R.string.copied_label else R.string.copy_button,
                    ),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
