using System.Collections.ObjectModel;
using System.Diagnostics;
using System.Windows;
using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using PhoneMic.Windows.Core.Audio;
using PhoneMic.Windows.Core.Network;
using PhoneMic.Windows.Core.Protocol;
using PhoneMic.Windows.Core.Settings;
using PhoneMic.Windows.Models;
using PhoneMic.Windows.Themes;

namespace PhoneMic.Windows.ViewModels;

public enum NavPage
{
    Home,
    Settings,
    About
}

public sealed partial class MainViewModel : ObservableObject, IDisposable
{
    private readonly AudioOutputEngine _audioEngine = new();
    private readonly UdpAudioReceiver _udpReceiver = new(5555);
    private readonly UsbTcpAudioReceiver _usbReceiver = new(5556);
    private readonly AdbBridgeService _adbBridge = new(5556);
    private readonly AppSettings _settings;

    private double _smoothedLevel;
    private double _peakHold;
    private string _usbModelName = "Android Phone";
    private bool _isUsbConnected;
    private bool _isWifiConnected;
    private bool _isInitializing = true;

    [ObservableProperty] private NavPage _currentPage = NavPage.Home;
    [ObservableProperty] private bool _isConnected;
    [ObservableProperty] private bool _isListening = true;
    [ObservableProperty] private bool _isPaused;

    [ObservableProperty] private string _statusTitle = "Waiting for phone...";
    [ObservableProperty] private string _statusSubtitle = string.Empty;
    [ObservableProperty] private string _listeningLabel = "Waiting for signal...";

    [ObservableProperty] private string _deviceName = "No Device";
    [ObservableProperty] private string _deviceStatusText = "Offline";
    [ObservableProperty] private string _connectionBadge = "Standby";

    [ObservableProperty] private double _audioLevel;
    [ObservableProperty] private int _audioLevelPercent;
    [ObservableProperty] private double _peakLevel;
    [ObservableProperty] private bool _isOverdrive;
    [ObservableProperty] private bool _isMutedState;
    [ObservableProperty] private int _packetLossCount;

    [ObservableProperty] private string _themeMode = ThemeManager.DarkTheme;
    [ObservableProperty] private bool _isFxEnabled = true;

    [ObservableProperty] private AudioQualityOption _selectedQuality;
    [ObservableProperty] private AudioDeviceOption? _selectedOutputDevice;
    [ObservableProperty] private bool _isVirtualCableInstalled;
    [ObservableProperty] private bool _isListenToDeviceEnabled;

    // بنر هشدار Anti-Echo
    [ObservableProperty] private bool _showAntiEchoBanner;
    [ObservableProperty] private string _antiEchoBannerTitle = string.Empty;
    [ObservableProperty] private string _antiEchoBannerSubtitle = string.Empty;

    // تنظیمات DSP و شبکه (ذخیره‌شونده)
    [ObservableProperty] private bool _allowSpeakerMonitor = false;
    [ObservableProperty] private double _gainValue = 1.0;
    [ObservableProperty] private double _noiseGatePercent = 0.0;
    [ObservableProperty] private bool _enableLimiter = true;
    [ObservableProperty] private int _latencyMs = 10;
    [ObservableProperty] private bool _autoAdbEnabled = true;
    [ObservableProperty] private string _localIpAddress = "127.0.0.1";
    [ObservableProperty] private string _udpPortText = "5555";
    [ObservableProperty] private string _usbPortText = "5556";
    [ObservableProperty] private bool _isAdbExecutablePresent;
    [ObservableProperty] private string _feedbackMessage = string.Empty;

    public ObservableCollection<AudioQualityOption> QualityOptions { get; } = new()
    {
        new AudioQualityOption("High Quality (48 kHz)", 48000),
        new AudioQualityOption("Standard (44.1 kHz)", 44100),
        new AudioQualityOption("Voice (24 kHz)", 24000)
    };

    public ObservableCollection<AudioDeviceOption> OutputDevices { get; } = new();

    public bool IsHomePage => CurrentPage == NavPage.Home;
    public bool IsSettingsPage => CurrentPage == NavPage.Settings;
    public bool IsAboutPage => CurrentPage == NavPage.About;

    public bool IsDarkTheme => string.Equals(ThemeMode, ThemeManager.DarkTheme, StringComparison.OrdinalIgnoreCase);
    public bool IsLightTheme => !IsDarkTheme;
    public bool IsGainOverdrive => GainValue >= 2.0;

    public string ThemeLabel => IsDarkTheme ? "DARK" : "LIGHT";
    public string FxLabel => IsFxEnabled ? "FX: ON" : "FX: OFF";

    public string ActivePageCode => CurrentPage switch
    {
        NavPage.Settings => "CFG-02",
        NavPage.About => "DOC-03",
        _ => "CON-01"
    };

    public string ActivePageTitle => CurrentPage switch
    {
        NavPage.Settings => "SYSTEM CONFIG",
        NavPage.About => "PROTOCOL DOSSIER",
        _ => "RECEIVER CONSOLE"
    };

    public string EngineStateTag
    {
        get
        {
            if (!IsListening) return "HALTED";
            if (IsPaused) return "MUTED";
            return IsConnected ? "ACTIVE" : "STANDBY";
        }
    }

    public string MicCoreTag
    {
        get
        {
            if (!IsListening) return "STOPPED";
            if (IsPaused) return "PAUSED";
            return IsConnected ? "ONLINE" : "STANDBY";
        }
    }

    public string PauseButtonLabel => IsPaused ? "RESUME" : "PAUSE";
    public string StopButtonLabel => IsListening ? "STOP" : "START";

    public int ParsedUdpPort => int.TryParse(UdpPortText, out int p) && p is >= 1 and <= 65535 ? p : 5555;
    public int ParsedUsbPort => int.TryParse(UsbPortText, out int p) && p is >= 1 and <= 65535 ? p : 5556;

    public MainViewModel()
    {
        _settings = SettingsService.Load();

        _selectedQuality = QualityOptions.FirstOrDefault(q => q.SampleRate == _settings.PreferredSampleRate)
            ?? QualityOptions[0];
        _allowSpeakerMonitor = _settings.AllowSpeakerMonitor;
        _gainValue = Math.Clamp(_settings.GainValue, 0.5, 3.0);
        _noiseGatePercent = Math.Clamp(_settings.NoiseGatePercent, 0.0, 20.0);
        _enableLimiter = _settings.EnableLimiter;
        _latencyMs = Math.Clamp(_settings.LatencyMs, 5, 30);
        _autoAdbEnabled = _settings.AutoAdbEnabled;
        _udpPortText = _settings.UdpPort.ToString();
        _usbPortText = _settings.UsbPort.ToString();
        _themeMode = ThemeManager.Normalize(_settings.ThemeMode);
        _isFxEnabled = _settings.IsFxEnabled;
        ThemeManager.Apply(_themeMode);

        _audioEngine.AllowSpeakerMonitor = _allowSpeakerMonitor;
        _audioEngine.Dsp.Gain = (float)_gainValue;
        _audioEngine.Dsp.NoiseGateThreshold = (float)(_noiseGatePercent / 100.0);
        _audioEngine.Dsp.EnableLimiter = _enableLimiter;
        _audioEngine.LatencyMs = _latencyMs;

        LocalIpAddress = UdpAudioReceiver.GetPrimaryLocalIpAddress();
        IsAdbExecutablePresent = _adbBridge.IsAdbAvailable;

        RefreshAudioDevices();
        WireEvents();
        _isInitializing = false;
        StartReceivers();
    }

    private void WireEvents()
    {
        _audioEngine.AudioLevelChanged += OnAudioLevelChanged;
        _audioEngine.EngineError += msg => RunOnUi(() => FeedbackMessage = msg);
        _audioEngine.ActiveSampleRateChanged += sr => RunOnUi(() =>
        {
            var match = QualityOptions.FirstOrDefault(q => q.SampleRate == sr);
            if (match is not null && match != SelectedQuality)
            {
                SelectedQuality = match;
            }
        });

        _udpReceiver.AudioReceived += OnAudioPacketReceived;
        _udpReceiver.ReceiverError += msg => RunOnUi(() => FeedbackMessage = msg);
        _udpReceiver.ClientConnected += ep => RunOnUi(() =>
        {
            _isWifiConnected = true;
            if (!_isUsbConnected)
            {
                DeviceName = $"Wi-Fi ({ep.Address})";
                ConnectionBadge = $"Wi-Fi :{ParsedUdpPort}";
            }
            UpdateConnectionState();
        });
        _udpReceiver.ClientDisconnected += () => RunOnUi(() =>
        {
            _isWifiConnected = false;
            UpdateConnectionState();
        });
        _udpReceiver.PacketLost += lost => RunOnUi(() => PacketLossCount += lost);

        _usbReceiver.AudioReceived += OnAudioPacketReceived;
        _usbReceiver.ReceiverError += msg => RunOnUi(() => FeedbackMessage = msg);
        _usbReceiver.ClientConnected += () => RunOnUi(() =>
        {
            _isUsbConnected = true;
            DeviceName = _usbModelName;
            ConnectionBadge = $"USB :{ParsedUsbPort}";
            UpdateConnectionState();
        });
        _usbReceiver.ClientDisconnected += () => RunOnUi(() =>
        {
            _isUsbConnected = false;
            UpdateConnectionState();
        });

        _adbBridge.UsbDeviceReady += (_, model) => RunOnUi(() =>
        {
            _usbModelName = model;
            if (!IsConnected)
            {
                DeviceName = model;
                DeviceStatusText = "USB Ready";
                ConnectionBadge = "ADB Bridge";
            }
        });
        _adbBridge.UsbDeviceRemoved += () => RunOnUi(() =>
        {
            _isUsbConnected = false;
            UpdateConnectionState();
        });
    }

    private void StartReceivers()
    {
        IsListening = true;
        PacketLossCount = 0;
        LocalIpAddress = UdpAudioReceiver.GetPrimaryLocalIpAddress();

        _udpReceiver.Start(ParsedUdpPort);
        _usbReceiver.Start(ParsedUsbPort);

        if (AutoAdbEnabled)
            _adbBridge.StartMonitoring(ParsedUsbPort);

        UpdateAntiEchoBanner();
        UpdateConnectionState();
    }

    private void StopReceivers()
    {
        IsListening = false;
        IsPaused = false;
        _isUsbConnected = false;
        _isWifiConnected = false;

        _udpReceiver.Stop();
        _usbReceiver.Stop();
        _adbBridge.StopMonitoring();
        _audioEngine.Stop();

        UpdateConnectionState();
    }

    private void OnAudioPacketReceived(in AudioPacketHeader header, ReadOnlySpan<byte> pcm)
    {
        if (!IsListening) return;

        _audioEngine.IsPaused = IsPaused || header.IsRemotePaused;
        _audioEngine.PushPcmSamples(pcm, header.SampleRate, header.Channels);
    }

    private void OnAudioLevelChanged(float peak)
    {
        double target = Math.Clamp(peak * 1.15, 0.0, 1.0);
        _smoothedLevel = target > _smoothedLevel
            ? _smoothedLevel + (target - _smoothedLevel) * 0.45
            : _smoothedLevel + (target - _smoothedLevel) * 0.16;

        _peakHold = _smoothedLevel >= _peakHold
            ? _smoothedLevel
            : Math.Max(0.0, _peakHold - 0.015);

        RunOnUi(() =>
        {
            AudioLevel = _smoothedLevel;
            AudioLevelPercent = (int)Math.Round(_smoothedLevel * 100);
            PeakLevel = _peakHold;
            IsOverdrive = _smoothedLevel >= 0.85;
        });
    }

    private void UpdateAntiEchoBanner()
    {
        IsListenToDeviceEnabled = _audioEngine.IsCableListenToDeviceEnabled();

        if (!IsVirtualCableInstalled && !AllowSpeakerMonitor)
        {
            ShowAntiEchoBanner = true;
            AntiEchoBannerTitle = "Anti-Echo Active: VB-Cable Not Detected";
            AntiEchoBannerSubtitle = "Speaker playback is muted so you don't hear yourself. Install free VB-Cable to route audio to OBS/Discord.";
        }
        else if (IsListenToDeviceEnabled)
        {
            ShowAntiEchoBanner = true;
            AntiEchoBannerTitle = "Echo Warning: 'Listen to this device' is ON";
            AntiEchoBannerSubtitle = "Open Sound Settings -> CABLE Output -> Properties -> Listen -> Uncheck 'Listen to this device'.";
        }
        else
        {
            ShowAntiEchoBanner = false;
            AntiEchoBannerTitle = string.Empty;
            AntiEchoBannerSubtitle = string.Empty;
        }
    }

    private void UpdateConnectionState()
    {
        IsConnected = _isUsbConnected || _isWifiConnected;

        if (!IsListening)
        {
            StatusTitle = "RECEIVER HALTED";
            StatusSubtitle = "Press START to listen for your phone microphone.";
            ListeningLabel = "OFFLINE // PRESS START";
            DeviceStatusText = "Offline";
            AudioLevel = 0;
            AudioLevelPercent = 0;
            PeakLevel = 0;
            _peakHold = 0;
            IsOverdrive = false;
            IsMutedState = true;
            NotifyStatusFlags();
            return;
        }

        if (IsConnected)
        {
            StatusTitle = IsPaused ? "LINK PAUSED" : "LINK ACTIVE";
            StatusSubtitle = IsVirtualCableInstalled
                ? "Routing silently to VB-Cable (Zero Echo)."
                : (AllowSpeakerMonitor ? "Monitoring on Speakers (Test Mode)." : "Connected // Install VB-Cable for virtual mic output.");
            DeviceStatusText = IsPaused ? "Muted" : "Online";
            ListeningLabel = IsPaused ? "MUTED // INPUT PAUSED" : "SIGNAL LOCKED // STREAMING";
            IsMutedState = IsPaused;
        }
        else
        {
            StatusTitle = "AWAITING SIGNAL";
            StatusSubtitle = $"IP {LocalIpAddress} // PORT {ParsedUdpPort} (or connect USB)";
            DeviceName = "No Device";
            DeviceStatusText = "Offline";
            ConnectionBadge = "STANDBY";
            ListeningLabel = "STANDBY // LISTENING FOR LINK";
            AudioLevel = 0;
            AudioLevelPercent = 0;
            PeakLevel = 0;
            _peakHold = 0;
            IsOverdrive = false;
            IsMutedState = false;
        }

        NotifyStatusFlags();
    }

    private void NotifyStatusFlags()
    {
        OnPropertyChanged(nameof(EngineStateTag));
        OnPropertyChanged(nameof(MicCoreTag));
    }

    private void PersistSettings()
    {
        if (_isInitializing) return;
        _settings.SelectedOutputDeviceId = SelectedOutputDevice?.Id;
        _settings.AllowSpeakerMonitor = AllowSpeakerMonitor;
        _settings.UdpPort = ParsedUdpPort;
        _settings.UsbPort = ParsedUsbPort;
        _settings.GainValue = GainValue;
        _settings.NoiseGatePercent = NoiseGatePercent;
        _settings.EnableLimiter = EnableLimiter;
        _settings.LatencyMs = LatencyMs;
        _settings.AutoAdbEnabled = AutoAdbEnabled;
        _settings.PreferredSampleRate = SelectedQuality.SampleRate;
        _settings.ThemeMode = ThemeManager.Normalize(ThemeMode);
        _settings.IsFxEnabled = IsFxEnabled;
        SettingsService.Save(_settings);
    }

    partial void OnCurrentPageChanged(NavPage value)
    {
        OnPropertyChanged(nameof(IsHomePage));
        OnPropertyChanged(nameof(IsSettingsPage));
        OnPropertyChanged(nameof(IsAboutPage));
        OnPropertyChanged(nameof(ActivePageCode));
        OnPropertyChanged(nameof(ActivePageTitle));
    }

    partial void OnThemeModeChanged(string value)
    {
        string normalized = ThemeManager.Normalize(value);
        if (!string.Equals(value, normalized, StringComparison.Ordinal))
        {
            ThemeMode = normalized;
            return;
        }

        ThemeManager.Apply(normalized);
        OnPropertyChanged(nameof(IsDarkTheme));
        OnPropertyChanged(nameof(IsLightTheme));
        OnPropertyChanged(nameof(ThemeLabel));
        PersistSettings();
    }

    partial void OnIsFxEnabledChanged(bool value)
    {
        OnPropertyChanged(nameof(FxLabel));
        PersistSettings();
    }

    partial void OnIsPausedChanged(bool value)
    {
        _audioEngine.IsPaused = value;
        OnPropertyChanged(nameof(PauseButtonLabel));
        UpdateConnectionState();
    }

    partial void OnIsListeningChanged(bool value)
    {
        OnPropertyChanged(nameof(StopButtonLabel));
        NotifyStatusFlags();
    }

    partial void OnAllowSpeakerMonitorChanged(bool value)
    {
        _audioEngine.AllowSpeakerMonitor = value;
        PersistSettings();
        RefreshAudioDevices();
        if (IsListening)
        {
            _audioEngine.Stop();
            if (IsConnected)
                _audioEngine.Start(SelectedQuality.SampleRate, 1);
        }
        UpdateAntiEchoBanner();
        UpdateConnectionState();
    }

    partial void OnSelectedOutputDeviceChanged(AudioDeviceOption? value)
    {
        if (value is null) return;
        if (!value.IsVirtualCable && !AllowSpeakerMonitor)
        {
            FeedbackMessage = "Speaker output is blocked (Anti-Echo). Enable 'Allow Speaker Monitoring' to hear yourself.";
            return;
        }
        _audioEngine.SelectedDeviceId = value.Id;
        PersistSettings();
        if (_audioEngine.IsRunning)
        {
            _audioEngine.Start(SelectedQuality.SampleRate, 1);
        }
    }

    partial void OnSelectedQualityChanged(AudioQualityOption value)
    {
        PersistSettings();
        if (_audioEngine.IsRunning)
        {
            _audioEngine.Start(value.SampleRate, 1);
        }
    }

    partial void OnGainValueChanged(double value)
    {
        _audioEngine.Dsp.Gain = (float)value;
        OnPropertyChanged(nameof(IsGainOverdrive));
        PersistSettings();
    }

    partial void OnNoiseGatePercentChanged(double value)
    {
        _audioEngine.Dsp.NoiseGateThreshold = (float)(value / 100.0);
        PersistSettings();
    }

    partial void OnEnableLimiterChanged(bool value)
    {
        _audioEngine.Dsp.EnableLimiter = value;
        PersistSettings();
    }

    partial void OnLatencyMsChanged(int value)
    {
        _audioEngine.LatencyMs = value;
        PersistSettings();
        if (_audioEngine.IsRunning)
            _audioEngine.Start(SelectedQuality.SampleRate, 1);
    }

    partial void OnAutoAdbEnabledChanged(bool value)
    {
        PersistSettings();
        if (value && IsListening) _adbBridge.StartMonitoring(ParsedUsbPort);
        else _adbBridge.StopMonitoring();
    }

    [RelayCommand]
    private void Navigate(string pageName)
    {
        if (Enum.TryParse<NavPage>(pageName, out var page))
            CurrentPage = page;
    }

    [RelayCommand]
    private void ToggleTheme()
    {
        ThemeMode = IsDarkTheme ? ThemeManager.LightTheme : ThemeManager.DarkTheme;
    }

    [RelayCommand]
    private void SetThemeMode(string mode)
    {
        ThemeMode = ThemeManager.Normalize(mode);
    }

    [RelayCommand]
    private void ToggleFx()
    {
        IsFxEnabled = !IsFxEnabled;
    }

    [RelayCommand]
    private void TogglePause()
    {
        if (!IsListening) return;
        IsPaused = !IsPaused;
    }

    [RelayCommand]
    private void ToggleStartStop()
    {
        if (IsListening) StopReceivers();
        else StartReceivers();
    }

    [RelayCommand]
    private void Disconnect()
    {
        _udpReceiver.DisconnectCurrentClient();
        _usbReceiver.DisconnectCurrentClient();
        _audioEngine.Stop();
        _isUsbConnected = false;
        _isWifiConnected = false;
        UpdateConnectionState();
    }

    [RelayCommand]
    private void CopyIpAddress()
    {
        try
        {
            Clipboard.SetText(LocalIpAddress);
            FeedbackMessage = $"Copied PC IP: {LocalIpAddress}";
        }
        catch { }
    }

    [RelayCommand]
    private void ApplyNetworkPorts()
    {
        PersistSettings();
        if (IsListening)
        {
            StopReceivers();
            StartReceivers();
        }
        FeedbackMessage = $"Ports applied: Wi-Fi UDP {ParsedUdpPort} / USB TCP {ParsedUsbPort}";
    }

    [RelayCommand]
    private void OpenFirewallPort()
    {
        try
        {
            int port = ParsedUdpPort;
            var psi = new ProcessStartInfo
            {
                FileName = "netsh",
                Arguments = $"advfirewall firewall add rule name=\"PhoneMic UDP {port}\" dir=in action=allow protocol=UDP localport={port}",
                Verb = "runas",
                UseShellExecute = true,
                WindowStyle = ProcessWindowStyle.Hidden
            };
            Process.Start(psi);
            FeedbackMessage = $"Firewall rule requested for UDP port {port}.";
        }
        catch (Exception ex)
        {
            FeedbackMessage = $"Firewall rule canceled or failed: {ex.Message}";
        }
    }

    [RelayCommand]
    private void DownloadVbCable()
    {
        try
        {
            Process.Start(new ProcessStartInfo
            {
                FileName = "https://vb-audio.com/Cable/",
                UseShellExecute = true
            });
        }
        catch { }
    }

    [RelayCommand]
    private void OpenSoundRecordingSettings()
    {
        try
        {
            Process.Start(new ProcessStartInfo
            {
                FileName = "control.exe",
                Arguments = "mmsys.cpl,,1",
                UseShellExecute = true
            });
        }
        catch { }
    }

    [RelayCommand]
    private void RefreshAudioDevices()
    {
        var devices = _audioEngine.GetOutputDevices();
        OutputDevices.Clear();
        foreach (var d in devices) OutputDevices.Add(d);

        var cable = devices.FirstOrDefault(d => d.IsVirtualCable);
        IsVirtualCableInstalled = cable is not null;

        if (AllowSpeakerMonitor)
        {
            var saved = !string.IsNullOrWhiteSpace(_settings.SelectedOutputDeviceId)
                ? devices.FirstOrDefault(d => d.Id == _settings.SelectedOutputDeviceId)
                : null;
            SelectedOutputDevice = saved ?? cable ?? devices.FirstOrDefault();
        }
        else
        {
            SelectedOutputDevice = cable;
            _audioEngine.SelectedDeviceId = cable?.Id;
        }

        UpdateAntiEchoBanner();
    }

    [RelayCommand]
    private async Task TestAudioOutputAsync()
    {
        if (!IsVirtualCableInstalled && !AllowSpeakerMonitor)
        {
            FeedbackMessage = "Install VB-Cable first (or enable Speaker Monitoring to test on speakers).";
            return;
        }
        FeedbackMessage = "Playing 440Hz test tone...";
        await _audioEngine.PlayTestToneAsync();
        FeedbackMessage = "Test tone finished.";
    }

    private static void RunOnUi(Action action)
    {
        var dispatcher = Application.Current?.Dispatcher;
        if (dispatcher is null || dispatcher.CheckAccess())
            action();
        else
            dispatcher.BeginInvoke(action);
    }

    public void Dispose()
    {
        StopReceivers();
        _audioEngine.Dispose();
        _udpReceiver.Dispose();
        _usbReceiver.Dispose();
        _adbBridge.Dispose();
    }
}
