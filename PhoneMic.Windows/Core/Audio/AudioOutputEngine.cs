using Microsoft.Win32;
using NAudio.CoreAudioApi;
using NAudio.Wave;

namespace PhoneMic.Windows.Core.Audio;

public sealed record AudioDeviceOption(string Id, string Name, bool IsVirtualCable)
{
    public override string ToString() => Name;
}

public sealed class AudioOutputEngine : IDisposable
{
    private readonly MMDeviceEnumerator _enumerator = new();
    private readonly object _syncLock = new();
    private WasapiOut? _wasapiOut;
    private BufferedWaveProvider? _buffer;
    private int _currentSampleRate = 48000;
    private int _currentChannels = 1;
    private byte[] _workBuffer = new byte[4096];

    public DspProcessor Dsp { get; } = new();

    public event Action<float>? AudioLevelChanged;
    public event Action<int>? ActiveSampleRateChanged;
    public event Action<string>? EngineError;

    public bool IsRunning { get; private set; }
    public bool IsPaused { get; set; }
    public bool AllowSpeakerMonitor { get; set; } = false;
    public bool IsOutputBlockedByAntiEcho { get; private set; }
    public int LatencyMs { get; set; } = 10;
    public string? SelectedDeviceId { get; set; }

    public static bool IsVirtualCableName(string name)
    {
        return name.Contains("CABLE Input", StringComparison.OrdinalIgnoreCase)
            || name.Contains("VB-Audio", StringComparison.OrdinalIgnoreCase)
            || name.Contains("Virtual Cable", StringComparison.OrdinalIgnoreCase)
            || name.Contains("VoiceMeeter Input", StringComparison.OrdinalIgnoreCase);
    }

    public IReadOnlyList<AudioDeviceOption> GetOutputDevices()
    {
        var list = new List<AudioDeviceOption>();
        try
        {
            var devices = _enumerator.EnumerateAudioEndPoints(DataFlow.Render, DeviceState.Active);
            foreach (var d in devices)
            {
                list.Add(new AudioDeviceOption(d.ID, d.FriendlyName, IsVirtualCableName(d.FriendlyName)));
            }
        }
        catch (Exception ex)
        {
            EngineError?.Invoke($"Audio device enumeration error: {ex.Message}");
        }

        return list.OrderByDescending(x => x.IsVirtualCable).ThenBy(x => x.Name).ToList();
    }

    /// <summary>
    /// بررسی می‌کند آیا گزینه "Listen to this device" ویندوز روی CABLE Output روشن مانده یا نه
    /// </summary>
    public bool IsCableListenToDeviceEnabled()
    {
        try
        {
            var captureDevices = _enumerator.EnumerateAudioEndPoints(DataFlow.Capture, DeviceState.Active);
            var cableOut = captureDevices.FirstOrDefault(d =>
                d.FriendlyName.Contains("CABLE Output", StringComparison.OrdinalIgnoreCase) ||
                d.FriendlyName.Contains("VB-Audio", StringComparison.OrdinalIgnoreCase));

            if (cableOut is null) return false;

            int lastDot = cableOut.ID.LastIndexOf('.');
            string guid = lastDot >= 0 ? cableOut.ID[(lastDot + 1)..] : cableOut.ID;

            string regPath = $@"SOFTWARE\Microsoft\Windows\CurrentVersion\MMDevices\Audio\Capture\{guid}\Properties";
            using var key = Registry.LocalMachine.OpenSubKey(regPath, writable: false);
            if (key is null) return false;

            object? val = key.GetValue("{24dbb0fc-9311-4b3d-9cf0-18ff155639d4},1");
            if (val is byte[] bytes && bytes.Length > 0)
            {
                return bytes[0] != 0;
            }
        }
        catch { }

        return false;
    }

    public void Start(int sampleRate = 48000, int channels = 1)
    {
        lock (_syncLock)
        {
            StopInternal();

            MMDevice? device = ResolveTargetDevice();
            if (device is null)
            {
                if (!AllowSpeakerMonitor)
                {
                    IsOutputBlockedByAntiEcho = true;
                    EngineError?.Invoke("VB-Cable not found. Speaker output is muted by default to prevent echo.");
                }
                else
                {
                    EngineError?.Invoke("No active audio output device found.");
                }
                return;
            }

            IsOutputBlockedByAntiEcho = false;

            try
            {
                _currentSampleRate = sampleRate;
                _currentChannels = channels;

                var format = new WaveFormat(sampleRate, 16, channels);
                _buffer = new BufferedWaveProvider(format)
                {
                    BufferDuration = TimeSpan.FromMilliseconds(160),
                    DiscardOnBufferOverflow = true,
                    ReadFully = true
                };

                int safeLatency = Math.Clamp(LatencyMs, 5, 40);
                _wasapiOut = new WasapiOut(device, AudioClientShareMode.Shared, useEventSync: true, latency: safeLatency);
                _wasapiOut.Init(_buffer);
                _wasapiOut.Play();
                IsRunning = true;
                ActiveSampleRateChanged?.Invoke(sampleRate);
            }
            catch (Exception ex)
            {
                StopInternal();
                EngineError?.Invoke($"WASAPI start error: {ex.Message}");
            }
        }
    }

    public void PushPcmSamples(ReadOnlySpan<byte> pcm16Bytes, int sampleRate, int channels)
    {
        lock (_syncLock)
        {
            if (pcm16Bytes.IsEmpty) return;

            if (!IsRunning && !IsOutputBlockedByAntiEcho)
            {
                Start(sampleRate, channels);
            }
            else if (IsRunning && (_currentSampleRate != sampleRate || _currentChannels != channels))
            {
                Start(sampleRate, channels);
            }

            if (IsPaused)
            {
                AudioLevelChanged?.Invoke(0f);
                return;
            }

            int len = pcm16Bytes.Length;
            if (_workBuffer.Length < len)
            {
                _workBuffer = new byte[len];
            }

            pcm16Bytes.CopyTo(_workBuffer);
            float peak = Dsp.ProcessPcm16(_workBuffer, 0, len);

            if (IsRunning && _buffer is not null)
            {
                double maxAllowedMs = Math.Max(45, LatencyMs * 4.0);
                if (_buffer.BufferedDuration.TotalMilliseconds > maxAllowedMs)
                {
                    _buffer.ClearBuffer();
                }

                _buffer.AddSamples(_workBuffer, 0, len);
            }

            AudioLevelChanged?.Invoke(peak);
        }
    }

    public async Task PlayTestToneAsync(int durationMs = 450)
    {
        IsOutputBlockedByAntiEcho = false;
        if (!IsRunning)
            Start(_currentSampleRate, 1);

        if (!IsRunning) return;

        const int sr = 48000;
        const int frameMs = 10;
        int samplesPerFrame = sr * frameMs / 1000;
        int totalFrames = durationMs / frameMs;
        double phase = 0;
        double step = 2.0 * Math.PI * 440.0 / sr;
        byte[] frame = new byte[samplesPerFrame * 2];

        for (int f = 0; f < totalFrames; f++)
        {
            double env = (f < 3) ? (f / 3.0) : (f > totalFrames - 5 ? (totalFrames - f) / 5.0 : 1.0);
            for (int i = 0; i < samplesPerFrame; i++)
            {
                short sample = (short)(Math.Sin(phase) * 9000 * env);
                phase += step;
                frame[i * 2] = (byte)(sample & 0xFF);
                frame[i * 2 + 1] = (byte)((sample >> 8) & 0xFF);
            }

            PushPcmSamples(frame, sr, 1);
            await Task.Delay(frameMs);
        }

        AudioLevelChanged?.Invoke(0f);
    }

    private MMDevice? ResolveTargetDevice()
    {
        try
        {
            if (!string.IsNullOrWhiteSpace(SelectedDeviceId))
            {
                var selected = _enumerator.GetDevice(SelectedDeviceId);
                if (selected is not null && selected.State == DeviceState.Active)
                {
                    if (IsVirtualCableName(selected.FriendlyName) || AllowSpeakerMonitor)
                    {
                        return selected;
                    }
                }
            }

            var cable = _enumerator.EnumerateAudioEndPoints(DataFlow.Render, DeviceState.Active)
                .FirstOrDefault(d => IsVirtualCableName(d.FriendlyName));

            if (cable is not null)
                return cable;

            return AllowSpeakerMonitor
                ? _enumerator.GetDefaultAudioEndpoint(DataFlow.Render, Role.Multimedia)
                : null;
        }
        catch
        {
            return null;
        }
    }

    public void Stop()
    {
        lock (_syncLock)
        {
            StopInternal();
            IsOutputBlockedByAntiEcho = false;
        }
    }

    private void StopInternal()
    {
        IsRunning = false;
        try
        {
            _wasapiOut?.Stop();
            _wasapiOut?.Dispose();
        }
        catch { }
        _wasapiOut = null;
        _buffer = null;
        AudioLevelChanged?.Invoke(0f);
    }

    public void Dispose()
    {
        Stop();
        _enumerator.Dispose();
    }
}
