<div align="center">
  <img src="PhoneMic.Windows/Assets/logo.png" alt="Phone Mic Logo" width="120" height="120" />
  <h1>Phone Mic</h1>
  <p>
    <strong>Ultra-low-latency, studio-grade Windows microphone powered by your Android smartphone.</strong><br />
    Uncompressed 48 kHz PCM audio over USB (ADB) or Wi-Fi (UDP), with real-time on-device RNNoise AI noise cancellation — engineered for OBS Studio, Discord, and live streaming.
  </p>

  <p>
    <img src="https://img.shields.io/badge/Windows-v1.3.1-0078D6?style=for-the-badge&logo=windows&logoColor=white" alt="Windows v1.3.1" />
    <img src="https://img.shields.io/badge/Android-v1.3.0-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android v1.3.0" />
    <img src="https://img.shields.io/badge/.NET-11%20WPF-512BD4?style=for-the-badge&logo=dotnet&logoColor=white" alt=".NET 11 WPF" />
    <img src="https://img.shields.io/badge/Kotlin-2.4%20%7C%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin Jetpack Compose" />
    <img src="https://img.shields.io/badge/AI%20Denoise-RNNoise%20On--Device-00D4FF?style=for-the-badge" alt="RNNoise On-Device" />
    <img src="https://img.shields.io/badge/License-MIT-22C55E?style=for-the-badge" alt="MIT License" />
  </p>
</div>

---

## Table of Contents

1. [Overview](#overview)
2. [Key Features](#key-features)
3. [System Architecture & Audio Pipeline](#system-architecture--audio-pipeline)
4. [Screenshots](#screenshots)
5. [Requirements & Installation](#requirements--installation)
6. [Quick Setup for OBS Studio & Discord](#quick-setup-for-obs-studio--discord)
7. [Configuration & Controls](#configuration--controls)
8. [Binary Audio Protocol Specification](#binary-audio-protocol-specification)
9. [Project Structure](#project-structure)
10. [Building from Source](#building-from-source)
11. [Troubleshooting](#troubleshooting)
12. [License](#license)

---

## Overview

**Phone Mic** turns any Android 8.0+ smartphone into a clean, broadcast-ready Windows microphone without adding CPU overhead to your gaming or streaming PC.

Instead of relying on lossy Bluetooth profiles or high-latency compression codecs, Phone Mic streams **raw 16-bit PCM Mono audio in exact 10 ms frames** over either a **USB ADB reverse tunnel** (sub-2 ms transport latency) or **direct Wi-Fi UDP** (with router QoS prioritization). Heavy AI noise suppression (**Xiph.Org RNNoise**) runs directly on your Android device, leaving your PC resources free for games and OBS encoding.

---

## Key Features

### Audio & On-Device AI Processing
* **Studio-Grade Uncompressed PCM:** Supports `48 kHz` (768 kbps), `44.1 kHz` (705 kbps), and `24 kHz` (384 kbps) in 16-bit Little-Endian Mono with zero codec encode/decode latency.
* **On-Device RNNoise AI Noise Cancellation:** Processes 10 ms frames (480 samples @ 48 kHz) directly on Android to eliminate PC fan noise, mechanical keyboards, AC hum, and room hiss in real time — with **0% PC CPU load**.
* **Live Controls & Diagnostics:** Toggle AI Denoise on/off mid-stream without dropping audio, adjust Wet/Dry suppression mix (`50%–100%`), and monitor real-time **AI Voice Activity Detection (VAD %)**, bitrate, frame count, and session duration.
* **OEM Audio Filter Bypass:** In `Raw / Studio (Unprocessed)` mode, automatically disables Android's muddy built-in `NoiseSuppressor`, `AutomaticGainControl`, and `AcousticEchoCanceler` so RNNoise receives clean, untouched microphone input.
* **Dual-Stage Stream DSP:**
  * **Android Side:** Pre-Amp Input Gain (`0.5x–2.5x`) + `tanh` Soft Limiter to prevent clipping.
  * **Windows Side:** WASAPI Event-Sync output (`5–30 ms` target latency), Output Gain (`0.5x–3.0x`), optional soft-envelope Noise Gate (`0%–20%`, defaults to `0%` when Android AI Denoise is active), `tanh` Soft Limiter, and a built-in **440 Hz Test Tone** generator.

### Connectivity & Stability
* **USB Cable Mode (ADB Reverse TCP):** Automatically detects connected Android devices via `adb.exe`, reads the device model (`ro.product.model`), sets up `adb reverse`, and streams over `127.0.0.1` with `TCP_NODELAY` and automatic 3x retry.
* **Wi-Fi Mode (Direct Manual UDP):** Direct IP & Port connection with DSCP Expedited Forwarding (`0xB8`) QoS marking for router voice priority, sequence tracking, automatic restart recovery, and packet-loss monitoring.
* **Zero-GC Audio Path:** Both the Android sender and Windows receiver reuse fixed byte buffers (`ReadOnlySpan<byte>` on .NET, direct byte encoding on Kotlin) to prevent Garbage Collection stalls during long streams.
* **Uninterrupted Background Operation:** Android `Foreground Service` (`foregroundServiceType="microphone"`) paired with `PARTIAL_WAKE_LOCK`, `WIFI_MODE_FULL_LOW_LATENCY`, and lock-screen **Mute / Resume / Stop** controls.

### Anti-Echo & Desktop Experience
* **Default Anti-Echo Protection (Windows v1.3.1):** Strictly locks audio routing to virtual audio cables (`CABLE Input`, `VB-Audio`, `VoiceMeeter Input`) and mutes speaker playback by default (`AllowSpeakerMonitor = false`) so you never hear your own voice.
* **Windows Echo Diagnostics:** Automatically inspects Windows registry settings to warn you if *"Listen to this device"* is enabled on `CABLE Output`, with one-click shortcuts to Windows Sound Recording Settings (`mmsys.cpl,,1`) and VB-Cable download.
* **Persistent Settings:** Automatically saves all preferences on both Windows (`%AppData%\PhoneMic\settings.json`) and Android (`SharedPreferences`).
* **Modern Borderless UI:** 60 FPS GPU-friendly audio visualizers (paused automatically when minimized/hidden), custom non-neon studio icon, one-click **Copy IP**, and one-click **Allow Firewall UDP**.

---

## System Architecture & Audio Pipeline

```text
┌────────────────────────────────────────────────────────────────────────────┐
│                        ANDROID DEVICE (v1.3.0)                             │
│                                                                            │
│  AudioRecord (48 kHz / 16-bit PCM / 10ms exact frame = 960 bytes)          │
│       │  [OEM NS/AGC/AEC Bypassed in Raw Studio Mode]                      │
│       ▼                                                                    │
│  Mic Gain (0.5x–2.5x) ──► RNNoise RNN (On-Device AI) ──► tanh Soft Limiter │
│       │                                                                    │
│       ▼                                                                    │
│  12-Byte Zero-GC Binary Header                                             │
│       ├──► Wi-Fi Mode: Direct UDP (Port 5555, DSCP EF 0xB8)                │
│       └──► USB Mode:   ADB Reverse TCP (127.0.0.1:5556, TCP_NODELAY)       │
└────────────────────────────────────┬───────────────────────────────────────┘
                                     │
                                     ▼
┌────────────────────────────────────────────────────────────────────────────┐
│                        WINDOWS PC (v1.3.1)                                 │
│                                                                            │
│  UdpAudioReceiver (:5555) / UsbTcpAudioReceiver (:5556) + AdbBridgeService │
│       │  [Zero-GC ReadOnlySpan<byte>, Sequence & Drift Management]         │
│       ▼                                                                    │
│  DspProcessor (Output Gain, Optional Noise Gate, tanh Soft Limiter)        │
│       │                                                                    │
│       ▼                                                                    │
│  NAudio WASAPI Out (Shared Event-Sync, 10 ms) ──► CABLE Input (VB-Cable)   │
│                                                        │                   │
│                                                        ▼                   │
│                                             CABLE Output (Virtual Mic)     │
│                                             ├──► OBS Studio                │
│                                             ├──► Discord / Teams           │
│                                             └──► Windows Recording Device  │
└────────────────────────────────────────────────────────────────────────────┘
```

---

## Screenshots

| Windows Desktop (`v1.3.1`) | Android App (`v1.3.0`) |
| :---: | :---: |
| <img src="docs/windows-dashboard.png" alt="Phone Mic Windows Dashboard" width="520" /> | <img src="docs/android-dashboard.png" alt="Phone Mic Android Dashboard" width="210" /> |

> *Note: Place your app screenshots in a `docs/` directory or update the image paths above before publishing.*

---

## Requirements & Installation

### Prerequisites
| Component | Requirement |
| :--- | :--- |
| **Windows PC** | Windows 10 (19041+) or Windows 11 (`x64`), [.NET 11 Desktop Runtime](https://dotnet.microsoft.com/) |
| **Virtual Mic Driver** | [VB-Audio Virtual Cable](https://vb-audio.com/Cable/) (Free — install once and reboot) |
| **Android Phone** | Android 8.0 Oreo (`API 26`) or higher (`arm64-v8a` / `armeabi-v7a`) |
| **USB Mode *(Optional)*** | Android **USB Debugging** enabled + Google Platform-Tools (`adb.exe`) |

### Installation
1. **Windows:** Download and run `PhoneMic-Setup-v1.3.1-win-x64.exe` from the Releases page.
   * The installer automatically creates the inbound Windows Firewall rule for **UDP Port 5555** (and cleans it up on uninstall).
2. **Android:** Download and install `PhoneMic-Android-v1.3.0-Release-APK` on your smartphone and grant **Microphone** (and **Notification** on Android 13+) permissions when prompted.

---

## Quick Setup for OBS Studio & Discord

### Connecting via Wi-Fi (UDP)
1. Ensure your PC and Android phone are on the same local network.
2. Launch **Phone Mic** on Windows. Your PC's primary LAN IP is displayed at the top — click **Copy IP** (or read it from the status banner).
3. In **Phone Mic (Windows) → Settings**, confirm:
   * Output device is **`CABLE Input (VB-Audio Virtual Cable)`**.
   * **Allow Speaker Monitoring** is **unchecked** (prevents hearing yourself).
   * Click **Allow Firewall UDP** once if you did not use the installer.
4. Open **Phone Mic** on Android, select **Wi-Fi (IP)**, enter your PC's IP and UDP Port (`5555`), and tap **Start**.

### Connecting via USB Cable (Lowest Latency)
1. Enable **Developer Options → USB Debugging** on your Android phone and authorize your PC when prompted.
2. Ensure `adb.exe`, `AdbWinApi.dll`, and `AdbWinUsbApi.dll` are inside `Assets\adb\` next to `PhoneMic.exe`.
3. Plug in the USB cable. The Windows app will detect your phone model and display **`USB Ready`**.
4. Open **Phone Mic** on Android, select **USB Cable** (Port `5556`), and tap **Start**.

### Configuring OBS Studio & Discord
* **OBS Studio:** `Settings → Audio → Mic/Auxiliary Audio` → select **`CABLE Output (VB-Audio Virtual Cable)`**. Ensure Audio Monitoring in *Advanced Audio Properties* is set to **Monitor Off**.
* **Discord:** `User Settings → Voice & Video → Input Device` → select **`CABLE Output (VB-Audio Virtual Cable)`**.

---

## Configuration & Controls

### Windows App (`v1.3.1`)
| Setting | Default | Range / Behavior |
| :--- | :--- | :--- |
| **Virtual Microphone Output** | `CABLE Input` | Locked to virtual cables while Anti-Echo is active |
| **Allow Speaker Monitoring** | `Off` | Enable only for local speaker/headphone testing |
| **Wi-Fi UDP Port** | `5555` | `1–65535` (click **Apply Ports** after editing) |
| **USB TCP Port** | `5556` | `1–65535` (automatically forwarded via ADB) |
| **Output Gain Boost** | `1.0x` | `0.5x – 3.0x` |
| **Noise Gate Threshold** | `0.0%` | `0% – 20%` (keep `0%` when Android RNNoise is ON) |
| **WASAPI Target Latency** | `10 ms` | `5 ms – 30 ms` (increase to `15–20 ms` on weak Wi-Fi) |
| **Soft Limiter** | `On` | `tanh` soft-clipping above `0.88` full-scale |

### Android App (`v1.3.0`)
| Setting | Default | Options / Behavior |
| :--- | :--- | :--- |
| **Connection Mode** | `Wi-Fi (IP)` | `Wi-Fi (Manual IP & Port)` or `USB Cable (ADB)` |
| **Audio Quality** | `48 kHz` | `48 kHz` (High), `44.1 kHz` (Standard), `24 kHz` (Voice) |
| **AI Noise Cancel (RNNoise)** | `On` | Native `48 kHz` on-device RNN; auto-switches quality to `48 kHz` |
| **Suppression Mix** | `100%` | `50% – 100%` Wet/Dry blend |
| **Microphone Input Gain** | `1.0x` | `0.5x – 2.5x` pre-amp with soft limiter |
| **Microphone Input Source** | `Raw / Studio` | `UNPROCESSED`, `MIC`, or `VOICE_COMMUNICATION` |
| **Keep Screen Awake** | `Off` | Keeps screen on for desk monitoring |

---

## Binary Audio Protocol Specification

Both applications communicate using a compact **12-byte Little-Endian header** followed immediately by raw 16-bit signed PCM audio samples.

### Packet Layout
| Byte Offset | Size | Type | Value / Description |
| :--- | :--- | :--- | :--- |
| `0..1` | 2 bytes | `uint16` | Magic Number: `0x504D` (`'M'`, `'P'` in Little-Endian) |
| `2..5` | 4 bytes | `uint32` | Monotonically increasing Packet Sequence Number |
| `6..9` | 4 bytes | `int32` | Sample Rate in Hz (`48000`, `44100`, or `24000`) |
| `10` | 1 byte | `uint8` | Channel Count (`1` = Mono) |
| `11` | 1 byte | `uint8` | Flags (`Bit 0` = `1` when remote microphone is Paused/Muted) |
| `12..N` | Variable | `int16[]` | Raw PCM 16-bit Little-Endian payload (`960` bytes per 10 ms @ 48 kHz) |

### Transport Framing
* **Wi-Fi (UDP — Default Port `5555`):** Each UDP datagram contains exactly one complete audio packet (`12 + 960 = 972` bytes at 48 kHz).
* **USB (TCP over `adb reverse` — Default Port `5556`):** Because TCP is stream-oriented, each packet is preceded by a **2-byte `uint16` Little-Endian length prefix** specifying the byte length of the header + PCM payload (`972` at 48 kHz).

---

## Project Structure

```text
PhoneMic/
├── PhoneMic.Windows/                       # Windows Desktop Receiver (.NET 11 WPF)
│   ├── PhoneMic.Windows.csproj
│   ├── App.xaml / App.xaml.cs
│   ├── Assets/
│   │   ├── icon.ico                        # Multi-size Studio App Icon (16–256px)
│   │   ├── logo.png                        # High-res Studio Logo
│   │   └── adb/                            # Place adb.exe & DLLs here for USB mode
│   ├── Core/
│   │   ├── Audio/
│   │   │   ├── AudioOutputEngine.cs        # WASAPI Low-Latency + Anti-Echo + Registry Check
│   │   │   └── DspProcessor.cs             # Zero-GC Gain, Noise Gate & tanh Soft Limiter
│   │   ├── Network/
│   │   │   ├── UdpAudioReceiver.cs         # Zero-GC Socket UDP Receiver
│   │   │   ├── UsbTcpAudioReceiver.cs      # Loopback TCP_NODELAY Receiver
│   │   │   └── AdbBridgeService.cs         # Auto ADB Device Detection & Port Reverse
│   │   ├── Protocol/
│   │   │   └── AudioPacket.cs              # 12-byte Binary Header Parser
│   │   └── Settings/
│   │       └── AppSettings.cs              # JSON Persistence (%AppData%\PhoneMic)
│   ├── Controls/
│   │   ├── NeonWaveformControl.cs          # 60 FPS Side Waveform Visualizer
│   │   └── BottomSpectrumControl.cs        # 60 FPS Bottom Spectrum Visualizer
│   ├── ViewModels/MainViewModel.cs
│   ├── Views/MainWindow.xaml(.cs)
│   └── Setup/PhoneMic.iss                  # Inno Setup x64 Installer Script
│
└── PhoneMic.Android/                       # Android Sender (Kotlin + Jetpack Compose)
    ├── .github/workflows/build-apk.yml     # Automated Release APK CI/CD
    ├── build.gradle.kts / settings.gradle.kts
    └── app/
        ├── build.gradle.kts                # R8 Minification, arm64/armv7 ABI Filter
        ├── proguard-rules.pro
        └── src/main/
            ├── AndroidManifest.xml
            ├── res/                        # Adaptive Vector Icon + Multi-Density PNGs
            └── java/com/phonemic/android/
                ├── MainActivity.kt
                ├── service/MicStreamService.kt
                ├── ui/
                │   ├── PhoneMicScreen.kt
                │   └── NeonComponents.kt
                └── core/
                    ├── AudioStreamerEngine.kt
                    ├── AiNoiseSuppressor.kt
                    ├── Protocol.kt
                    ├── SettingsStore.kt
                    ├── StreamModels.kt
                    └── StreamStateHolder.kt
```

---

## Building from Source

### 1. Building Windows (`PhoneMic.Windows`)
1. Install **.NET 11 SDK** on Windows (`win-x64`).
2. *(Optional — for USB Cable support)* Download [Android SDK Platform-Tools](https://dl.google.com/android/repository/platform-tools-latest-windows.zip) and copy `adb.exe`, `AdbWinApi.dll`, and `AdbWinUsbApi.dll` into `PhoneMic.Windows/Assets/adb/`.
3. Publish the application:
   ```powershell
   cd PhoneMic.Windows
   dotnet publish -c Release -r win-x64 --self-contained false
   ```
4. *(Optional — Build Installer)* Open `PhoneMic.Windows/Setup/PhoneMic.iss` in **Inno Setup Compiler** and compile to generate `Setup/Output/PhoneMic-Setup-v1.3.1-win-x64.exe` (`lzma2/ultra64` compression).

### 2. Building Android (`PhoneMic.Android`)
* **Automated CI/CD (GitHub Actions):** Push `PhoneMic.Android` to `main` (or trigger `.github/workflows/build-apk.yml` manually). GitHub Actions compiles the R8-optimized Release APK using JDK 17 and Gradle 8.10.2 and uploads `PhoneMic-Android-v1.3.0-Release-APK` as an artifact.
* **Local Build:** Open `PhoneMic.Android` in Android Studio (JDK 17) or run:
  ```bash
  cd PhoneMic.Android
  gradle assembleRelease --no-daemon
  ```

---

## Troubleshooting

| Issue | Cause & Solution |
| :--- | :--- |
| **I hear my own voice / echo** | 1. Ensure **VB-Audio Virtual Cable** is installed and `CABLE Input` is selected in Windows Settings.<br>2. Keep **Allow Speaker Monitoring** unchecked.<br>3. Open **Sound Settings (`mmsys.cpl`) → Recording → `CABLE Output` → Properties → Listen** and uncheck *"Listen to this device"*.<br>4. In OBS Studio, set Audio Monitoring to **Monitor Off**. |
| **No audio received over Wi-Fi** | 1. Verify both devices are on the same subnet and your PC's actual LAN IP (not a VPN/VMware adapter) is entered in Android.<br>2. Click **Allow Firewall UDP** in Phone Mic Settings, or run in elevated PowerShell:<br>`New-NetFirewallRule -DisplayName "PhoneMic UDP 5555" -Direction Inbound -Protocol UDP -LocalPort 5555 -Action Allow` |
| **USB Cable mode fails to connect** | 1. Enable **USB Debugging** on Android and accept the RSA prompt on your phone screen.<br>2. Verify `adb.exe`, `AdbWinApi.dll`, and `AdbWinUsbApi.dll` exist inside `Assets\adb\` next to `PhoneMic.exe`.<br>3. Confirm the USB Port matches on both apps (default `5556`). |
| **Audio crackles on Wi-Fi** | Increase **WASAPI Target Latency** in Windows Settings from `10 ms` to `15–20 ms`, use 5 GHz Wi-Fi, or switch to **USB Cable** mode for jitter-free streaming. |

---

## License

This project is licensed under the **MIT License**. See the `LICENSE` file for details.

<p align="center">
  Developed by <a href="https://github.com/White-Wolf-dv"><strong>White-Wolf-dv</strong></a>
</p>
