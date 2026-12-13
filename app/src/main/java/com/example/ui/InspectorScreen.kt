package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.domain.AndroidDeviceStatusMonitor
import com.example.domain.AndroidWifiScanner
import com.example.domain.AndroidWifiSignalReader
import com.example.domain.SmartStatusAlert
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.NetHelperTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val RESULT_COPY_KEY = "__result__"
private const val SCAN_RESULT_COPY_KEY = "__scan_result__"
private const val LOCAL_IP_COPY_KEY = "__local_ip__"
private const val GATEWAY_COPY_KEY = "__gateway__"

@Composable
fun InspectorScreen(
  isDarkTheme: Boolean = true,
  onToggleTheme: () -> Unit = {},
  viewModel: InspectorViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val baseContext = LocalContext.current
  val baseConfiguration = LocalConfiguration.current
  val lifecycleOwner = LocalLifecycleOwner.current

  val wifiReader = remember(baseContext) { AndroidWifiSignalReader(baseContext) }
  val wifiScanner = remember(baseContext) { AndroidWifiScanner(baseContext) }
  val statusMonitor = remember(baseContext, wifiScanner) {
    AndroidDeviceStatusMonitor(baseContext, wifiScanner)
  }
  val hostActivity = remember(baseContext) { baseContext.findActivity() }
  var hasRequestedScanPermission by remember { mutableStateOf(false) }
  var pendingScanAfterSettings by remember { mutableStateOf(false) }

  val scanPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) {
    viewModel.onDeviceReadinessUpdated(statusMonitor.readCurrent())
    viewModel.onWifiSignalUpdated(wifiReader.readCurrent())
    if (wifiScanner.hasScanPermission()) {
      viewModel.onStartWifiScan(wifiScanner::scanNearbyFhNetworks)
    } else {
      viewModel.onScanPermissionDenied(
        needsPreciseLocation = wifiScanner.hasOnlyApproximateLocation(),
      )
    }
  }

  val openAppSettings = {
    pendingScanAfterSettings = true
    val intent = Intent(
      Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
      Uri.fromParts("package", baseContext.packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
      baseContext.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
      pendingScanAfterSettings = false
    }
  }

  val requestScanPermission = {
    val shouldOpenSettings = hasRequestedScanPermission &&
      hostActivity != null &&
      !ActivityCompat.shouldShowRequestPermissionRationale(
        hostActivity,
        Manifest.permission.ACCESS_FINE_LOCATION,
      )
    if (shouldOpenSettings) {
      openAppSettings()
    } else {
      hasRequestedScanPermission = true
      scanPermissionLauncher.launch(wifiScanner.requiredPermissions())
    }
  }

  val startOrRequestScan = {
    if (wifiScanner.hasScanPermission()) {
      viewModel.onStartWifiScan(wifiScanner::scanNearbyFhNetworks)
    } else {
      requestScanPermission()
    }
  }

  val openWifiSettings = {
    pendingScanAfterSettings = true
    val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      Settings.Panel.ACTION_WIFI
    } else {
      Settings.ACTION_WIFI_SETTINGS
    }
    try {
      baseContext.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
      try {
        baseContext.startActivity(
          Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
      } catch (_: ActivityNotFoundException) {
        pendingScanAfterSettings = false
      }
    }
  }

  val openLocationSettings = {
    pendingScanAfterSettings = true
    try {
      baseContext.startActivity(
        Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
      )
    } catch (_: ActivityNotFoundException) {
      pendingScanAfterSettings = false
    }
  }

  DisposableEffect(lifecycleOwner, wifiScanner, statusMonitor, wifiReader) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.onDeviceReadinessUpdated(statusMonitor.readCurrent())
        viewModel.onWifiSignalUpdated(wifiReader.readCurrent())
        if (pendingScanAfterSettings) {
          pendingScanAfterSettings = false
          if (wifiScanner.isReadyToScan()) {
            viewModel.onStartWifiScan(wifiScanner::scanNearbyFhNetworks)
          }
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(statusMonitor, lifecycleOwner) {
    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
      statusMonitor.observe().collect(viewModel::onDeviceReadinessUpdated)
    }
  }

  LaunchedEffect(wifiReader, lifecycleOwner) {
    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
      wifiReader.observe().collect(viewModel::onWifiSignalUpdated)
    }
  }

  LaunchedEffect(uiState.deviceReadiness.hasScanPermission) {
    if (uiState.deviceReadiness.hasScanPermission) {
      viewModel.onWifiSignalUpdated(wifiReader.readCurrent())
    }
  }

  val localizedConfig = remember(baseConfiguration, uiState.selectedLanguage) {
    Configuration(baseConfiguration).apply {
      setLocale(uiState.selectedLanguage.locale)
    }
  }
  val localizedContext = remember(baseContext, localizedConfig) {
    baseContext.createConfigurationContext(localizedConfig)
  }
  val layoutDirection = if (uiState.selectedLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

  CompositionLocalProvider(
    LocalContext provides localizedContext,
    LocalConfiguration provides localizedConfig,
    LocalLayoutDirection provides layoutDirection,
  ) {
    InspectorScreenContent(
      uiState = uiState,
      isDarkTheme = isDarkTheme,
      onToggleTheme = onToggleTheme,
      viewModel = viewModel,
      onRefreshWifi = { viewModel.onWifiSignalUpdated(wifiReader.readCurrent()) },
      onScanClick = startOrRequestScan,
      onRequestScanPermission = requestScanPermission,
      onOpenWifiSettings = openWifiSettings,
      onOpenLocationSettings = openLocationSettings,
    )
  }
}

@Composable
private fun InspectorScreenContent(
  uiState: InspectorUiState,
  isDarkTheme: Boolean,
  onToggleTheme: () -> Unit,
  viewModel: InspectorViewModel,
  onRefreshWifi: () -> Unit,
  onScanClick: () -> Unit,
  onRequestScanPermission: () -> Unit,
  onOpenWifiSettings: () -> Unit,
  onOpenLocationSettings: () -> Unit,
) {
  val telemetry = NetHelperTheme.telemetry
  val colorScheme = MaterialTheme.colorScheme
  val clipboardManager = LocalClipboardManager.current
  val snackbarHostState = remember { SnackbarHostState() }
  val coroutineScope = rememberCoroutineScope()
  val copiedMessage = stringResource(R.string.copied_snackbar)
  var lastCopiedKey by remember { mutableStateOf<String?>(null) }

  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current

  LaunchedEffect(lastCopiedKey) {
    if (lastCopiedKey != null) {
      delay(1600)
      lastCopiedKey = null
    }
  }

  val copyWithFeedback: (key: String, text: String) -> Unit = { key, text ->
    clipboardManager.setText(AnnotatedString(text))
    lastCopiedKey = key
    coroutineScope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(copiedMessage)
    }
  }

  val selectSection: (AppSection) -> Unit = { section ->
    if (section != AppSection.CONVERTER) {
      keyboardController?.hide()
      focusManager.clearFocus()
    }
    viewModel.onSelectSection(section)
  }

  BackHandler(enabled = uiState.selectedSection != AppSection.SCANNER) {
    selectSection(AppSection.SCANNER)
  }

  val pasteAction: () -> Unit = {
    val clipText = clipboardManager.getText()?.text
    if (!clipText.isNullOrBlank()) {
      keyboardController?.hide()
      focusManager.clearFocus()
      viewModel.onPasteText(clipText)
    }
  }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    containerColor = colorScheme.background,
    snackbarHost = {
      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
          .navigationBarsPadding()
          .imePadding(),
      ) { data ->
        Snackbar(
          snackbarData = data,
          containerColor = telemetry.elevatedSurface,
          contentColor = colorScheme.onSurface,
          shape = CircleShape,
          modifier = Modifier
            .padding(horizontal = 12.dp)
            .border(1.dp, smokedGlassBorderBrush(), CircleShape),
        )
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .smokedDotGridSpotlight(isDarkTheme = isDarkTheme)
        .padding(innerPadding)
        .statusBarsPadding()
        .navigationBarsPadding()
        .imePadding()
        .clickable(
          indication = null,
          interactionSource = remember { MutableInteractionSource() },
        ) {
          focusManager.clearFocus()
          keyboardController?.hide()
        },
    ) {
      BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
      ) {
        val isExpandedLayout = maxWidth >= 760.dp
        val maxContentWidth = if (isExpandedLayout) 1080.dp else 580.dp
        val dirSign = if (uiState.selectedLanguage.isRtl) -1 else 1
        val hasTelemetryPermission = uiState.deviceReadiness.hasScanPermission
        val scannerScroll = rememberScrollState()
        val converterScroll = rememberScrollState()
        val signalScroll = rememberScrollState()

        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          InspectorHeader(
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            selectedLanguage = uiState.selectedLanguage,
            onSelectLanguage = viewModel::onSelectLanguage,
            modifier = Modifier
              .fillMaxWidth()
              .widthIn(max = maxContentWidth),
          )

          Spacer(modifier = Modifier.height(14.dp))

          if (!isExpandedLayout) {
            SectionTabBar(
              selectedSection = uiState.selectedSection,
              scanState = uiState.scanState,
              wifiQuality = uiState.wifiSignal.quality,
              hasScanPermission = hasTelemetryPermission,
              onSelectSection = selectSection,
              modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxContentWidth),
            )
            Spacer(modifier = Modifier.height(12.dp))
          }

          SmartStatusBanner(
            alert = uiState.smartStatusAlert,
            readiness = uiState.deviceReadiness,
            onEnableWifi = onOpenWifiSettings,
            onEnableLocation = onOpenLocationSettings,
            onGrantPermission = onRequestScanPermission,
            modifier = Modifier
              .fillMaxWidth()
              .widthIn(max = maxContentWidth),
          )

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .widthIn(max = maxContentWidth)
              .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
          ) {
            if (isExpandedLayout) {
              SectionNavigationRail(
                selectedSection = uiState.selectedSection,
                scanState = uiState.scanState,
                wifiQuality = uiState.wifiSignal.quality,
                hasScanPermission = hasTelemetryPermission,
                onSelectSection = selectSection,
              )
            }

            AnimatedContent(
              targetState = uiState.selectedSection,
              transitionSpec = {
                val forward = targetState.ordinal >= initialState.ordinal
                val offsetSign = (if (forward) 1 else -1) * dirSign
                (slideInHorizontally(tween(210, easing = EaseOutCubic)) { it / 14 * offsetSign } +
                  fadeIn(tween(190, easing = EaseOutCubic))) togetherWith
                  (slideOutHorizontally(tween(150, easing = FastOutSlowInEasing)) { -it / 14 * offsetSign } +
                    fadeOut(tween(120, easing = FastOutSlowInEasing)))
              },
              label = "active_section_transition",
              modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
            ) { section ->
              when (section) {
                AppSection.SCANNER -> {
                  Column(
                    modifier = Modifier
                      .fillMaxSize()
                      .verticalScroll(scannerScroll),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    ScannerSectionCard(
                      scanState = uiState.scanState,
                      hasScanPermission = hasTelemetryPermission,
                      isRadarExpanded = uiState.isRadarExpanded,
                      selectedSsid = uiState.lastScannedSsid,
                      instantResult = uiState.lastScannedResult,
                      resultHighlightTick = uiState.resultHighlightTick,
                      copiedJustNow = lastCopiedKey == SCAN_RESULT_COPY_KEY,
                      onScanClick = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        onScanClick()
                      },
                      onToggleRadarExpanded = viewModel::onToggleRadarExpanded,
                      onSelectNetwork = { ssid ->
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        viewModel.onSelectScannedNetwork(ssid)
                      },
                      onCopyOutput = { out -> copyWithFeedback(SCAN_RESULT_COPY_KEY, out) },
                      onRequestPermission = onRequestScanPermission,
                      onOpenWifiSettings = onOpenWifiSettings,
                      onOpenLocationSettings = onOpenLocationSettings,
                      suppressHardwareNotice = uiState.smartStatusAlert is SmartStatusAlert.WifiDisabled ||
                        uiState.smartStatusAlert is SmartStatusAlert.LocationDisabled ||
                        uiState.smartStatusAlert is SmartStatusAlert.PermissionMissing,
                      modifier = Modifier.widthIn(max = 640.dp),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                  }
                }

                AppSection.CONVERTER -> {
                  Column(
                    modifier = Modifier
                      .fillMaxSize()
                      .verticalScroll(converterScroll),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    if (isExpandedLayout) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top,
                      ) {
                        ConverterCard(
                          input = uiState.input,
                          selectedFormat = uiState.selectedFormat,
                          result = uiState.result,
                          conversionTick = uiState.conversionTick,
                          resultHighlightTick = uiState.resultHighlightTick,
                          copiedJustNow = lastCopiedKey == RESULT_COPY_KEY,
                          isRtl = uiState.selectedLanguage.isRtl,
                          onInputChanged = viewModel::onInputChanged,
                          onSelectFormat = viewModel::onSelectFormat,
                          onConvert = viewModel::onConvert,
                          onPaste = pasteAction,
                          onClear = viewModel::onClearInput,
                          onCopyOutput = { out -> copyWithFeedback(RESULT_COPY_KEY, out) },
                          modifier = Modifier.weight(1.08f),
                        )
                        HistoryCard(
                          history = uiState.history,
                          lastCopiedKey = lastCopiedKey,
                          onSelectItem = { item ->
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            viewModel.onSelectHistoryItem(item)
                          },
                          onCopyOutput = copyWithFeedback,
                          onClearHistory = viewModel::onClearHistory,
                          modifier = Modifier.weight(0.92f),
                        )
                      }
                    } else {
                      Column(
                        modifier = Modifier
                          .fillMaxWidth()
                          .widthIn(max = 640.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                      ) {
                        ConverterCard(
                          input = uiState.input,
                          selectedFormat = uiState.selectedFormat,
                          result = uiState.result,
                          conversionTick = uiState.conversionTick,
                          resultHighlightTick = uiState.resultHighlightTick,
                          copiedJustNow = lastCopiedKey == RESULT_COPY_KEY,
                          isRtl = uiState.selectedLanguage.isRtl,
                          onInputChanged = viewModel::onInputChanged,
                          onSelectFormat = viewModel::onSelectFormat,
                          onConvert = viewModel::onConvert,
                          onPaste = pasteAction,
                          onClear = viewModel::onClearInput,
                          onCopyOutput = { out -> copyWithFeedback(RESULT_COPY_KEY, out) },
                        )
                        HistoryCard(
                          history = uiState.history,
                          lastCopiedKey = lastCopiedKey,
                          onSelectItem = { item ->
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            viewModel.onSelectHistoryItem(item)
                          },
                          onCopyOutput = copyWithFeedback,
                          onClearHistory = viewModel::onClearHistory,
                        )
                      }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                  }
                }

                AppSection.SIGNAL -> {
                  Column(
                    modifier = Modifier
                      .fillMaxSize()
                      .verticalScroll(signalScroll),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    if (isExpandedLayout) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top,
                      ) {
                        WifiSignalCard(
                          snapshot = uiState.wifiSignal,
                          hasPermission = hasTelemetryPermission,
                          onRefresh = onRefreshWifi,
                          onRequestPermission = onRequestScanPermission,
                          modifier = Modifier.weight(1.04f),
                        )
                        CurrentConnectionInfoCard(
                          snapshot = uiState.wifiSignal,
                          hasPermission = hasTelemetryPermission,
                          ipCopiedJustNow = lastCopiedKey == LOCAL_IP_COPY_KEY,
                          gatewayCopiedJustNow = lastCopiedKey == GATEWAY_COPY_KEY,
                          onCopyIp = { ip -> copyWithFeedback(LOCAL_IP_COPY_KEY, ip) },
                          onCopyGateway = { gw -> copyWithFeedback(GATEWAY_COPY_KEY, gw) },
                          onRequestPermission = onRequestScanPermission,
                          modifier = Modifier.weight(0.96f),
                        )
                      }
                    } else {
                      Column(
                        modifier = Modifier
                          .fillMaxWidth()
                          .widthIn(max = 640.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                      ) {
                        WifiSignalCard(
                          snapshot = uiState.wifiSignal,
                          hasPermission = hasTelemetryPermission,
                          onRefresh = onRefreshWifi,
                          onRequestPermission = onRequestScanPermission,
                        )
                        CurrentConnectionInfoCard(
                          snapshot = uiState.wifiSignal,
                          hasPermission = hasTelemetryPermission,
                          ipCopiedJustNow = lastCopiedKey == LOCAL_IP_COPY_KEY,
                          gatewayCopiedJustNow = lastCopiedKey == GATEWAY_COPY_KEY,
                          onCopyIp = { ip -> copyWithFeedback(LOCAL_IP_COPY_KEY, ip) },
                          onCopyGateway = { gw -> copyWithFeedback(GATEWAY_COPY_KEY, gw) },
                          onRequestPermission = onRequestScanPermission,
                        )
                      }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun InspectorHeader(
  isDarkTheme: Boolean,
  onToggleTheme: () -> Unit,
  selectedLanguage: AppLanguage,
  onSelectLanguage: (AppLanguage) -> Unit,
  modifier: Modifier = Modifier,
) {
  val telemetry = NetHelperTheme.telemetry
  val colorScheme = MaterialTheme.colorScheme
  var languageMenuExpanded by remember { mutableStateOf(false) }

  val langInteraction = remember { MutableInteractionSource() }
  val langPressed by langInteraction.collectIsPressedAsState()
  val langScale by animateFloatAsState(
    targetValue = if (langPressed) 0.97f else 1f,
    animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
    label = "lang_button_scale",
  )

  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier
        .weight(1f)
        .padding(end = 8.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(13.dp),
        border = smokedGlassBorder(),
        color = telemetry.glassRail,
        shadowElevation = telemetry.pillElevation,
        modifier = Modifier.size(42.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.ic_net_helper_logo),
          contentDescription = stringResource(R.string.app_name),
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(13.dp)),
        )
      }
      Column {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = stringResource(R.string.screen_title),
            style = MaterialTheme.typography.headlineSmall,
            color = colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(telemetry.badgeBg)
                .border(1.dp, telemetry.badgeBorder, RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
                .testTag("version_badge"),
            ) {
              Text(
                text = stringResource(R.string.version_badge),
                style = MonoCaptionStyle.copy(fontWeight = FontWeight.Bold),
                color = telemetry.badgeText,
                maxLines = 1,
              )
            }
          }
        }
        Text(
          text = stringResource(R.string.header_tagline),
          style = MonoCaptionStyle.copy(fontWeight = FontWeight.Medium),
          color = colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      SolarEclipseThemeSwitch(
        isDarkTheme = isDarkTheme,
        onToggle = onToggleTheme,
      )

      Box {
        // 38dp glass pill matches SolarEclipseThemeSwitch height inside a 48dp accessible tap target
        Box(
          modifier = Modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
              scaleX = langScale
              scaleY = langScale
            }
            .clickable(
              interactionSource = langInteraction,
              indication = null,
              role = Role.Button,
              onClick = { languageMenuExpanded = true },
            )
            .testTag("language_switcher_button"),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            modifier = Modifier
              .height(38.dp)
              .shadow(
                elevation = if (telemetry.isDark) 0.dp else 1.5.dp,
                shape = CircleShape,
                clip = false,
              )
              .clip(CircleShape)
              .background(telemetry.glassRail)
              .border(1.1.dp, smokedGlassBorderBrush(), CircleShape)
              .padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Translate,
              contentDescription = stringResource(R.string.language_cd),
              tint = telemetry.tabActiveIcon,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = selectedLanguage.shortLabel,
              style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
              ),
              color = telemetry.tabInactiveText,
              maxLines = 1,
            )
          }
        }

        DropdownMenu(
          expanded = languageMenuExpanded,
          onDismissRequest = { languageMenuExpanded = false },
          shape = RoundedCornerShape(14.dp),
          containerColor = telemetry.elevatedSurface,
          border = smokedGlassBorder(),
        ) {
          AppLanguage.entries.forEach { language ->
            val labelRes = when (language) {
              AppLanguage.EN -> R.string.lang_en
              AppLanguage.FR -> R.string.lang_fr
              AppLanguage.AR -> R.string.lang_ar
            }
            DropdownMenuItem(
              text = {
                Text(
                  text = stringResource(labelRes),
                  style = MaterialTheme.typography.bodyLarge,
                  color = colorScheme.onSurface,
                )
              },
              trailingIcon = {
                if (language == selectedLanguage) {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                }
              },
              onClick = {
                languageMenuExpanded = false
                onSelectLanguage(language)
              },
              modifier = Modifier.testTag("language_option_${language.code}"),
            )
          }
        }
      }
    }
  }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}
