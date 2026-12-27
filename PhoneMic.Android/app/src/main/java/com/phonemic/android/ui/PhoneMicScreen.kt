package com.phonemic.android.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LaptopWindows
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.phonemic.android.core.AppThemeMode
import com.phonemic.android.core.AudioQuality
import com.phonemic.android.core.ConnectionMode
import com.phonemic.android.core.MicSourceMode
import com.phonemic.android.core.StreamState
import java.util.Locale
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private enum class BottomTab(val indexCode: String, val label: String) {
    HOME("01", "HOME"),
    STATS("02", "STATS"),
    ABOUT("03", "ABOUT")
}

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
    onThemeModeChange: (AppThemeMode) -> Unit,
    onFxEnabledChange: (Boolean) -> Unit,
    onSelectMode: (ConnectionMode) -> Unit,
    onSelectMicSource: (MicSourceMode) -> Unit,
    onTargetIpChange: (String) -> Unit,
    onUdpPortChange: (String) -> Unit,
    onUsbPortChange: (String) -> Unit
) {
    val palette = CyberTheme.colors
    val effectiveFx = rememberEffectiveFxEnabled(state.fxEnabled)
    var currentTab by remember { mutableStateOf(BottomTab.HOME) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showQualityMenu by remember { mutableStateOf(false) }
    var sweepTrigger by remember { mutableIntStateOf(0) }

    // Trigger Sandevistan sweep & title glitch on tab, theme, or stream state shifts
    LaunchedEffect(currentTab, state.themeMode, state.isStreaming) {
        sweepTrigger++
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CyberGridBackdrop(fxEnabled = state.fxEnabled)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            HazardStripeBar(
                height = 4.dp,
                fxEnabled = state.fxEnabled && state.isStreaming
            )

            // Header bar with >= 48dp touch targets for FX, Theme, and Settings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PhoneMicLogo(modifier = Modifier.size(42.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SYS-01 // AUDIO LINK",
                        style = CyberTypography.Eyebrow,
                        color = palette.cyan,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                    GlitchTitleText(
                        text = "PHONE MIC",
                        triggerKey = sweepTrigger,
                        fxEnabled = state.fxEnabled,
                        style = CyberTypography.HeaderTitle.copy(fontSize = 19.sp, letterSpacing = 1.2.sp),
                        primaryColor = palette.textStrong
                    )
                }

                // FX Toggle (48dp target)
                CyberUtilityButton(
                    onClick = { onFxEnabledChange(!state.fxEnabled) },
                    contentDescription = if (state.fxEnabled) "Disable Sandevistan FX" else "Enable Sandevistan FX",
                    fxEnabled = state.fxEnabled,
                    selected = state.fxEnabled
                ) {
                    Text(
                        text = "FX",
                        style = CyberTypography.MonoCode,
                        fontSize = 11.sp,
                        color = when {
                            state.fxEnabled && palette.isDark -> palette.yellowInk
                            state.fxEnabled && !palette.isDark -> palette.yellow
                            else -> palette.muted
                        },
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Spacer(modifier = Modifier.width(2.dp))

                // Theme Toggle (48dp target)
                CyberUtilityButton(
                    onClick = {
                        val next = if (state.themeMode == AppThemeMode.DARK) {
                            AppThemeMode.LIGHT
                        } else {
                            AppThemeMode.DARK
                        }
                        onThemeModeChange(next)
                    },
                    contentDescription = if (state.themeMode == AppThemeMode.DARK) {
                        "Switch to Corp Light theme"
                    } else {
                        "Switch to Night City dark theme"
                    },
                    fxEnabled = state.fxEnabled,
                    selected = false
                ) {
                    Icon(
                        imageVector = if (state.themeMode == AppThemeMode.DARK) {
                            Icons.Rounded.LightMode
                        } else {
                            Icons.Rounded.DarkMode
                        },
                        contentDescription = null,
                        tint = palette.text,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Spacer(modifier = Modifier.width(2.dp))

                // Settings Button (48dp target)
                CyberUtilityButton(
                    onClick = { showSettingsSheet = true },
                    contentDescription = "Open settings",
                    fxEnabled = state.fxEnabled,
                    selected = false
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = palette.text,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Hairline top divider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.lineStrong.copy(alpha = 0.55f))
            )

            // Main tab viewport with AnimatedContent
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        if (effectiveFx) {
                            (fadeIn(tween(CyberMotion.DURATION_FAST)) +
                                slideInHorizontally(tween(CyberMotion.DURATION_MED, easing = CyberMotion.SnapEasing)) { w ->
                                    if (forward) w / 8 else -w / 8
                                }) togetherWith
                                (fadeOut(tween(CyberMotion.DURATION_FAST)) +
                                    slideOutHorizontally(tween(CyberMotion.DURATION_FAST)) { w ->
                                        if (forward) -w / 10 else w / 10
                                    })
                        } else {
                            fadeIn(tween(90)) togetherWith fadeOut(tween(90))
                        }
                    },
                    label = "tabTransition"
                ) { tab ->
                    when (tab) {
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
            }

            // Heavy obsidian bottom HUD dock
            BottomNavBar(
                currentTab = currentTab,
                fxEnabled = state.fxEnabled,
                onSelectTab = { currentTab = it }
            )
        }

        // GPU Sandevistan diagonal sweep overlay
        SandevistanSweepOverlay(
            triggerKey = sweepTrigger,
            fxEnabled = state.fxEnabled
        )

        if (showSettingsSheet) {
            SettingsDialog(
                state = state,
                onDismiss = { showSettingsSheet = false },
                onSelectMode = onSelectMode,
                onSelectMicSource = onSelectMicSource,
                onAiStrengthChange = onAiStrengthChange,
                onMicGainChange = onMicGainChange,
                onKeepScreenOnChange = onKeepScreenOnChange,
                onThemeModeChange = onThemeModeChange,
                onFxEnabledChange = onFxEnabledChange,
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
    val palette = CyberTheme.colors
    val clipboard = LocalClipboardManager.current
    var copiedAdb by remember { mutableStateOf(false) }

    LaunchedEffect(copiedAdb) {
        if (copiedAdb) {
            delay(1800)
            copiedAdb = false
        }
    }

    val panelShape = remember { ChamferShape.diag(ChamferTokens.Md) }
    val controlShape = remember { ChamferShape.diag(ChamferTokens.Sm) }

    val statusColor = when {
        state.errorMessage != null -> palette.crimson
        state.isPaused -> palette.crimson
        state.isConnected -> palette.lime
        state.isStreaming -> palette.cyan
        else -> palette.muted
    }

    val statusTitleColor = when {
        state.errorMessage != null -> palette.crimson
        state.isPaused -> palette.crimson
        state.isConnected -> palette.lime
        state.isStreaming -> palette.cyan
        else -> palette.textStrong
    }

    val statusTagText = when {
        state.errorMessage != null -> "ERR"
        state.isPaused -> "MUTED"
        state.isConnected -> "LIVE"
        state.isStreaming -> "LINKING"
        else -> "READY"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Compact status rail
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .chamferSurface(
                    shape = panelShape,
                    backgroundColor = palette.panel,
                    borderColor = if (state.isConnected) palette.lime else palette.lineStrong,
                    borderWidth = 1.dp,
                    cornerNotchColor = if (state.isConnected) palette.lime else if (state.errorMessage != null) palette.crimson else null,
                    notchSize = 6.dp
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Vertical LED indicator bar
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(34.dp)
                    .background(statusColor)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = state.statusTitle.uppercase(),
                        style = CyberTypography.SectionTitle.copy(fontSize = 14.5.sp),
                        color = statusTitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    HudStatusPill(
                        text = statusTagText,
                        fgColor = when {
                            state.errorMessage != null || state.isPaused -> palette.crimsonInk
                            state.isConnected -> palette.limeInk
                            state.isStreaming -> palette.cyanInk
                            else -> palette.yellow
                        },
                        bgColor = when {
                            state.errorMessage != null || state.isPaused -> palette.crimson
                            state.isConnected -> palette.lime
                            state.isStreaming -> palette.cyan
                            palette.isDark -> palette.yellowSoft
                            else -> palette.yellowSurfaceDark
                        },
                        borderColor = when {
                            state.errorMessage != null || state.isPaused -> palette.crimson
                            state.isConnected -> palette.lime
                            state.isStreaming -> palette.cyan
                            palette.isDark -> palette.yellow
                            else -> palette.yellowSurfaceDark
                        }
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = state.statusSubtitle,
                    style = CyberTypography.MonoCode.copy(
                        fontWeight = FontWeight.Normal,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.2.sp
                    ),
                    color = palette.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(palette.lineStrong.copy(alpha = 0.5f))
            )
            Spacer(modifier = Modifier.width(10.dp))

            Box(contentAlignment = Alignment.BottomEnd) {
                Icon(
                    imageVector = Icons.Rounded.LaptopWindows,
                    contentDescription = "PC link status",
                    tint = if (state.isConnected) palette.cyan else palette.muted,
                    modifier = Modifier.size(26.dp)
                )
                if (state.isConnected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = palette.lime,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        // Animated error banner (WCAG verified high contrast on elevated/soft tint)
        AnimatedVisibility(
            visible = state.errorMessage != null,
            enter = fadeIn(tween(CyberMotion.DURATION_FAST)) + expandVertically(tween(CyberMotion.DURATION_MED)),
            exit = fadeOut(tween(CyberMotion.DURATION_FAST)) + shrinkVertically(tween(CyberMotion.DURATION_FAST)),
            label = "errorBannerVisibility"
        ) {
            state.errorMessage?.let { err ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .chamferSurface(
                            shape = controlShape,
                            backgroundColor = palette.crimson,
                            borderColor = palette.crimson,
                            borderWidth = 1.dp
                        )
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = "Error",
                        tint = palette.crimsonInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = err,
                        style = CyberTypography.MonoCode.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.2.sp
                        ),
                        color = palette.crimsonInk,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Transport selector & endpoint inputs
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .chamferSurface(
                    shape = panelShape,
                    backgroundColor = palette.panel,
                    borderColor = palette.lineStrong,
                    borderWidth = 1.dp
                )
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModeChip(
                    code = "01",
                    label = "WI-FI",
                    icon = Icons.Rounded.Wifi,
                    selected = state.connectionMode == ConnectionMode.WIFI,
                    enabled = !state.isStreaming,
                    fxEnabled = state.fxEnabled,
                    modifier = Modifier.weight(1f)
                ) { onSelectMode(ConnectionMode.WIFI) }

                ModeChip(
                    code = "02",
                    label = "USB",
                    icon = Icons.Rounded.Usb,
                    selected = state.connectionMode == ConnectionMode.USB,
                    enabled = !state.isStreaming,
                    fxEnabled = state.fxEnabled,
                    modifier = Modifier.weight(1f)
                ) { onSelectMode(ConnectionMode.USB) }
            }

            Spacer(modifier = Modifier.height(10.dp))

            AnimatedContent(
                targetState = state.connectionMode,
                transitionSpec = {
                    fadeIn(tween(CyberMotion.DURATION_FAST)) togetherWith fadeOut(tween(CyberMotion.DURATION_FAST))
                },
                label = "transportPanelSwitch"
            ) { mode ->
                if (mode == ConnectionMode.WIFI) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.targetIp,
                            onValueChange = onTargetIpChange,
                            enabled = !state.isStreaming,
                            label = {
                                Text("PC IP ADDRESS", style = CyberTypography.MonoCode.copy(fontSize = 10.sp))
                            },
                            placeholder = {
                                Text("192.168.1.100", style = CyberTypography.MonoInput)
                            },
                            textStyle = CyberTypography.MonoInput,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            modifier = Modifier.weight(1.65f),
                            shape = controlShape,
                            colors = cyberTextFieldColors(palette)
                        )

                        OutlinedTextField(
                            value = state.udpPortText,
                            onValueChange = { input ->
                                onUdpPortChange(input.filter { it.isDigit() }.take(5))
                            },
                            enabled = !state.isStreaming,
                            label = {
                                Text("PORT", style = CyberTypography.MonoCode.copy(fontSize = 10.sp))
                            },
                            placeholder = {
                                Text("5555", style = CyberTypography.MonoInput)
                            },
                            textStyle = CyberTypography.MonoInput,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.85f),
                            shape = controlShape,
                            colors = cyberTextFieldColors(palette)
                        )
                    }
                } else {
                    val adbCmd = "adb reverse tcp:${state.parsedUsbPort} tcp:${state.parsedUsbPort}"
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1.45f)) {
                                Text(
                                    text = "ADB REVERSE TUNNEL",
                                    style = CyberTypography.SectionTitle.copy(fontSize = 12.sp),
                                    color = palette.textStrong
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Enable USB Debugging and connect cable.",
                                    style = CyberTypography.MonoCode.copy(
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.2.sp
                                    ),
                                    color = palette.muted
                                )
                            }
                            OutlinedTextField(
                                value = state.usbPortText,
                                onValueChange = { input ->
                                    onUsbPortChange(input.filter { it.isDigit() }.take(5))
                                },
                                enabled = !state.isStreaming,
                                label = {
                                    Text("USB PORT", style = CyberTypography.MonoCode.copy(fontSize = 9.5.sp))
                                },
                                textStyle = CyberTypography.MonoInput,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(0.95f),
                                shape = controlShape,
                                colors = cyberTextFieldColors(palette)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .chamferSurface(
                                    shape = controlShape,
                                    backgroundColor = palette.panelElev,
                                    borderColor = palette.lineStrong,
                                    borderWidth = 1.dp
                                )
                                .padding(start = 10.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = adbCmd,
                                style = CyberTypography.MonoCode.copy(
                                    fontSize = 10.5.sp,
                                    letterSpacing = 0.2.sp
                                ),
                                color = palette.cyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            val copyInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .width(48.dp)
                                    .cyberPressScale(copyInteraction, fxEnabled = state.fxEnabled)
                                    .clickable(
                                        interactionSource = copyInteraction,
                                        indication = LocalIndication.current,
                                        role = Role.Button
                                    ) {
                                        clipboard.setText(AnnotatedString(adbCmd))
                                        copiedAdb = true
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (copiedAdb) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                    contentDescription = if (copiedAdb) "Command copied" else "Copy ADB command",
                                    tint = if (copiedAdb) palette.lime else palette.text,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Hero reactor flanked by dual segmented waveforms
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            CyberSideWaveform(
                level = state.micLevel,
                isActive = state.isConnected && !state.isPaused,
                isRightSide = false,
                fxEnabled = state.fxEnabled,
                modifier = Modifier
                    .weight(1f)
                    .height(82.dp)
                    .padding(end = 8.dp)
            )

            CyberMicReactor(
                isStreaming = state.isStreaming,
                isConnected = state.isConnected,
                isPaused = state.isPaused,
                hasError = state.errorMessage != null,
                micLevel = state.micLevel,
                fxEnabled = state.fxEnabled,
                onClick = onToggleStartStop
            )

            CyberSideWaveform(
                level = state.micLevel,
                isActive = state.isConnected && !state.isPaused,
                isRightSide = true,
                fxEnabled = state.fxEnabled,
                modifier = Modifier
                    .weight(1f)
                    .height(82.dp)
                    .padding(start = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // VU-01 telemetry header + 20-segment VU meter
        val levelPercent = (state.micLevel * 100).roundToInt().coerceIn(0, 100)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Equalizer,
                    contentDescription = null,
                    tint = palette.cyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "VU-01 MIC LEVEL",
                    style = CyberTypography.MonoCode.copy(fontSize = 11.5.sp),
                    color = palette.text
                )
            }
            Text(
                text = String.format(Locale.US, "%03d%%", levelPercent),
                style = CyberTypography.MonoReadout,
                color = when {
                    levelPercent >= 85 -> palette.crimson
                    levelPercent >= 65 && palette.isDark -> palette.yellow
                    else -> palette.textStrong
                }
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        CyberVuMeter20(
            level = state.micLevel,
            isActive = state.isStreaming && !state.isPaused,
            fxEnabled = state.fxEnabled
        )

        Spacer(modifier = Modifier.height(12.dp))

        // DSP-02 Audio Quality Picker
        Box(modifier = Modifier.fillMaxWidth()) {
            val qualityInteraction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .cyberPressScale(qualityInteraction, fxEnabled = state.fxEnabled, pressedScale = 0.985f)
                    .chamferSurface(
                        shape = panelShape,
                        backgroundColor = palette.panel,
                        borderColor = palette.lineStrong,
                        borderWidth = 1.dp
                    )
                    .clickable(
                        interactionSource = qualityInteraction,
                        indication = LocalIndication.current,
                        role = Role.Button
                    ) { onShowQualityMenuChange(true) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = palette.cyan,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DSP-02 AUDIO QUALITY",
                        style = CyberTypography.MonoCode.copy(fontSize = 10.sp),
                        color = palette.muted
                    )
                    Text(
                        text = state.quality.shortLabel.uppercase(),
                        style = CyberTypography.SectionTitle.copy(fontSize = 15.sp),
                        color = palette.textStrong
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Select audio quality",
                    tint = palette.text
                )
            }

            DropdownMenu(
                expanded = showQualityMenu,
                onDismissRequest = { onShowQualityMenuChange(false) },
                shape = ChamferShape.diag(ChamferTokens.Sm),
                containerColor = palette.panelElev,
                border = BorderStroke(1.dp, palette.lineStrong)
            ) {
                AudioQuality.entries.forEach { q ->
                    val selected = q == state.quality
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = q.label.uppercase(),
                                style = CyberTypography.MonoCode.copy(
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) palette.cyan else palette.text
                            )
                        },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = palette.cyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else {
                            null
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

        // AI-03 Noise Cancel toggle card
        val is48k = state.quality == AudioQuality.HIGH
        val aiActive = state.aiNoiseCancelEnabled && is48k
        val aiBorderColor by animateColorAsState(
            targetValue = if (aiActive) palette.cyan else palette.lineStrong,
            animationSpec = tween(durationMillis = CyberMotion.DURATION_FAST),
            label = "aiCardBorder"
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .chamferSurface(
                    shape = panelShape,
                    backgroundColor = palette.panel,
                    borderColor = aiBorderColor,
                    borderWidth = 1.dp,
                    cornerNotchColor = if (aiActive) palette.cyan else null,
                    notchSize = 6.dp
                )
                .clickable(role = Role.Switch) { onToggleAiNoiseCancel(!state.aiNoiseCancelEnabled) }
                .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = if (aiActive) palette.cyan else palette.muted,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AI-03 NOISE CANCEL",
                    style = CyberTypography.SectionTitle.copy(fontSize = 13.5.sp),
                    color = palette.textStrong
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when {
                        aiActive -> "RNNOISE // 48K // MIX ${(state.aiNoiseStrength * 100).roundToInt()}%"
                        !is48k && state.aiNoiseCancelEnabled -> "AUTO-SWITCHES TO 48 KHZ"
                        else -> "OFF // RAW STUDIO AUDIO"
                    },
                    style = CyberTypography.MonoCode.copy(fontSize = 10.sp, letterSpacing = 0.4.sp),
                    color = if (aiActive) palette.lime else palette.muted
                )
            }
            CyberHudToggle(
                checked = state.aiNoiseCancelEnabled,
                onCheckedChange = onToggleAiNoiseCancel,
                fxEnabled = state.fxEnabled,
                contentDescriptionText = "Toggle AI noise cancellation"
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Tactical control deck
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TacticalDeckButton(
                icon = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                label = if (state.isPaused) "RESUME" else "PAUSE",
                bgColor = palette.panelElev,
                fgColor = if (state.isStreaming) palette.textStrong else palette.muted,
                borderColor = palette.lineStrong,
                enabled = state.isStreaming,
                fxEnabled = state.fxEnabled,
                modifier = Modifier.weight(1f),
                onClick = onTogglePause
            )

            TacticalDeckButton(
                icon = if (state.isStreaming) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                label = if (state.isStreaming) "STOP" else "START",
                bgColor = if (state.isStreaming) palette.crimson else palette.yellow,
                fgColor = if (state.isStreaming) palette.crimsonInk else palette.yellowInk,
                borderColor = if (state.isStreaming) palette.crimson else if (palette.isDark) palette.yellow else palette.yellowSurfaceDark,
                enabled = true,
                fxEnabled = state.fxEnabled,
                isPrimary = true,
                modifier = Modifier.weight(1.35f),
                onClick = onToggleStartStop
            )

            TacticalDeckButton(
                icon = Icons.Rounded.Tune,
                label = "CONFIG",
                bgColor = palette.panelElev,
                fgColor = palette.textStrong,
                borderColor = palette.lineStrong,
                enabled = true,
                fxEnabled = state.fxEnabled,
                modifier = Modifier.weight(1f),
                onClick = onOpenSettings
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun ModeChip(
    code: String,
    label: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    fxEnabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = CyberTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val shape = remember { ChamferShape.diag(ChamferTokens.Sm) }

    val bg by animateColorAsState(
        targetValue = when {
            selected && palette.isDark -> palette.yellow
            selected && !palette.isDark -> palette.yellowSurfaceDark
            else -> palette.panelElev
        },
        animationSpec = tween(durationMillis = CyberMotion.DURATION_FAST),
        label = "modeChipBg"
    )
    val fg = when {
        selected && palette.isDark -> palette.yellowInk
        selected && !palette.isDark -> palette.yellow
        else -> palette.muted
    }
    val border = when {
        selected && palette.isDark -> palette.yellow
        selected && !palette.isDark -> palette.yellowSurfaceDark
        else -> palette.lineStrong
    }

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .cyberPressScale(interactionSource, enabled = enabled, fxEnabled = fxEnabled, pressedScale = 0.96f)
            .chamferSurface(
                shape = shape,
                backgroundColor = bg,
                borderColor = border,
                borderWidth = 1.dp
            )
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = code,
            style = CyberTypography.MonoCode.copy(fontSize = 10.5.sp),
            color = fg.copy(alpha = if (selected) 1f else 0.78f),
            maxLines = 1,
            softWrap = false
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = CyberTypography.SectionTitle.copy(fontSize = 12.5.sp),
            color = fg,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun TacticalDeckButton(
    icon: ImageVector,
    label: String,
    bgColor: Color,
    fgColor: Color,
    borderColor: Color,
    enabled: Boolean,
    fxEnabled: Boolean,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = remember { ChamferShape.diag(ChamferTokens.Btn) }
    val actualAlpha = if (enabled) 1f else 0.5f

    Row(
        modifier = modifier
            .height(if (isPrimary) 54.dp else 50.dp)
            .cyberPressScale(interactionSource, enabled = enabled, fxEnabled = fxEnabled, pressedScale = 0.95f)
            .chamferSurface(
                shape = shape,
                backgroundColor = bgColor.copy(alpha = actualAlpha),
                borderColor = borderColor.copy(alpha = actualAlpha),
                borderWidth = if (isPrimary) 1.5.dp else 1.dp,
                cornerNotchColor = if (isPrimary) fgColor.copy(alpha = 0.35f) else null,
                notchSize = 6.dp
            )
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fgColor.copy(alpha = actualAlpha),
            modifier = Modifier.size(if (isPrimary) 22.dp else 18.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = CyberTypography.SectionTitle.copy(
                fontSize = if (isPrimary) 13.5.sp else 11.5.sp,
                letterSpacing = 0.9.sp
            ),
            color = fgColor.copy(alpha = actualAlpha),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun StatsContent(state: StreamState) {
    val palette = CyberTheme.colors
    val vadPercent = (state.aiSpeechProbability * 100).roundToInt().coerceIn(0, 100)
    val endpoint = state.connectedHostName.ifBlank {
        if (state.connectionMode == ConnectionMode.USB) {
            "127.0.0.1:${state.parsedUsbPort} (ADB)"
        } else {
            "${state.targetIp}:${state.parsedUdpPort}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HudSectionHeader(code = "DIAG", title = "Live Stream Diagnostics")

        StatRowCard("LINK-01", "Transport", state.activeTransport.uppercase(), palette.cyan)
        StatRowCard("HOST-02", "Endpoint", endpoint, palette.lime)
        StatRowCard(
            "AI-03",
            "RNNoise Status",
            when {
                state.aiEngineActive -> "ACTIVE // ON-DEVICE"
                state.aiNoiseCancelEnabled -> "READY // 48 KHZ"
                else -> "OFF"
            },
            if (state.aiEngineActive) palette.lime else palette.muted
        )

        // VAD-04 with mini segmented bar
        val cardShape = remember { ChamferShape.diag(ChamferTokens.Sm) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .chamferSurface(
                    shape = cardShape,
                    backgroundColor = palette.panel,
                    borderColor = palette.lineStrong,
                    borderWidth = 1.dp
                )
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "VAD-04",
                        style = CyberTypography.MonoCode,
                        color = palette.cyan
                    )
                    Text(
                        text = "Voice Activity",
                        style = CyberTypography.Body.copy(fontSize = 13.sp),
                        color = palette.muted
                    )
                }
                Text(
                    text = String.format(Locale.US, "%03d%%", vadPercent),
                    style = CyberTypography.MonoCode.copy(fontSize = 13.sp),
                    color = if (vadPercent >= 50) palette.lime else palette.textStrong
                )
            }
            VadMiniBar(
                fraction = state.aiSpeechProbability.coerceIn(0f, 1f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
            )
        }

        StatRowCard("AMP-05", "Mic Gain", String.format(Locale.US, "%.1fx", state.micGain), palette.textStrong)
        StatRowCard("PCM-06", "Sample Rate", "${state.quality.sampleRate} Hz // 16-BIT", palette.textStrong)
        StatRowCard("BW-07", "Bitrate", "${state.bitrateKbps} kbps // PCM", palette.cyan)
        StatRowCard("PKT-08", "Frames Sent", "${state.packetsSent} // 10ms", palette.textStrong)
        StatRowCard("TIME-09", "Session Duration", formatDuration(state.elapsedSeconds), palette.textStrong)
    }
}

@Composable
private fun VadMiniBar(fraction: Float, modifier: Modifier = Modifier) {
    val palette = CyberTheme.colors
    Spacer(
        modifier = modifier.drawWithCache {
            val segs = 12
            val gap = 3.dp.toPx()
            val segW = ((size.width - gap * (segs - 1)) / segs).coerceAtLeast(2f)
            val segH = size.height
            val litColor = palette.lime
            val warnColor = palette.cyan
            val offColor = palette.vuInactive

            onDrawBehind {
                val lit = (fraction * segs).roundToInt().coerceIn(0, segs)
                for (i in 0 until segs) {
                    val x = i * (segW + gap)
                    val color = when {
                        i >= lit -> offColor
                        i >= 8 -> litColor
                        else -> warnColor
                    }
                    drawRect(color = color, topLeft = Offset(x, 0f), size = Size(segW, segH))
                }
            }
        }
    )
}

@Composable
private fun StatRowCard(code: String, label: String, value: String, valueColor: Color) {
    val palette = CyberTheme.colors
    val shape = remember { ChamferShape.diag(ChamferTokens.Sm) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .chamferSurface(
                shape = shape,
                backgroundColor = palette.panel,
                borderColor = palette.lineStrong,
                borderWidth = 1.dp
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Text(
                text = code,
                style = CyberTypography.MonoCode,
                color = palette.cyan,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = label,
                style = CyberTypography.Body.copy(fontSize = 13.sp),
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = CyberTypography.MonoCode.copy(fontSize = 12.sp),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AboutContent() {
    val palette = CyberTheme.colors
    val panelShape = remember { ChamferShape.diag(ChamferTokens.Md) }
    val chipShape = remember { ChamferShape.diag(ChamferTokens.Sm) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HudSectionHeader(code = "INFO", title = "System Dossier")

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .chamferSurface(
                    shape = panelShape,
                    backgroundColor = palette.panel,
                    borderColor = palette.lineStrong,
                    borderWidth = 1.dp,
                    cornerNotchColor = palette.yellow,
                    notchSize = 7.dp
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PHONE MIC ANDROID",
                    style = CyberTypography.HeaderTitle.copy(fontSize = 17.sp, letterSpacing = 1.1.sp),
                    color = palette.textStrong
                )
                HudStatusPill(
                    text = "v1.3.0",
                    fgColor = palette.yellowInk,
                    bgColor = palette.yellow,
                    borderColor = if (palette.isDark) palette.yellow else palette.yellowSurfaceDark
                )
            }

            Text(
                text = "Studio-grade 48 kHz microphone streamer for Windows over manual Wi-Fi IP/Port (UDP with DSCP QoS) or USB Cable (ADB Reverse TCP), with on-device RNNoise AI noise cancellation and soft-limiting.",
                style = CyberTypography.Body,
                color = palette.muted
            )

            // Specs 2x2 grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpecCell("SAMPLE RATE", "48 kHz", chipShape, Modifier.weight(1f))
                SpecCell("FRAME SIZE", "10 ms", chipShape, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpecCell("DSP ENGINE", "RNNoise", chipShape, Modifier.weight(1f))
                SpecCell("TRANSPORT", "UDP / ADB", chipShape, Modifier.weight(1f))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .chamferSurface(
                    shape = panelShape,
                    backgroundColor = palette.panel,
                    borderColor = palette.lineStrong,
                    borderWidth = 1.dp
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "CONNECTION PROTOCOL",
                style = CyberTypography.SectionTitle,
                color = palette.textStrong
            )
            ProtocolStep(
                num = "01",
                title = "Wi-Fi UDP Link",
                detail = "Enter your PC Local IP and UDP Port (default 5555) on Home, then tap START."
            )
            ProtocolStep(
                num = "02",
                title = "USB ADB Reverse",
                detail = "Switch to 02 USB (default port 5556) with USB Debugging enabled on your device."
            )
            ProtocolStep(
                num = "03",
                title = "Foreground Control",
                detail = "Mute, resume, or stop streaming directly from the lock screen notification bar."
            )
        }
    }
}

@Composable
private fun SpecCell(label: String, value: String, shape: ChamferShape, modifier: Modifier = Modifier) {
    val palette = CyberTheme.colors
    Column(
        modifier = modifier
            .chamferSurface(
                shape = shape,
                backgroundColor = palette.panelElev,
                borderColor = palette.lineStrong,
                borderWidth = 1.dp
            )
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            style = CyberTypography.MonoCode.copy(fontSize = 9.5.sp),
            color = palette.muted,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = CyberTypography.MonoCode.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
            color = palette.cyan,
            maxLines = 1
        )
    }
}

@Composable
private fun ProtocolStep(num: String, title: String, detail: String) {
    val palette = CyberTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        HudStatusPill(
            text = num,
            fgColor = palette.yellow,
            bgColor = if (palette.isDark) palette.yellowSoft else palette.yellowSurfaceDark,
            borderColor = if (palette.isDark) palette.yellow.copy(alpha = 0.6f) else palette.yellowSurfaceDark
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title.uppercase(),
                style = CyberTypography.SectionTitle.copy(fontSize = 12.sp),
                color = palette.textStrong
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = detail,
                style = CyberTypography.Body.copy(fontSize = 12.5.sp),
                color = palette.muted
            )
        }
    }
}

/**
 * Heavy obsidian HUD bottom navigation dock (always dark chrome for Edgerunners
 * contrast in both Night City and Corp Light themes).
 */
@Composable
private fun BottomNavBar(
    currentTab: BottomTab,
    fxEnabled: Boolean,
    onSelectTab: (BottomTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = CyberTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.sidebar)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.sidebarStrong)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NavBarItem(
                code = BottomTab.HOME.indexCode,
                label = BottomTab.HOME.label,
                icon = Icons.Rounded.Home,
                selected = currentTab == BottomTab.HOME,
                fxEnabled = fxEnabled,
                modifier = Modifier.weight(1f)
            ) { onSelectTab(BottomTab.HOME) }

            NavBarItem(
                code = BottomTab.STATS.indexCode,
                label = BottomTab.STATS.label,
                icon = Icons.Rounded.BarChart,
                selected = currentTab == BottomTab.STATS,
                fxEnabled = fxEnabled,
                modifier = Modifier.weight(1f)
            ) { onSelectTab(BottomTab.STATS) }

            NavBarItem(
                code = BottomTab.ABOUT.indexCode,
                label = BottomTab.ABOUT.label,
                icon = Icons.Rounded.Info,
                selected = currentTab == BottomTab.ABOUT,
                fxEnabled = fxEnabled,
                modifier = Modifier.weight(1f)
            ) { onSelectTab(BottomTab.ABOUT) }
        }
    }
}

@Composable
private fun NavBarItem(
    code: String,
    label: String,
    icon: ImageVector,
    selected: Boolean,
    fxEnabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = CyberTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val shape = remember { ChamferShape.diag(ChamferTokens.Sm) }

    val fgColor by animateColorAsState(
        targetValue = if (selected) palette.yellow else palette.sidebarMuted,
        animationSpec = tween(durationMillis = CyberMotion.DURATION_FAST),
        label = "navItemFg"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) Color(0x1FFCEE0A) else Color.Transparent,
        animationSpec = tween(durationMillis = CyberMotion.DURATION_FAST),
        label = "navItemBg"
    )

    Column(
        modifier = modifier
            .heightIn(min = 50.dp)
            .cyberPressScale(interactionSource, fxEnabled = fxEnabled, pressedScale = 0.95f)
            .chamferSurface(
                shape = shape,
                backgroundColor = bgColor,
                borderColor = if (selected) palette.yellow else Color.Transparent,
                borderWidth = 1.dp
            )
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = code,
                style = CyberTypography.MonoCode.copy(fontSize = 9.5.sp),
                color = fgColor,
                maxLines = 1,
                softWrap = false
            )
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fgColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = CyberTypography.SectionTitle.copy(fontSize = 11.sp, letterSpacing = 0.9.sp),
            color = if (selected) palette.yellow else palette.sidebarText,
            maxLines = 1,
            softWrap = false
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
    onThemeModeChange: (AppThemeMode) -> Unit,
    onFxEnabledChange: (Boolean) -> Unit,
    onTargetIpChange: (String) -> Unit,
    onUdpPortChange: (String) -> Unit,
    onUsbPortChange: (String) -> Unit
) {
    val palette = CyberTheme.colors
    val modalShape = remember { ChamferShape.diag(ChamferTokens.Md) }
    val controlShape = remember { ChamferShape.diag(ChamferTokens.Sm) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .chamferSurface(
                    shape = modalShape,
                    backgroundColor = palette.panel,
                    borderColor = palette.lineStrong,
                    borderWidth = 1.dp,
                    cornerNotchColor = palette.yellow,
                    notchSize = 7.dp
                )
        ) {
            HazardStripeBar(height = 4.dp, fxEnabled = false)

            // Modal header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CFG-01 // SYSTEM CONFIG",
                        style = CyberTypography.Eyebrow,
                        color = palette.cyan
                    )
                    Text(
                        text = "AUDIO & HUD SETTINGS",
                        style = CyberTypography.SectionTitle.copy(fontSize = 16.sp),
                        color = palette.textStrong
                    )
                }
                CyberUtilityButton(
                    onClick = onDismiss,
                    contentDescription = "Close settings",
                    fxEnabled = state.fxEnabled
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = palette.text,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider(color = palette.lineStrong.copy(alpha = 0.5f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // AMP-01 Microphone Input Gain
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AMP-01 MIC INPUT GAIN",
                            style = CyberTypography.MonoCode,
                            color = palette.cyan
                        )
                        Text(
                            text = String.format(Locale.US, "%.1fx", state.micGain),
                            style = CyberTypography.MonoCode.copy(fontSize = 13.sp),
                            color = palette.textStrong
                        )
                    }
                    Text(
                        text = "Pre-amp boost with soft limiter",
                        style = CyberTypography.Body.copy(fontSize = 12.sp),
                        color = palette.muted
                    )
                    Slider(
                        value = state.micGain,
                        onValueChange = onMicGainChange,
                        valueRange = 0.5f..2.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = if (state.micGain >= 2.0f && palette.isDark) palette.yellow else palette.cyan,
                            activeTrackColor = palette.cyan,
                            inactiveTrackColor = palette.vuInactive
                        )
                    )
                }

                // AI-02 RNNoise Strength
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AI-02 NOISE SUPPRESSION",
                            style = CyberTypography.MonoCode,
                            color = palette.cyan
                        )
                        Text(
                            text = "${(state.aiNoiseStrength * 100).roundToInt()}%",
                            style = CyberTypography.MonoCode.copy(fontSize = 13.sp),
                            color = palette.lime
                        )
                    }
                    Text(
                        text = "RNNoise wet/dry mix",
                        style = CyberTypography.Body.copy(fontSize = 12.sp),
                        color = palette.muted
                    )
                    Slider(
                        value = state.aiNoiseStrength,
                        onValueChange = onAiStrengthChange,
                        valueRange = 0.5f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.lime,
                            activeTrackColor = palette.lime,
                            inactiveTrackColor = palette.vuInactive
                        )
                    )
                }

                HorizontalDivider(color = palette.line)

                // SYS-03 Keep Screen Awake
                SettingsToggleRow(
                    code = "SYS-03",
                    title = "Keep Screen Awake",
                    subtitle = "Prevent sleep during live mic sessions",
                    checked = state.keepScreenOn,
                    fxEnabled = state.fxEnabled,
                    onCheckedChange = onKeepScreenOnChange
                )

                // HUD-04 Theme Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "HUD-04 INTERFACE THEME",
                        style = CyberTypography.MonoCode,
                        color = palette.cyan
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            val selected = state.themeMode == mode
                            val bg = when {
                                selected && palette.isDark -> palette.yellow
                                selected && !palette.isDark -> palette.yellowSurfaceDark
                                else -> palette.panelElev
                            }
                            val fg = when {
                                selected && palette.isDark -> palette.yellowInk
                                selected && !palette.isDark -> palette.yellow
                                else -> palette.text
                            }
                            val border = when {
                                selected && palette.isDark -> palette.yellow
                                selected && !palette.isDark -> palette.yellowSurfaceDark
                                else -> palette.lineStrong
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .chamferSurface(
                                        shape = controlShape,
                                        backgroundColor = bg,
                                        borderColor = border,
                                        borderWidth = 1.dp
                                    )
                                    .clickable(role = Role.RadioButton) { onThemeModeChange(mode) }
                                    .padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = mode.label.uppercase(),
                                    style = CyberTypography.MonoCode.copy(fontSize = 11.sp),
                                    color = fg,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // FX-05 Sandevistan FX Toggle
                SettingsToggleRow(
                    code = "FX-05",
                    title = "Sandevistan FX",
                    subtitle = "Grid drift, sweep bursts, title glitch",
                    checked = state.fxEnabled,
                    fxEnabled = state.fxEnabled,
                    onCheckedChange = onFxEnabledChange
                )

                HorizontalDivider(color = palette.line)

                // NET-06 Connection Mode
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "NET-06 CONNECTION MODE",
                        style = CyberTypography.MonoCode,
                        color = palette.cyan
                    )
                    ConnectionMode.entries.forEach { mode ->
                        SettingsRadioRow(
                            label = mode.label,
                            selected = state.connectionMode == mode,
                            shape = controlShape,
                            onClick = { onSelectMode(mode) }
                        )
                    }
                }

                OutlinedTextField(
                    value = state.targetIp,
                    onValueChange = onTargetIpChange,
                    label = { Text("PC WI-FI IP ADDRESS", style = CyberTypography.MonoCode.copy(fontSize = 10.sp)) },
                    textStyle = CyberTypography.MonoInput,
                    singleLine = true,
                    shape = controlShape,
                    modifier = Modifier.fillMaxWidth(),
                    colors = cyberTextFieldColors(palette)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.udpPortText,
                        onValueChange = { onUdpPortChange(it.filter { c -> c.isDigit() }.take(5)) },
                        label = { Text("UDP PORT", style = CyberTypography.MonoCode.copy(fontSize = 10.sp)) },
                        textStyle = CyberTypography.MonoInput,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = controlShape,
                        modifier = Modifier.weight(1f),
                        colors = cyberTextFieldColors(palette)
                    )
                    OutlinedTextField(
                        value = state.usbPortText,
                        onValueChange = { onUsbPortChange(it.filter { c -> c.isDigit() }.take(5)) },
                        label = { Text("USB PORT", style = CyberTypography.MonoCode.copy(fontSize = 10.sp)) },
                        textStyle = CyberTypography.MonoInput,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = controlShape,
                        modifier = Modifier.weight(1f),
                        colors = cyberTextFieldColors(palette)
                    )
                }

                HorizontalDivider(color = palette.line)

                // MIC-07 Input Source
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "MIC-07 INPUT SOURCE",
                        style = CyberTypography.MonoCode,
                        color = palette.cyan
                    )
                    MicSourceMode.entries.forEach { src ->
                        SettingsRadioRow(
                            label = src.label,
                            selected = state.micSource == src,
                            shape = controlShape,
                            onClick = { onSelectMicSource(src) }
                        )
                    }
                }
            }

            HorizontalDivider(color = palette.lineStrong.copy(alpha = 0.5f))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                TacticalDeckButton(
                    icon = Icons.Rounded.Check,
                    label = "DONE",
                    bgColor = palette.yellow,
                    fgColor = palette.yellowInk,
                    borderColor = if (palette.isDark) palette.yellow else palette.yellowSurfaceDark,
                    enabled = true,
                    fxEnabled = state.fxEnabled,
                    isPrimary = true,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onDismiss
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    code: String,
    title: String,
    subtitle: String,
    checked: Boolean,
    fxEnabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = CyberTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = code,
                    style = CyberTypography.MonoCode.copy(fontSize = 10.sp),
                    color = palette.cyan
                )
                Text(
                    text = title.uppercase(),
                    style = CyberTypography.SectionTitle.copy(fontSize = 12.5.sp),
                    color = palette.textStrong
                )
            }
            Text(
                text = subtitle,
                style = CyberTypography.Body.copy(fontSize = 11.5.sp),
                color = palette.muted
            )
        }
        CyberHudToggle(
            checked = checked,
            onCheckedChange = onCheckedChange,
            fxEnabled = fxEnabled,
            contentDescriptionText = "Toggle $title"
        )
    }
}

@Composable
private fun SettingsRadioRow(
    label: String,
    selected: Boolean,
    shape: ChamferShape,
    onClick: () -> Unit
) {
    val palette = CyberTheme.colors
    val border = if (selected) palette.cyan else palette.lineStrong
    val bg = if (selected) palette.cyanSoft else palette.panelElev

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .chamferSurface(
                shape = shape,
                backgroundColor = bg,
                borderColor = border,
                borderWidth = 1.dp
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .border(1.5.dp, if (selected) palette.cyan else palette.muted)
                .padding(3.dp)
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.cyan)
                )
            }
        }
        Text(
            text = label,
            style = CyberTypography.Body.copy(
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) palette.textStrong else palette.text
        )
    }
}

@Composable
private fun cyberTextFieldColors(palette: CyberPalette) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = palette.textStrong,
    unfocusedTextColor = palette.text,
    disabledTextColor = palette.muted,
    focusedContainerColor = palette.panelElev,
    unfocusedContainerColor = palette.panelElev,
    disabledContainerColor = palette.panel,
    focusedBorderColor = palette.cyan,
    unfocusedBorderColor = palette.lineStrong,
    disabledBorderColor = palette.line,
    focusedLabelColor = palette.cyan,
    unfocusedLabelColor = palette.muted,
    disabledLabelColor = palette.muted,
    cursorColor = palette.cyan
)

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
