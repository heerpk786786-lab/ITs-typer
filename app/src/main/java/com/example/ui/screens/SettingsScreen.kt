package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.UiState
import com.example.ui.PermissionsHelper
import com.example.ui.TyperViewModel
import com.example.ui.components.FloatingTLogo
import com.example.ui.theme.BorderDark
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.OffGrey
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun SettingsScreen(
    viewModel: TyperViewModel,
    onOpenPlans: () -> Unit,
    onBackToBoard: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackToBoard() }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settingsUi by viewModel.settingsState.collectAsStateWithLifecycle()
    val settings = (settingsUi as? UiState.Success)?.data ?: viewModel.currentSettings()

    var permissions by remember { mutableStateOf(PermissionsHelper.checkAll(context)) }
    var showClearDataDialog by remember { mutableStateOf(false) }
    var showHelpVideoDialog by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        permissions = PermissionsHelper.checkAll(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissions = PermissionsHelper.checkAll(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DeepBlack),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "ITS TYPER Settings",
                color = TextWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = OutfitFontFamily
            )

            // Active Plan & Device ID
            SettingsCard(title = "ACTIVE PLAN & DEVICE ID") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (settings.hasValidAccess) {
                                "${settings.planEnum.label} • Active"
                            } else {
                                "No Active Plan"
                            },
                            color = if (settings.hasValidAccess) EmeraldGlow else GoldAccent,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "User ID: ${viewModel.deviceUserId}",
                            color = TextMuted,
                            fontSize = 12.sp
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenPlans,
                        border = BorderStroke(1.dp, GoldAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("settings_view_plans_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Plans", color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Yalla Ludo Targeting & Floating Service
            SettingsCard(title = "YALLA LUDO & FLOATING SERVICE") {
                SettingSwitchRow(
                    title = "Only For Yalla Ludo",
                    subtitle = if (settings.onlyForYallaLudo) {
                        "ON: Works ONLY inside Yalla Ludo. WhatsApp, TikTok, Facebook, Instagram use normal keyboard."
                    } else {
                        "OFF: Active in all apps."
                    },
                    checked = settings.onlyForYallaLudo,
                    onCheckedChange = { viewModel.updateField("onlyForYallaLudo", it) },
                    tag = "setting_only_yalla_ludo"
                )
                SettingSwitchRow(
                    title = "Floating \"T\" Logo Service",
                    subtitle = "Runs in background & restores automatically after phone restart",
                    checked = settings.floatingEnabled,
                    onCheckedChange = { viewModel.toggleFloatingService(it) },
                    tag = "setting_floating_service"
                )
            }

            // Extra Modes
            SettingsCard(title = "EXTRA MODES") {
                SettingSwitchRow(
                    title = "iPhone Drop Mode",
                    subtitle = "Smooth iOS spring drop animation and gold pill styling",
                    checked = settings.iphoneDropMode,
                    onCheckedChange = { viewModel.updateField("iphoneDropMode", it) },
                    tag = "setting_iphone_drop_mode"
                )
                SettingSwitchRow(
                    title = "Old Versions (Simple Type Board)",
                    subtitle = "Lightweight layout with zero animations for low-RAM devices",
                    checked = settings.oldVersionMode,
                    onCheckedChange = { viewModel.updateField("oldVersionMode", it) },
                    tag = "setting_old_version_mode"
                )
            }

            // Android Permissions
            SettingsCard(title = "PERMISSIONS (DRAW OVER APPS, BACKGROUND, ACCESSIBILITY)") {
                PermissionActionRow(
                    title = "Draw Over Other Apps",
                    granted = permissions.overlayGranted,
                    icon = Icons.Default.Layers,
                    onClick = { PermissionsHelper.openOverlayPermissionSettings(context) },
                    tag = "settings_perm_overlay"
                )
                PermissionActionRow(
                    title = "Background Run (Battery)",
                    granted = permissions.batteryOptimizationIgnored,
                    icon = Icons.Default.BatteryChargingFull,
                    onClick = { PermissionsHelper.requestIgnoreBatteryOptimizations(context) },
                    tag = "settings_perm_battery"
                )
                PermissionActionRow(
                    title = "Accessibility Service (Auto Type)",
                    granted = permissions.accessibilityGranted,
                    icon = Icons.Default.AccessibilityNew,
                    onClick = { PermissionsHelper.openAccessibilitySettings(context) },
                    tag = "settings_perm_accessibility"
                )
                PermissionActionRow(
                    title = "Microphone (Voice Typing)",
                    granted = permissions.microphoneGranted,
                    icon = Icons.Default.Mic,
                    onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                    tag = "settings_perm_mic"
                )
            }

            // Controls: Reset Count, Clear Data, Help Video
            SettingsCard(title = "DATA & HELP") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.resetCounts() },
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceElevated),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_reset_count_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset Count", color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { showClearDataDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed.copy(alpha = 0.18f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_clear_data_button")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear Data", color = ErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = { showHelpVideoDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_help_video_button")
                ) {
                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = TextWhite, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Help Video & Setup Guide", color = TextWhite, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            containerColor = SurfaceDark,
            titleContentColor = TextWhite,
            title = { Text("Clear All Data?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This clears your session buffer, resets all 4 Counts & switches to defaults, and removes saved custom phrases.",
                    color = TextMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllData()
                        showClearDataDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    modifier = Modifier.testTag("confirm_clear_data_button")
                ) {
                    Text("Clear Data", color = TextWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataDialog = false }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        )
    }

    if (showHelpVideoDialog) {
        HelpVideoGuideDialog(onDismiss = { showHelpVideoDialog = false })
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, BorderDark),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                color = GoldAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceElevated)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = title, color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, color = TextMuted, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TextWhite,
                checkedTrackColor = EmeraldPrimary,
                uncheckedThumbColor = TextWhite,
                uncheckedTrackColor = OffGrey
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun PermissionActionRow(
    title: String,
    granted: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceElevated)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = title, tint = if (granted) EmeraldGlow else GoldAccent, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(text = title, color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (granted) EmeraldDark else OffGrey)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (granted) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldGlow, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = if (granted) "Granted" else "Allow",
                    color = TextWhite,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun HelpVideoGuideDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        titleContentColor = TextWhite,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FloatingTLogo(size = 32.dp, fontSize = 16.sp, logoAlpha = 1f, isBoardOpen = true)
                Spacer(modifier = Modifier.width(10.dp))
                Text("ITS TYPER Video Guide", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GuideStepItem("1. Grant Permissions", "Enable Draw Over Other Apps, Accessibility Service, and Background Run so the 50x50 T Logo stays ready after restart.")
                GuideStepItem("2. Open Yalla Ludo", "The 50% transparent Floating T Logo automatically appears on the right side of Yalla Ludo and hides in other apps.")
                GuideStepItem("3. Tap or Long-Press Logo", "Tap T to open/close the Type Board. Long-press and drag T anywhere. Drag the board's top handle to resize.")
                GuideStepItem("4. Independent 4 Counts", "Tap any green/grey round Count Box (Words, Alpha, Numbers, Names) to set when Auto Send triggers automatically.")
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Got It", color = TextWhite, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun GuideStepItem(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceElevated)
            .padding(10.dp)
    ) {
        Text(text = title, color = GoldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = body, color = TextMuted, fontSize = 11.sp)
    }
}
