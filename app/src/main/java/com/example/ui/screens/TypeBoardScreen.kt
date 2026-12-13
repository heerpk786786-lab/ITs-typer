package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ServiceSettingsBridge
import com.example.model.CustomPhrase
import com.example.model.TyperSettings
import com.example.model.UiState
import com.example.ui.PermissionsHelper
import com.example.ui.TyperPermissionsStatus
import com.example.ui.TyperViewModel
import com.example.ui.components.FloatingTLogo
import com.example.ui.components.TypeBoardPanel
import com.example.ui.theme.BorderDark
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OffGreyDark
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import kotlin.math.roundToInt

@Composable
fun TypeBoardScreen(
    viewModel: TyperViewModel,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current

    val settingsUi by viewModel.settingsState.collectAsStateWithLifecycle()
    val phrasesUi by viewModel.customPhrasesState.collectAsStateWithLifecycle()
    val bufferState by viewModel.bufferState.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val dictionaryLoaded by viewModel.dictionaryLoaded.collectAsStateWithLifecycle()
    val isYallaForeground by ServiceSettingsBridge.isYallaLudoForeground.collectAsStateWithLifecycle()

    var permissionsStatus by remember { mutableStateOf(PermissionsHelper.checkAll(context)) }
    var isBoardExpanded by remember { mutableStateOf(true) }
    var boardHeightDp by remember { mutableStateOf(410.dp) }

    val runtimePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionsStatus = PermissionsHelper.checkAll(context)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.updateField("photoUrl", uri.toString().take(600))
        }
    }

    // Request runtime permissions on launch & refresh special permissions on resume
    LaunchedEffect(Unit) {
        val toRequest = buildList {
            if (!permissionsStatus.microphoneGranted) add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissionsStatus.notificationsGranted) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (toRequest.isNotEmpty()) {
            runtimePermissionLauncher.launch(toRequest.toTypedArray())
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionsStatus = PermissionsHelper.checkAll(context)
                viewModel.startOverlayIfPermitted()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val settings = (settingsUi as? UiState.Success)?.data ?: viewModel.currentSettings()
    val customPhrases = (phrasesUi as? UiState.Success)?.data ?: emptyList<CustomPhrase>()

    val nameSuggestions = remember(bufferState.currentInput, dictionaryLoaded, customPhrases) {
        if (dictionaryLoaded) viewModel.getNameSuggestions(bufferState.currentInput, customPhrases) else emptyList()
    }
    val wordSuggestions = remember(bufferState.currentInput, dictionaryLoaded, customPhrases) {
        if (dictionaryLoaded) viewModel.getWordSuggestions(bufferState.currentInput, customPhrases) else emptyList()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(DeepBlack)
    ) {
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val logoSizePx = with(density) { 50.dp.toPx() }
        val marginPx = with(density) { 12.dp.toPx() }

        // Default position: RIGHT SIDE of screen
        var logoOffsetX by remember(containerWidthPx) {
            mutableFloatStateOf((containerWidthPx - logoSizePx - marginPx).coerceAtLeast(0f))
        }
        var logoOffsetY by remember(containerHeightPx) {
            mutableFloatStateOf((containerHeightPx * 0.24f).coerceAtLeast(0f))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Status Card
            TopStatusHeader(
                settings = settings,
                permissionsStatus = permissionsStatus,
                isYallaForeground = isYallaForeground,
                onLaunchYalla = {
                    viewModel.startOverlayIfPermitted()
                    PermissionsHelper.launchYallaLudo(context)
                },
                onOpenSettings = onNavigateToSettings
            )

            // Quick Permission Request Banner if Overlay, Battery, or Accessibility is pending
            if (!permissionsStatus.allCoreGranted) {
                PermissionsSetupStrip(
                    status = permissionsStatus,
                    onGrantOverlay = { PermissionsHelper.openOverlayPermissionSettings(context) },
                    onGrantBattery = { PermissionsHelper.requestIgnoreBatteryOptimizations(context) },
                    onGrantAccessibility = { PermissionsHelper.openAccessibilitySettings(context) }
                )
            }

            // Live Yalla Ludo Auto-Send Feed (interactive simulator + live telemetry)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(16.dp),
                color = SurfaceDark,
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderDark)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "YALLA LUDO AUTO-SEND FEED",
                            color = GoldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Sent: ${settings.totalSentCount}",
                            color = EmeraldGlow,
                            fontSize = 11.sp,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }

                    if (bufferState.recentSentMessages.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TouchApp,
                                    contentDescription = null,
                                    tint = EmeraldGlow,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = "Tap the 50% transparent Floating 'T' Logo on the right to open or close the Type Board!",
                                    color = TextMuted,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "Try tapping numbers or 'Im' -> 'Imran Khan' below",
                                    color = GoldAccent,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(bufferState.recentSentMessages, key = { it.id }) { msg ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SurfaceElevated)
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = msg.text,
                                        color = TextWhite,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = msg.source,
                                        color = EmeraldGlow,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Main Type Board (collapsible by tapping Floating T Logo, resizable by dragging top handle)
            if (settings.oldVersionMode) {
                if (isBoardExpanded) {
                    TypeBoardPanel(
                        settings = settings,
                        bufferState = bufferState,
                        voiceState = voiceState,
                        nameSuggestions = nameSuggestions,
                        wordSuggestions = wordSuggestions,
                        boardHeight = boardHeightDp,
                        onBoardHeightDelta = { deltaPx ->
                            val next = (boardHeightDp.value - deltaPx / density.density).coerceIn(260f, 540f)
                            boardHeightDp = next.dp
                        },
                        onToggleAutoNames = { viewModel.updateField("autoNamesEnabled", it) },
                        onToggleAutoWords = { viewModel.updateField("autoWordsEnabled", it) },
                        onToggleAutoSend = { viewModel.updateField("autoSendEnabled", it) },
                        onToggleAutoAlpha = { viewModel.updateField("autoAlphaEnabled", it) },
                        onToggleAutoNumbers = { viewModel.updateField("autoNumbersEnabled", it) },
                        onToggleVoiceTyping = { viewModel.updateField("voiceTypingEnabled", it) },
                        onSelectVoiceMode = { viewModel.selectVoiceMode(it) },
                        onSelectSpeed = { viewModel.selectSpeed(it) },
                        onSelectWordMode = { viewModel.selectWordMode(it) },
                        onSaveCount = { target, count -> viewModel.saveCount(target, count) },
                        onAlphabetTap = { ch -> viewModel.engine.onAlphabetTap(ch, settings) },
                        onNumberTap = { d -> viewModel.engine.onNumberTap(d, settings) },
                        onWordTap = { w -> viewModel.engine.onWordSelected(w, settings) },
                        onNameTap = { n -> viewModel.engine.onNameSelected(n, settings) },
                        onBackspace = { viewModel.engine.onBackspace() },
                        onClearBuffer = { viewModel.engine.clearSession() },
                        onManualSend = { viewModel.engine.onManualSend(settings) },
                        onToggleMic = {
                            if (!permissionsStatus.microphoneGranted) {
                                runtimePermissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                            } else {
                                viewModel.toggleMic()
                            }
                        },
                        onAvatarTap = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onCloseBoard = { isBoardExpanded = false }
                    )
                }
            } else {
                AnimatedVisibility(
                    visible = isBoardExpanded,
                    enter = slideInVertically(
                        animationSpec = spring(
                            dampingRatio = if (settings.iphoneDropMode) Spring.DampingRatioMediumBouncy else Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        initialOffsetY = { it / 2 }
                    ) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
                ) {
                    TypeBoardPanel(
                        settings = settings,
                        bufferState = bufferState,
                        voiceState = voiceState,
                        nameSuggestions = nameSuggestions,
                        wordSuggestions = wordSuggestions,
                        boardHeight = boardHeightDp,
                        onBoardHeightDelta = { deltaPx ->
                            val next = (boardHeightDp.value - deltaPx / density.density).coerceIn(260f, 540f)
                            boardHeightDp = next.dp
                        },
                        onToggleAutoNames = { viewModel.updateField("autoNamesEnabled", it) },
                        onToggleAutoWords = { viewModel.updateField("autoWordsEnabled", it) },
                        onToggleAutoSend = { viewModel.updateField("autoSendEnabled", it) },
                        onToggleAutoAlpha = { viewModel.updateField("autoAlphaEnabled", it) },
                        onToggleAutoNumbers = { viewModel.updateField("autoNumbersEnabled", it) },
                        onToggleVoiceTyping = { viewModel.updateField("voiceTypingEnabled", it) },
                        onSelectVoiceMode = { viewModel.selectVoiceMode(it) },
                        onSelectSpeed = { viewModel.selectSpeed(it) },
                        onSelectWordMode = { viewModel.selectWordMode(it) },
                        onSaveCount = { target, count -> viewModel.saveCount(target, count) },
                        onAlphabetTap = { ch -> viewModel.engine.onAlphabetTap(ch, settings) },
                        onNumberTap = { d -> viewModel.engine.onNumberTap(d, settings) },
                        onWordTap = { w -> viewModel.engine.onWordSelected(w, settings) },
                        onNameTap = { n -> viewModel.engine.onNameSelected(n, settings) },
                        onBackspace = { viewModel.engine.onBackspace() },
                        onClearBuffer = { viewModel.engine.clearSession() },
                        onManualSend = { viewModel.engine.onManualSend(settings) },
                        onToggleMic = {
                            if (!permissionsStatus.microphoneGranted) {
                                runtimePermissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                            } else {
                                viewModel.toggleMic()
                            }
                        },
                        onAvatarTap = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onCloseBoard = { isBoardExpanded = false }
                    )
                }
            }
        }

        // Interactive 50x50 Floating "T" Logo (50% transparent, defaults RIGHT SIDE, drag anywhere, tap opens/closes board)
        FloatingTLogo(
            size = 50.dp,
            logoAlpha = 0.50f,
            isBoardOpen = isBoardExpanded,
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = logoOffsetX.roundToInt().coerceIn(0, (containerWidthPx - logoSizePx).toInt().coerceAtLeast(0)),
                        y = logoOffsetY.roundToInt().coerceIn(0, (containerHeightPx - logoSizePx).toInt().coerceAtLeast(0))
                    )
                }
                .pointerInput(containerWidthPx, containerHeightPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        logoOffsetX = (logoOffsetX + dragAmount.x)
                            .coerceIn(0f, (containerWidthPx - logoSizePx).coerceAtLeast(0f))
                        logoOffsetY = (logoOffsetY + dragAmount.y)
                            .coerceIn(0f, (containerHeightPx - logoSizePx).coerceAtLeast(0f))
                    }
                }
                .clickable { isBoardExpanded = !isBoardExpanded }
                .testTag("floating_t_logo_button")
        )
    }
}

@Composable
private fun TopStatusHeader(
    settings: TyperSettings,
    permissionsStatus: TyperPermissionsStatus,
    isYallaForeground: Boolean,
    onLaunchYalla: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceDark,
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderDark),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "ITS TYPER",
                        color = TextWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = OutfitFontFamily
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (settings.floatingEnabled) EmeraldPrimary else OffGreyDark)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (settings.floatingEnabled) "ACTIVE" else "PAUSED",
                            color = TextWhite,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = when {
                        isYallaForeground -> "Yalla Ludo Detected • Floating Logo Live"
                        settings.onlyForYallaLudo -> "Only For Yalla Ludo: ON (Normal keyboard elsewhere)"
                        else -> "All Apps Mode Active"
                    },
                    color = if (isYallaForeground) EmeraldGlow else TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onLaunchYalla,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (permissionsStatus.overlayGranted) EmeraldPrimary else EmeraldDark
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("launch_yalla_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Casino,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Yalla Ludo",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceElevated)
                        .border(1.dp, BorderDark, RoundedCornerShape(10.dp))
                        .clickable { onOpenSettings() }
                        .testTag("quick_settings_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Open Settings",
                        tint = GoldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionsSetupStrip(
    status: TyperPermissionsStatus,
    onGrantOverlay: () -> Unit,
    onGrantBattery: () -> Unit,
    onGrantAccessibility: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceElevated,
        border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "ENABLE REQUIRED BACKGROUND PERMISSIONS",
                color = GoldAccent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PermissionMiniChip(
                    label = "Draw Over Apps",
                    granted = status.overlayGranted,
                    icon = Icons.Default.Layers,
                    onClick = onGrantOverlay,
                    tag = "perm_overlay_chip",
                    modifier = Modifier.weight(1f)
                )
                PermissionMiniChip(
                    label = "Background",
                    granted = status.batteryOptimizationIgnored,
                    icon = Icons.Default.BatteryChargingFull,
                    onClick = onGrantBattery,
                    tag = "perm_battery_chip",
                    modifier = Modifier.weight(1f)
                )
                PermissionMiniChip(
                    label = "Accessibility",
                    granted = status.accessibilityGranted,
                    icon = Icons.Default.AccessibilityNew,
                    onClick = onGrantAccessibility,
                    tag = "perm_accessibility_chip",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PermissionMiniChip(
    label: String,
    granted: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (granted) EmeraldDark.copy(alpha = 0.65f) else DeepBlack)
            .border(1.dp, if (granted) EmeraldPrimary else BorderDark, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 7.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (granted) Icons.Default.CheckCircle else icon,
            contentDescription = label,
            tint = if (granted) EmeraldGlow else GoldAccent,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = TextWhite,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
