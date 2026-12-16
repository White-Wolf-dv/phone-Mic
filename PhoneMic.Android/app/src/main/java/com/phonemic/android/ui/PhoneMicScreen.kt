package com.phonemic.android.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phonemic.android.core.*
import java.util.Locale
import kotlin.math.roundToInt

private enum class BottomTab { HOME, STATS, ABOUT }

@Composable
fun PhoneMicScreen(
    state: StreamState,
    onToggleStartStop: () -> Unit,
    onTogglePause: () -> Unit,
    onSelectQuality: (AudioQuality) -> Unit,
    onToggleAiNoiseCancel: (Boolean) -> Unit,
    onAiStrengthChange: (Float) -> Unit,
    onMicGainChange: (Float) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onSelectMode: (ConnectionMode) -> Unit,
    onSelectMicSource: (MicSourceMode) -> Unit,
    onTargetIpChange: (String) -> Unit,
    onUdpPortChange: (String) -> Unit,
    onUsbPortChange: (String) -> Unit
) {
    var currentTab by remember { mutableStateOf(BottomTab.HOME) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showQualityMenu by remember { mutableStateOf(false) }

    val bgBrush = Brush.verticalGradient(
        listOf(NeonColors.BgTop, NeonColors.BgMid, NeonColors.BgBottom)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PhoneMicLogo(modifier = Modifier.size(46.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                                append("Phone ")
                            }
                            withStyle(SpanStyle(color = NeonColors.Purple, fontWeight = FontWeight.Bold)) {
                                append("Mic")
                            }
                        },
                        fontSize = 22.sp
                    )
                    Text(
                        text = "Turn your phone into a microphone",
                        color = NeonColors.TextSecondary,
                        fontSize = 11.5.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF19214B))
                        .border(1.dp, NeonColors.CardBorder, CircleShape)
                        .clickable { showSettingsSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = NeonColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (currentTab) {
                    BottomTab.HOME -> HomeContent(
                        state = state,
                        showQualityMenu = showQualityMenu,
                        onShowQualityMenuChange = { showQualityMenu = it },
                        onToggleStartStop = onToggleStartStop,
                        onTogglePause = onTogglePause,
                        onOpenSettings = { showSettingsSheet = true },
                        onSelectQuality = onSelectQuality,
                        onToggleAiNoiseCancel = onToggleAiNoiseCancel,
                        onSelectMode = onSelectMode,
                        onTargetIpChange = onTargetIpChange,
                        onUdpPortChange = onUdpPortChange,
                        onUsbPortChange = onUsbPortChange
                    )
                    BottomTab.STATS -> StatsContent(state = state)
                    BottomTab.ABOUT -> AboutContent()
                }
            }

            BottomNavBar(
                currentTab = currentTab,
                onSelectTab = { currentTab = it },
                modifier = Modifier.padding(bottom = 10.dp, top = 6.dp)
            )
        }

        if (showSettingsSheet) {
            SettingsDialog(
                state = state,
                onDismiss = { showSettingsSheet = false },
                onSelectMode = onSelectMode,
                onSelectMicSource = onSelectMicSource,
                onAiStrengthChange = onAiStrengthChange,
                onMicGainChange = onMicGainChange,
                onKeepScreenOnChange = onKeepScreenOnChange,
                onTargetIpChange = onTargetIpChange,
                onUdpPortChange = onUdpPortChange,
                onUsbPortChange = onUsbPortChange
            )
        }
    }
}

@Composable
private fun HomeContent(
    state: StreamState,
    showQualityMenu: Boolean,
    onShowQualityMenuChange: (Boolean) -> Unit,
    onToggleStartStop: () -> Unit,
    onTogglePause: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectQuality: (AudioQuality) -> Unit,
    onToggleAiNoiseCancel: (Boolean) -> Unit,
    onSelectMode: (ConnectionMode) -> Unit,
    onTargetIpChange: (String) -> Unit,
    onUdpPortChange: (String) -> Unit,
    onUsbPortChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = NeonColors.CardBg,
            border = BorderStroke(1.dp, NeonColors.CardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                state.isConnected -> NeonColors.Green
                                state.errorMessage != null -> NeonColors.RedStart
                                state.isStreaming -> Color(0xFFFFB703)
                                else -> Color(0xFF64748B)
                            }
                        )
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.statusTitle,
                        color = when {
                            state.isConnected -> NeonColors.Green
                            state.errorMessage != null -> NeonColors.RedStart
                            else -> Color.White
                        },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = state.statusSubtitle,
                        color = NeonColors.TextSecondary,
                        fontSize = 11.5.sp,
                        maxLines = 2
                    )
                }

                Box(
                    modifier = Modifier
                        .padding(horizontal = 10.dp)
                        .width(1.dp)
                        .height(32.dp)
                        .background(Color(0xFF28346B))
                )

                Box(contentAlignment = Alignment.BottomEnd) {
                    Icon(
                        imageVector = Icons.Rounded.LaptopWindows,
                        contentDescription = "PC Status",
                        tint = if (state.isConnected) NeonColors.Cyan else NeonColors.TextSecondary,
                        modifier = Modifier.size(30.dp)
                    )
                    if (state.isConnected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = NeonColors.Green,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = NeonColors.CardBg,
            border = BorderStroke(1.dp, NeonColors.CardBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0D1333))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ModeChip(
                        label = "Wi-Fi (IP)",
                        icon = Icons.Rounded.Wifi,
                        selected = state.connectionMode == ConnectionMode.WIFI,
                        enabled = !state.isStreaming,
                        modifier = Modifier.weight(1f)
                    ) { onSelectMode(ConnectionMode.WIFI) }

                    ModeChip(
                        label = "USB Cable",
                        icon = Icons.Rounded.Usb,
                        selected = state.connectionMode == ConnectionMode.USB,
                        enabled = !state.isStreaming,
                        modifier = Modifier.weight(1f)
                    ) { onSelectMode(ConnectionMode.USB) }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (state.connectionMode == ConnectionMode.WIFI) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.targetIp,
                            onValueChange = onTargetIpChange,
                            enabled = !state.isStreaming,
                            label = { Text("PC IP Address", fontSize = 11.sp) },
                            placeholder = { Text("192.168.1.100", fontSize = 12.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            modifier = Modifier.weight(1.65f),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                disabledTextColor = NeonColors.TextSecondary,
                                focusedBorderColor = NeonColors.Cyan,
                                unfocusedBorderColor = NeonColors.CardBorder,
                                focusedLabelColor = NeonColors.Cyan,
                                unfocusedLabelColor = NeonColors.TextSecondary
                            )
                        )

                        OutlinedTextField(
                            value = state.udpPortText,
                            onValueChange = { input ->
                                onUdpPortChange(input.filter { it.isDigit() }.take(5))
                            },
                            enabled = !state.isStreaming,
                            label = { Text("Port", fontSize = 11.sp) },
                            placeholder = { Text("5555", fontSize = 12.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.85f),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                disabledTextColor = NeonColors.TextSecondary,
                                focusedBorderColor = NeonColors.Cyan,
                                unfocusedBorderColor = NeonColors.CardBorder,
                                focusedLabelColor = NeonColors.Cyan,
                                unfocusedLabelColor = NeonColors.TextSecondary
                            )
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1.4f)) {
                            Text("ADB Reverse Tunnel", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                            Text("Connect USB cable with USB Debugging ON", color = NeonColors.TextSecondary, fontSize = 11.sp)
                        }
                        OutlinedTextField(
                            value = state.usbPortText,
                            onValueChange = { input ->
                                onUsbPortChange(input.filter { it.isDigit() }.take(5))
                            },
                            enabled = !state.isStreaming,
                            label = { Text("USB Port", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.9f),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                disabledTextColor = NeonColors.TextSecondary,
                                focusedBorderColor = NeonColors.Cyan,
                                unfocusedBorderColor = NeonColors.CardBorder,
                                focusedLabelColor = NeonColors.Cyan,
                                unfocusedLabelColor = NeonColors.TextSecondary
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            NeonSideWaveform(
                level = state.micLevel,
                isActive = state.isConnected && !state.isPaused,
                isRightSide = false,
                modifier = Modifier
                    .weight(1f)
                    .height(86.dp)
                    .padding(end = 10.dp)
            )

            Box(
                modifier = Modifier
                    .size(144.dp)
                    .shadow(22.dp, CircleShape, ambientColor = NeonColors.Purple, spotColor = NeonColors.Cyan)
                    .clip(CircleShape)
                    .background(Color(0xFF0E153A))
                    .border(
                        width = 5.dp,
                        brush = Brush.linearGradient(listOf(NeonColors.Cyan, NeonColors.Blue, NeonColors.Magenta)),
                        shape = CircleShape
                    )
                    .clickable { onToggleStartStop() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.isPaused) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    contentDescription = "Microphone",
                    tint = Color(0xFFE3ECFF),
                    modifier = Modifier.size(62.dp)
                )
            }

            NeonSideWaveform(
                level = state.micLevel,
                isActive = state.isConnected && !state.isPaused,
                isRightSide = true,
                modifier = Modifier
                    .weight(1f)
                    .height(86.dp)
                    .padding(start = 10.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        val levelPercent = (state.micLevel * 100).toInt().coerceIn(0, 100)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Equalizer,
                    contentDescription = null,
                    tint = NeonColors.Cyan,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Mic Level", color = Color(0xFFD5DFFF), fontSize = 14.5.sp)
            }
            Text(
                text = "$levelPercent%",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(7.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFF1C2452))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = state.micLevel.coerceIn(0.02f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(5.dp))
                    .background(Brush.horizontalGradient(listOf(NeonColors.Cyan, NeonColors.Blue, NeonColors.Purple)))
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onShowQualityMenuChange(true) },
                shape = RoundedCornerShape(16.dp),
                color = NeonColors.CardBg,
                border = BorderStroke(1.dp, NeonColors.CardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = NeonColors.Purple,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Audio Quality", color = NeonColors.TextSecondary, fontSize = 11.5.sp)
                        Text(
                            text = state.quality.shortLabel,
                            color = Color.White,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = NeonColors.TextSecondary
                    )
                }
            }

            DropdownMenu(
                expanded = showQualityMenu,
                onDismissRequest = { onShowQualityMenuChange(false) },
                modifier = Modifier.background(Color(0xFF131A40))
            ) {
                AudioQuality.entries.forEach { q ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = q.label,
                                color = if (q == state.quality) NeonColors.Cyan else Color.White
                            )
                        },
                        onClick = {
                            onSelectQuality(q)
                            onShowQualityMenuChange(false)
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val is48k = state.quality == AudioQuality.HIGH
        val aiActive = state.aiNoiseCancelEnabled && is48k
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleAiNoiseCancel(!state.aiNoiseCancelEnabled) },
            shape = RoundedCornerShape(16.dp),
            color = NeonColors.CardBg,
            border = BorderStroke(1.dp, if (aiActive) NeonColors.Cyan.copy(alpha = 0.65f) else NeonColors.CardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "AI Noise Cancel",
                    tint = if (aiActive) NeonColors.Cyan else NeonColors.TextSecondary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Noise Cancel",
                        color = Color.White,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = when {
                            aiActive -> "On-Device RNNoise (${(state.aiNoiseStrength * 100).roundToInt()}%)"
                            !is48k && state.aiNoiseCancelEnabled -> "Auto-switches to 48 kHz"
                            else -> "Off • Raw Studio Audio"
                        },
                        color = if (aiActive) NeonColors.Green else NeonColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = state.aiNoiseCancelEnabled,
                    onCheckedChange = { onToggleAiNoiseCancel(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = NeonColors.Purple,
                        uncheckedThumbColor = NeonColors.TextSecondary,
                        uncheckedTrackColor = Color(0xFF1B2352)
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleControlButton(
                icon = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                label = if (state.isPaused) "Resume" else "Pause",
                isPrimaryRed = false,
                onClick = onTogglePause
            )

            CircleControlButton(
                icon = if (state.isStreaming) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                label = if (state.isStreaming) "Stop" else "Start",
                isPrimaryRed = true,
                onClick = onToggleStartStop
            )

            CircleControlButton(
                icon = Icons.Rounded.Settings,
                label = "Settings",
                isPrimaryRed = false,
                onClick = onOpenSettings
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun ModeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (selected) {
        Brush.horizontalGradient(listOf(Color(0xFF3B38C8), Color(0xFF6D28D9)))
    } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) Color.White else NeonColors.TextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) Color.White else NeonColors.TextSecondary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun CircleControlButton(
    icon: ImageVector,
    label: String,
    isPrimaryRed: Boolean,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val btnSize = if (isPrimaryRed) 66.dp else 56.dp
        val bgModifier = if (isPrimaryRed) {
            Modifier
                .shadow(20.dp, CircleShape, ambientColor = NeonColors.RedStart, spotColor = NeonColors.RedEnd)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(NeonColors.RedStart, NeonColors.RedEnd)))
        } else {
            Modifier
                .clip(CircleShape)
                .background(Color(0xFF1A2250))
                .border(1.dp, NeonColors.CardBorder, CircleShape)
        }

        Box(
            modifier = Modifier
                .size(btnSize)
                .then(bgModifier)
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(if (isPrimaryRed) 30.dp else 24.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = if (isPrimaryRed) Color.White else NeonColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (isPrimaryRed) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun StatsContent(state: StreamState) {
    val vadPercent = (state.aiSpeechProbability * 100).roundToInt().coerceIn(0, 100)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Live Stream Diagnostics", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)

        StatRowCard("Transport Mode", state.activeTransport, NeonColors.Cyan)
        StatRowCard("Target Endpoint", state.connectedHostName.ifBlank { "${state.targetIp}:${state.parsedUdpPort}" }, NeonColors.Green)
        StatRowCard(
            "AI Noise Cancel",
            if (state.aiEngineActive) "Active (RNNoise On-Device)" else if (state.aiNoiseCancelEnabled) "Ready (48 kHz)" else "Off",
            if (state.aiEngineActive) NeonColors.Green else NeonColors.TextSecondary
        )
        StatRowCard("Voice Activity (AI VAD)", "$vadPercent%", NeonColors.Cyan)
        StatRowCard("Mic Input Gain", String.format(Locale.US, "%.1fx", state.micGain), Color.White)
        StatRowCard("Sample Rate", "${state.quality.sampleRate} Hz (16-bit PCM Mono)", Color.White)
        StatRowCard("Audio Bitrate", "${state.bitrateKbps} kbps (Uncompressed)", NeonColors.Purple)
        StatRowCard("Audio Frames Sent", "${state.packetsSent} frames (10ms/frame)", Color.White)
        StatRowCard("Session Duration", formatDuration(state.elapsedSeconds), Color.White)
    }
}

@Composable
private fun StatRowCard(title: String, value: String, valueColor: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = NeonColors.CardBg,
        border = BorderStroke(1.dp, NeonColors.CardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = NeonColors.TextSecondary, fontSize = 14.sp)
            Text(value, color = valueColor, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun AboutContent() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = NeonColors.CardBg,
        border = BorderStroke(1.dp, NeonColors.CardBorder)
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Phone Mic for Android", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Version 1.3.0 Final • Zero-GC + On-Device RNNoise", color = NeonColors.Cyan, fontSize = 13.sp)
            Text(
                "Studio-grade 48 kHz microphone streamer for Windows over manual Wi-Fi IP/Port (UDP with DSCP QoS) or USB Cable (ADB Reverse TCP), featuring on-device RNNoise AI noise cancellation and soft-limiting.",
                color = NeonColors.TextSecondary,
                fontSize = 13.5.sp,
                lineHeight = 20.sp
            )
            HorizontalDivider(color = Color(0xFF243066), modifier = Modifier.padding(vertical = 4.dp))
            Text("Quick Connection Guide:", color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(
                "• Wi-Fi: Enter your PC Local IP and UDP Port (default 5555) on Home screen and tap Start.\n" +
                    "• USB: Switch to USB Cable mode (default port 5556) with USB Debugging enabled.\n" +
                    "• Notification Bar: You can Mute/Resume or Stop streaming directly from the lock screen.",
                color = NeonColors.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
private fun BottomNavBar(
    currentTab: BottomTab,
    onSelectTab: (BottomTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xCC11173A),
        border = BorderStroke(1.dp, NeonColors.CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            NavBarItem("Home", Icons.Rounded.Home, currentTab == BottomTab.HOME) { onSelectTab(BottomTab.HOME) }
            NavBarItem("Stats", Icons.Rounded.BarChart, currentTab == BottomTab.STATS) { onSelectTab(BottomTab.STATS) }
            NavBarItem("About", Icons.Rounded.Info, currentTab == BottomTab.ABOUT) { onSelectTab(BottomTab.ABOUT) }
        }
    }
}

@Composable
private fun NavBarItem(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val color = if (selected) NeonColors.Purple else NeonColors.TextSecondary
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = color, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = label, color = if (selected) Color.White else color, fontSize = 11.5.sp)
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) NeonColors.Purple else Color.Transparent)
        )
    }
}

@Composable
private fun SettingsDialog(
    state: StreamState,
    onDismiss: () -> Unit,
    onSelectMode: (ConnectionMode) -> Unit,
    onSelectMicSource: (MicSourceMode) -> Unit,
    onAiStrengthChange: (Float) -> Unit,
    onMicGainChange: (Float) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onTargetIpChange: (String) -> Unit,
    onUdpPortChange: (String) -> Unit,
    onUsbPortChange: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF101638),
        titleContentColor = Color.White,
        title = { Text("Audio & Connection Settings", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Microphone Input Gain", color = NeonColors.Cyan, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Pre-Amp Boost (+ Soft Limiter)", color = NeonColors.TextSecondary, fontSize = 12.sp)
                    Text(String.format(Locale.US, "%.1fx", state.micGain), color = NeonColors.Cyan, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = state.micGain,
                    onValueChange = { onMicGainChange(it) },
                    valueRange = 0.5f..2.5f,
                    colors = SliderDefaults.colors(
                        thumbColor = NeonColors.Cyan,
                        activeTrackColor = NeonColors.Blue,
                        inactiveTrackColor = Color(0xFF232E66)
                    )
                )

                Text("AI Noise Cancel Strength (RNNoise)", color = NeonColors.Cyan, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Suppression Mix", color = NeonColors.TextSecondary, fontSize = 12.sp)
                    Text("${(state.aiNoiseStrength * 100).roundToInt()}%", color = NeonColors.Green, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = state.aiNoiseStrength,
                    onValueChange = { onAiStrengthChange(it) },
                    valueRange = 0.5f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = NeonColors.Cyan,
                        activeTrackColor = NeonColors.Purple,
                        inactiveTrackColor = Color(0xFF232E66)
                    )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onKeepScreenOnChange(!state.keepScreenOn) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Keep Screen Awake", color = Color.White, fontSize = 13.5.sp)
                    Switch(
                        checked = state.keepScreenOn,
                        onCheckedChange = onKeepScreenOnChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = NeonColors.Purple
                        )
                    )
                }

                HorizontalDivider(color = Color(0xFF253068))

                Text("Connection Mode", color = NeonColors.Cyan, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                ConnectionMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectMode(mode) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = state.connectionMode == mode,
                            onClick = { onSelectMode(mode) },
                            colors = RadioButtonDefaults.colors(selectedColor = NeonColors.Cyan)
                        )
                        Text(mode.label, color = Color.White, fontSize = 14.sp)
                    }
                }

                OutlinedTextField(
                    value = state.targetIp,
                    onValueChange = onTargetIpChange,
                    label = { Text("PC Wi-Fi IP Address") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = NeonColors.Cyan,
                        unfocusedBorderColor = NeonColors.CardBorder
                    )
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.udpPortText,
                        onValueChange = { onUdpPortChange(it.filter { c -> c.isDigit() }.take(5)) },
                        label = { Text("Wi-Fi UDP Port") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = NeonColors.Cyan,
                            unfocusedBorderColor = NeonColors.CardBorder
                        )
                    )
                    OutlinedTextField(
                        value = state.usbPortText,
                        onValueChange = { onUsbPortChange(it.filter { c -> c.isDigit() }.take(5)) },
                        label = { Text("USB TCP Port") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = NeonColors.Cyan,
                            unfocusedBorderColor = NeonColors.CardBorder
                        )
                    )
                }

                HorizontalDivider(color = Color(0xFF253068))

                Text("Microphone Input Source", color = NeonColors.Cyan, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                MicSourceMode.entries.forEach { src ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectMicSource(src) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = state.micSource == src,
                            onClick = { onSelectMicSource(src) },
                            colors = RadioButtonDefaults.colors(selectedColor = NeonColors.Purple)
                        )
                        Text(src.label, color = Color.White, fontSize = 13.5.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = NeonColors.Cyan, fontWeight = FontWeight.Bold)
            }
        }
    )
}

private fun formatDuration(totalSec: Long): String {
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}
