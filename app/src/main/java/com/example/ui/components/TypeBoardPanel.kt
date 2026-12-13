package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.engine.EngineBufferState
import com.example.engine.VoiceTypingState
import com.example.model.CountTarget
import com.example.model.TyperSettings
import com.example.model.TypingSpeed
import com.example.model.VoiceMode
import com.example.model.WordMode
import com.example.ui.theme.BorderDark
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OffGrey
import com.example.ui.theme.OffGreyDark
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceKey
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.TikTokCyan
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.YouTubeRed

@Composable
fun TypeBoardPanel(
    settings: TyperSettings,
    bufferState: EngineBufferState,
    voiceState: VoiceTypingState,
    nameSuggestions: List<String>,
    wordSuggestions: List<String>,
    boardHeight: Dp,
    onBoardHeightDelta: (Float) -> Unit,
    onToggleAutoNames: (Boolean) -> Unit,
    onToggleAutoWords: (Boolean) -> Unit,
    onToggleAutoSend: (Boolean) -> Unit,
    onToggleAutoAlpha: (Boolean) -> Unit,
    onToggleAutoNumbers: (Boolean) -> Unit,
    onToggleVoiceTyping: (Boolean) -> Unit,
    onSelectVoiceMode: (VoiceMode) -> Unit,
    onSelectSpeed: (TypingSpeed) -> Unit,
    onSelectWordMode: (WordMode) -> Unit,
    onSaveCount: (CountTarget, Long) -> Unit,
    onAlphabetTap: (Char) -> Unit,
    onNumberTap: (Char) -> Unit,
    onWordTap: (String) -> Unit,
    onNameTap: (String) -> Unit,
    onBackspace: () -> Unit,
    onClearBuffer: () -> Unit,
    onManualSend: () -> Unit,
    onToggleMic: () -> Unit,
    onAvatarTap: (() -> Unit)? = null,
    onCloseBoard: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var editingCountTarget by remember { mutableStateOf<CountTarget?>(null) }

    val cornerShape = if (settings.iphoneDropMode) {
        RoundedCornerShape(24.dp)
    } else {
        RoundedCornerShape(16.dp)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(boardHeight),
        shape = cornerShape,
        color = DeepBlack,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (settings.iphoneDropMode) GoldAccent.copy(alpha = 0.65f) else BorderDark
        ),
        shadowElevation = if (settings.oldVersionMode) 0.dp else 12.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Drag Handle to resize Type Board up & down (chota-bara)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures { _, dragAmount ->
                            onBoardHeightDelta(dragAmount)
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .testTag("type_board_resize_handle")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FloatingTLogo(
                            size = 24.dp,
                            fontSize = 13.sp,
                            borderWidth = 1.5.dp,
                            logoAlpha = 1f,
                            isBoardOpen = true
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (settings.oldVersionMode) "ITS TYPER (Simple)" else "ITS TYPER BOARD",
                            color = TextWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.DragHandle,
                        contentDescription = "Drag up or down to resize Type Board",
                        tint = GoldAccent,
                        modifier = Modifier.size(22.dp)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = settings.speedEnum.label,
                            color = EmeraldGlow,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (onCloseBoard != null) {
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = onCloseBoard,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("close_board_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Type Board",
                                    tint = TextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Live Buffer + Backspace + Send
                LiveBufferBar(
                    bufferState = bufferState,
                    settings = settings,
                    onBackspace = onBackspace,
                    onClear = onClearBuffer,
                    onSend = onManualSend
                )

                // Top 4 Switches + Right-Side Round Count Boxes
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceDark)
                        .border(1.dp, BorderDark, RoundedCornerShape(12.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SwitchWithRoundCountCell(
                            label = "Auto Names",
                            enabled = settings.autoNamesEnabled,
                            count = settings.autoNamesCount,
                            onToggle = { onToggleAutoNames(!settings.autoNamesEnabled) },
                            onCountClick = { editingCountTarget = CountTarget.AUTO_NAMES },
                            switchTag = "switch_auto_names",
                            countTag = "count_auto_names",
                            modifier = Modifier.weight(1f)
                        )
                        SwitchWithRoundCountCell(
                            label = "Auto Words",
                            enabled = settings.autoWordsEnabled,
                            count = settings.autoWordsCount,
                            onToggle = { onToggleAutoWords(!settings.autoWordsEnabled) },
                            onCountClick = { editingCountTarget = CountTarget.AUTO_WORDS },
                            switchTag = "switch_auto_words",
                            countTag = "count_auto_words",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SwitchWithRoundCountCell(
                            label = "Auto Alpha",
                            enabled = settings.autoAlphaEnabled,
                            count = settings.autoAlphaCount,
                            onToggle = { onToggleAutoAlpha(!settings.autoAlphaEnabled) },
                            onCountClick = { editingCountTarget = CountTarget.AUTO_ALPHA },
                            switchTag = "switch_auto_alpha",
                            countTag = "count_auto_alpha",
                            modifier = Modifier.weight(1f)
                        )
                        SwitchWithRoundCountCell(
                            label = "Auto Numbers",
                            enabled = settings.autoNumbersEnabled,
                            count = settings.autoNumbersCount,
                            onToggle = { onToggleAutoNumbers(!settings.autoNumbersEnabled) },
                            onCountClick = { editingCountTarget = CountTarget.AUTO_NUMBERS },
                            switchTag = "switch_auto_numbers",
                            countTag = "count_auto_numbers",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModeTogglePill(
                            label = "Auto Send",
                            enabled = settings.autoSendEnabled,
                            onClick = { onToggleAutoSend(!settings.autoSendEnabled) },
                            tag = "switch_auto_send",
                            modifier = Modifier.weight(1f)
                        )
                        ModeTogglePill(
                            label = "Voice Typing",
                            enabled = settings.voiceTypingEnabled,
                            onClick = { onToggleVoiceTyping(!settings.voiceTypingEnabled) },
                            tag = "switch_voice_typing",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = "Count = Kitne words ke baad Auto Send hoga",
                        color = GoldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                // Voice Typing Controls (visible when Voice Typing ON or compact quick bar)
                AnimatedVisibility(
                    visible = settings.voiceTypingEnabled,
                    enter = expandVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    VoiceTypingBar(
                        voiceMode = settings.voiceModeEnum,
                        voiceState = voiceState,
                        onSelectMode = onSelectVoiceMode,
                        onToggleMic = onToggleMic
                    )
                }

                // Names Row (5000+ / 11,201 names)
                SuggestionRowSection(
                    title = "NAMES ROW",
                    badgeText = if (settings.autoNamesEnabled) "ON • ${settings.autoNamesCount}x" else "OFF",
                    badgeActive = settings.autoNamesEnabled,
                    items = nameSuggestions,
                    chipColor = EmeraldDark.copy(alpha = 0.7f),
                    borderColor = if (settings.autoNamesEnabled) EmeraldPrimary else BorderDark,
                    onItemClick = onNameTap,
                    rowTag = "names_suggestion_row"
                )

                // Common Words Row (10000+ / 15,000 words)
                SuggestionRowSection(
                    title = "COMMON WORDS ROW",
                    badgeText = if (settings.autoWordsEnabled) "${settings.wordModeEnum.label} • ${settings.autoWordsCount}x" else "OFF",
                    badgeActive = settings.autoWordsEnabled,
                    items = wordSuggestions,
                    chipColor = SurfaceElevated,
                    borderColor = if (settings.autoWordsEnabled) GoldAccent.copy(alpha = 0.7f) else BorderDark,
                    onItemClick = onWordTap,
                    rowTag = "words_suggestion_row"
                )

                // Numbers Row (0ms latency)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "NUMBERS ROW (0ms)",
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Count: ${settings.autoNumbersCount}",
                            color = if (settings.autoNumbersEnabled) EmeraldGlow else TextMuted,
                            fontSize = 10.sp,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        listOf('1', '2', '3', '4', '5', '6', '7', '8', '9', '0').forEach { digit ->
                            Box(
                                modifier = Modifier
                                    .size(width = 36.dp, height = 40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SurfaceKey)
                                    .border(1.dp, BorderDark, RoundedCornerShape(8.dp))
                                    .clickable { onNumberTap(digit) }
                                    .testTag("num_key_$digit"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = digit.toString(),
                                    color = TextWhite,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }

                // Alphabets Row
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ALPHABETS ROW",
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (settings.autoAlphaEnabled) "Alpha Auto: ${settings.autoAlphaCount}" else "Prefix Filter",
                            color = if (settings.autoAlphaEnabled) EmeraldGlow else TextMuted,
                            fontSize = 10.sp
                        )
                    }
                    if (settings.oldVersionMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ('A'..'Z').forEach { ch ->
                                AlphaKeyBox(ch = ch, onClick = { onAlphabetTap(ch) })
                            }
                        }
                    } else {
                        val rows = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rows.forEach { rowChars ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
                                ) {
                                    rowChars.forEach { ch ->
                                        AlphaKeyBox(
                                            ch = ch,
                                            onClick = { onAlphabetTap(ch) },
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Speed Selector & Word Modes
                if (!settings.oldVersionMode) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "SPEED & WORD MODE",
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TypingSpeed.entries.forEach { speed ->
                                val selected = settings.speedEnum == speed
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) EmeraldPrimary else OffGreyDark)
                                        .clickable { onSelectSpeed(speed) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("speed_${speed.name.lowercase()}")
                                ) {
                                    Text(
                                        text = speed.label,
                                        color = TextWhite,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WordMode.entries.forEach { mode ->
                                val selected = settings.wordModeEnum == mode
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) GoldAccent else OffGreyDark)
                                        .clickable { onSelectWordMode(mode) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("word_mode_${mode.name.lowercase()}")
                                ) {
                                    Text(
                                        text = mode.label,
                                        color = if (selected) DeepBlack else TextWhite,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = BorderDark, thickness = 1.dp)

            // Bottom Profile + Social Icons Row (Photo + Name + WhatsApp / TikTok / YouTube)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = onAvatarTap != null) { onAvatarTap?.invoke() }
                        .padding(end = 6.dp)
                ) {
                    if (!settings.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = settings.photoUrl,
                            contentDescription = "User profile photo",
                            placeholder = painterResource(id = R.drawable.img_user_avatar_1797157187086),
                            error = painterResource(id = R.drawable.img_user_avatar_1797157187086),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, GoldAccent, CircleShape)
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_user_avatar_1797157187086),
                            contentDescription = "User profile avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, GoldAccent, CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = settings.displayName,
                            color = TextWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (settings.onlyForYallaLudo) "Yalla Ludo Only" else "All Apps Active",
                            color = EmeraldGlow,
                            fontSize = 10.sp
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SocialQuickIconButton(
                        label = "WA",
                        bgColor = WhatsAppGreen.copy(alpha = 0.18f),
                        tintColor = WhatsAppGreen,
                        contentDescription = "Open WhatsApp",
                        tag = "social_whatsapp",
                        onClick = { launchExternalApp(context, "com.whatsapp", "https://wa.me/") }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = "WhatsApp",
                            tint = WhatsAppGreen,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    SocialQuickIconButton(
                        label = "TT",
                        bgColor = TikTokCyan.copy(alpha = 0.16f),
                        tintColor = TikTokCyan,
                        contentDescription = "Open TikTok",
                        tag = "social_tiktok",
                        onClick = { launchExternalApp(context, "com.zhiliaoapp.musically", "https://www.tiktok.com/") }
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "TikTok",
                            tint = TikTokCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    SocialQuickIconButton(
                        label = "YT",
                        bgColor = YouTubeRed.copy(alpha = 0.18f),
                        tintColor = YouTubeRed,
                        contentDescription = "Open YouTube",
                        tag = "social_youtube",
                        onClick = { launchExternalApp(context, "com.google.android.youtube", "https://www.youtube.com/") }
                    ) {
                        Icon(
                            imageVector = Icons.Default.SmartDisplay,
                            contentDescription = "YouTube",
                            tint = YouTubeRed,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }

    editingCountTarget?.let { target ->
        val currentValue = when (target) {
            CountTarget.AUTO_WORDS -> settings.autoWordsCount
            CountTarget.AUTO_ALPHA -> settings.autoAlphaCount
            CountTarget.AUTO_NUMBERS -> settings.autoNumbersCount
            CountTarget.AUTO_NAMES -> settings.autoNamesCount
        }
        CountEditDialog(
            target = target,
            initialCount = currentValue,
            onDismiss = { editingCountTarget = null },
            onSave = { newCount ->
                onSaveCount(target, newCount)
                editingCountTarget = null
            }
        )
    }
}

@Composable
private fun LiveBufferBar(
    bufferState: EngineBufferState,
    settings: TyperSettings,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onSend: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceElevated)
            .border(1.dp, BorderDark, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = bufferState.liveComposedText.ifEmpty {
                    if (settings.autoNamesEnabled && !settings.autoWordsEnabled) {
                        "Type prefix for Names..."
                    } else {
                        "Type letters, numbers, or tap suggestion..."
                    }
                },
                color = if (bufferState.liveComposedText.isEmpty()) TextMuted else TextWhite,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (bufferState.lastAutoSent != null) {
                Text(
                    text = "Last Sent: ${bufferState.lastAutoSent}",
                    color = EmeraldGlow,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (bufferState.liveComposedText.isNotEmpty()) {
            IconButton(
                onClick = onClear,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("buffer_clear_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear buffer",
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        IconButton(
            onClick = onBackspace,
            modifier = Modifier
                .size(34.dp)
                .testTag("buffer_backspace_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Backspace,
                contentDescription = "Backspace",
                tint = TextWhite,
                modifier = Modifier.size(16.dp)
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(EmeraldPrimary)
                .clickable { onSend() }
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("manual_send_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = "Send text",
                tint = TextWhite,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun SwitchWithRoundCountCell(
    label: String,
    enabled: Boolean,
    count: Long,
    onToggle: () -> Unit,
    onCountClick: () -> Unit,
    switchTag: String,
    countTag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceElevated)
            .border(
                width = 1.dp,
                color = if (enabled) EmeraldPrimary.copy(alpha = 0.55f) else BorderDark,
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable { onToggle() }
                .testTag(switchTag)
        ) {
            Text(
                text = label,
                color = TextWhite,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (enabled) "ON" else "OFF",
                color = if (enabled) EmeraldPrimary else TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Round Count Box: Green when ON, Grey when OFF
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(if (enabled) EmeraldPrimary else OffGrey)
                .border(1.dp, if (enabled) GoldAccent else Color.Transparent, CircleShape)
                .clickable { onCountClick() }
                .testTag(countTag),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = count.toString(),
                color = TextWhite,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun ModeTogglePill(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (enabled) EmeraldPrimary else OffGrey)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = TextWhite,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (enabled) "ON" else "OFF",
            color = TextWhite.copy(alpha = 0.9f),
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun VoiceTypingBar(
    voiceMode: VoiceMode,
    voiceState: VoiceTypingState,
    onSelectMode: (VoiceMode) -> Unit,
    onToggleMic: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceElevated)
            .border(1.dp, EmeraldPrimary.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VoiceMode.entries.forEach { mode ->
                    val selected = voiceMode == mode
                    val unsupportedHost = mode == VoiceMode.HOST_VOICE && !voiceState.hostVoiceSupported
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) EmeraldPrimary else OffGreyDark)
                            .clickable { onSelectMode(mode) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .testTag("voice_mode_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = if (unsupportedHost) "${mode.label} (Not Supported)" else mode.label,
                            color = TextWhite,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (voiceState.isListening) ErrorRed else EmeraldPrimary)
                    .clickable { onToggleMic() }
                    .testTag("voice_mic_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (voiceState.isListening) Icons.Default.GraphicEq else Icons.Default.Mic,
                    contentDescription = if (voiceState.isListening) "Stop listening" else "Start voice typing",
                    tint = TextWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (voiceMode == VoiceMode.HOST_VOICE) {
            Text(
                text = "Host Voice: ${voiceState.hostVoiceStatusLabel}",
                color = if (voiceState.hostVoiceSupported) GoldAccent else ErrorRed,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        }
        if (voiceState.partialText.isNotBlank()) {
            Text(
                text = "Heard: ${voiceState.partialText}",
                color = EmeraldGlow,
                fontSize = 11.sp
            )
        }
        if (voiceState.errorText != null) {
            Text(
                text = voiceState.errorText,
                color = ErrorRed,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun SuggestionRowSection(
    title: String,
    badgeText: String,
    badgeActive: Boolean,
    items: List<String>,
    chipColor: Color,
    borderColor: Color,
    onItemClick: (String) -> Unit,
    rowTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = badgeText,
                color = if (badgeActive) EmeraldGlow else TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag(rowTag),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (items.isEmpty()) {
                Text(
                    text = "No matches found",
                    color = TextMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            } else {
                items.forEach { item ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(chipColor)
                            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                            .clickable { onItemClick(item) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = item,
                            color = TextWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlphaKeyBox(
    ch: Char,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(width = 30.dp, height = 34.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(SurfaceKey)
            .border(0.8.dp, BorderDark, RoundedCornerShape(7.dp))
            .clickable { onClick() }
            .testTag("alpha_key_$ch"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = ch.toString(),
            color = TextWhite,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SocialQuickIconButton(
    label: String,
    bgColor: Color,
    tintColor: Color,
    contentDescription: String,
    tag: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, tintColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        icon()
        Text(
            text = label,
            color = tintColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun CountEditDialog(
    target: CountTarget,
    initialCount: Long,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit
) {
    var inputText by remember(target, initialCount) { mutableStateOf(initialCount.toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        titleContentColor = TextWhite,
        textContentColor = TextMuted,
        title = {
            Text(
                text = target.title,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = target.hint,
                    color = GoldAccent,
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { raw ->
                        if (raw.length <= 2 && raw.all { it.isDigit() }) {
                            inputText = raw
                            errorMsg = null
                        }
                    },
                    label = { Text("Enter Count (1 - 50)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = BorderDark,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedLabelColor = EmeraldGlow,
                        unfocusedLabelColor = TextMuted
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("count_dialog_input")
                )
                if (errorMsg != null) {
                    Text(text = errorMsg!!, color = ErrorRed, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = inputText.toLongOrNull()
                    if (parsed == null || parsed !in 1L..50L) {
                        errorMsg = "Enter a number between 1 and 50"
                    } else {
                        onSave(parsed)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("count_dialog_save")
            ) {
                Text("Save", color = TextWhite, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        }
    )
}

private fun launchExternalApp(context: Context, packageName: String, fallbackUrl: String) {
    try {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
        } else {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
        }
    } catch (_: Exception) {
    }
}
