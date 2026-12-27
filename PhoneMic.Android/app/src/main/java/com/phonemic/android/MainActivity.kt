package com.phonemic.android

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.phonemic.android.core.AppThemeMode
import com.phonemic.android.core.AudioQuality
import com.phonemic.android.core.SettingsStore
import com.phonemic.android.core.StreamStateHolder
import com.phonemic.android.service.MicStreamService
import com.phonemic.android.ui.PhoneMicCyberTheme
import com.phonemic.android.ui.PhoneMicScreen

class MainActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val micGranted = results[Manifest.permission.RECORD_AUDIO] == true
        if (micGranted) {
            sendServiceAction(MicStreamService.ACTION_START)
        } else {
            StreamStateHolder.update {
                it.copy(
                    statusTitle = "Permission Needed",
                    statusSubtitle = "Microphone permission is required to stream audio."
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!StreamStateHolder.state.value.isStreaming) {
            SettingsStore.loadIntoState(this)
        }

        val initialTheme = StreamStateHolder.state.value.themeMode
        val darkBarColor = 0xFF07080D.toInt()
        val lightBarColor = 0xFFECEEE6.toInt()
        val initialBarStyle = if (initialTheme == AppThemeMode.DARK) {
            SystemBarStyle.dark(darkBarColor)
        } else {
            SystemBarStyle.light(lightBarColor, lightBarColor)
        }
        enableEdgeToEdge(
            statusBarStyle = initialBarStyle,
            navigationBarStyle = initialBarStyle
        )

        setContent {
            val state by StreamStateHolder.state.collectAsState()

            LaunchedEffect(state.keepScreenOn) {
                if (state.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            LaunchedEffect(state.themeMode) {
                val isLight = state.themeMode == AppThemeMode.LIGHT
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = isLight
                controller.isAppearanceLightNavigationBars = isLight
                window.decorView.setBackgroundColor(if (isLight) lightBarColor else darkBarColor)
            }

            PhoneMicCyberTheme(themeMode = state.themeMode) {
                PhoneMicScreen(
                    state = state,
                    onToggleStartStop = {
                        if (state.isStreaming) {
                            sendServiceAction(MicStreamService.ACTION_STOP)
                        } else {
                            SettingsStore.save(this, StreamStateHolder.state.value)
                            requestPermissionsAndStart()
                        }
                    },
                    onTogglePause = {
                        if (state.isStreaming) {
                            sendServiceAction(MicStreamService.ACTION_TOGGLE_PAUSE)
                        }
                    },
                    onSelectQuality = { q ->
                        StreamStateHolder.update { it.copy(quality = q) }
                        SettingsStore.save(this, StreamStateHolder.state.value)
                        if (StreamStateHolder.state.value.isStreaming) {
                            sendServiceAction(MicStreamService.ACTION_START)
                        }
                    },
                    onToggleAiNoiseCancel = { enabled ->
                        val current = StreamStateHolder.state.value
                        val needsRateSwitch = enabled && current.quality != AudioQuality.HIGH
                        StreamStateHolder.update {
                            it.copy(
                                aiNoiseCancelEnabled = enabled,
                                quality = if (needsRateSwitch) AudioQuality.HIGH else it.quality
                            )
                        }
                        SettingsStore.save(this, StreamStateHolder.state.value)
                        if (needsRateSwitch && current.isStreaming) {
                            sendServiceAction(MicStreamService.ACTION_START)
                        }
                    },
                    onAiStrengthChange = { strength ->
                        StreamStateHolder.update { it.copy(aiNoiseStrength = strength) }
                        SettingsStore.save(this, StreamStateHolder.state.value)
                    },
                    onMicGainChange = { gain ->
                        StreamStateHolder.update { it.copy(micGain = gain) }
                        SettingsStore.save(this, StreamStateHolder.state.value)
                    },
                    onKeepScreenOnChange = { keepOn ->
                        StreamStateHolder.update { it.copy(keepScreenOn = keepOn) }
                        SettingsStore.save(this, StreamStateHolder.state.value)
                    },
                    onThemeModeChange = { mode ->
                        StreamStateHolder.update { it.copy(themeMode = mode) }
                        SettingsStore.save(this, StreamStateHolder.state.value)
                    },
                    onFxEnabledChange = { fx ->
                        StreamStateHolder.update { it.copy(fxEnabled = fx) }
                        SettingsStore.save(this, StreamStateHolder.state.value)
                    },
                    onSelectMode = { mode ->
                        StreamStateHolder.update { it.copy(connectionMode = mode) }
                        SettingsStore.save(this, StreamStateHolder.state.value)
                    },
                    onSelectMicSource = { src ->
                        StreamStateHolder.update { it.copy(micSource = src) }
                        SettingsStore.save(this, StreamStateHolder.state.value)
                    },
                    onTargetIpChange = { ip ->
                        StreamStateHolder.update { it.copy(targetIp = ip) }
                        SettingsStore.save(this, StreamStateHolder.state.value)
                    },
                    onUdpPortChange = { port ->
                        StreamStateHolder.update { it.copy(udpPortText = port) }
                        SettingsStore.save(this, StreamStateHolder.state.value)
                    },
                    onUsbPortChange = { port ->
                        StreamStateHolder.update { it.copy(usbPortText = port) }
                        SettingsStore.save(this, StreamStateHolder.state.value)
                    }
                )
            }
        }
    }

    private fun requestPermissionsAndStart() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            needed += Manifest.permission.RECORD_AUDIO
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            needed += Manifest.permission.POST_NOTIFICATIONS
        }

        if (needed.isEmpty()) {
            sendServiceAction(MicStreamService.ACTION_START)
        } else {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    private fun sendServiceAction(action: String) {
        val intent = Intent(this, MicStreamService::class.java).apply { this.action = action }
        if (action == MicStreamService.ACTION_START) {
            ContextCompat.startForegroundService(this, intent)
        } else {
            startService(intent)
        }
    }
}
