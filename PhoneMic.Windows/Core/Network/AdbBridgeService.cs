using System.Diagnostics;
using System.IO;

namespace PhoneMic.Windows.Core.Network;

public sealed class AdbBridgeService : IDisposable
{
    private readonly string _adbPath;
    private int _port;
    private CancellationTokenSource? _cts;
    private string? _connectedSerial;

    public event Action<string, string>? UsbDeviceReady; // (Serial, ModelName)
    public event Action? UsbDeviceRemoved;

    public bool IsAdbAvailable => File.Exists(_adbPath);

    public AdbBridgeService(int port = 5556)
    {
        _port = port;
        _adbPath = Path.Combine(AppContext.BaseDirectory, "Assets", "adb", "adb.exe");
    }

    public void StartMonitoring(int? newPort = null)
    {
        StopMonitoring();
        if (newPort.HasValue) _port = newPort.Value;

        _cts = new CancellationTokenSource();
        _ = Task.Run(() => MonitorLoopAsync(_cts.Token));
    }

    private async Task MonitorLoopAsync(CancellationToken ct)
    {
        while (!ct.IsCancellationRequested)
        {
            try
            {
                if (!File.Exists(_adbPath))
                {
                    await Task.Delay(3000, ct);
                    continue;
                }

                string? serial = await GetFirstAuthorizedDeviceAsync(ct);

                if (serial is not null && serial != _connectedSerial)
                {
                    _connectedSerial = serial;
                    await RunAdbAsync($"-s {serial} reverse tcp:{_port} tcp:{_port}", ct);
                    string model = (await RunAdbAsync($"-s {serial} shell getprop ro.product.model", ct)).Trim();
                    if (string.IsNullOrWhiteSpace(model)) model = "Android Phone";

                    UsbDeviceReady?.Invoke(serial, model);
                }
                else if (serial is null && _connectedSerial is not null)
                {
                    _connectedSerial = null;
                    UsbDeviceRemoved?.Invoke();
                }
            }
            catch (OperationCanceledException) { break; }
            catch { }

            await Task.Delay(2000, ct);
        }
    }

    private async Task<string?> GetFirstAuthorizedDeviceAsync(CancellationToken ct)
    {
        string output = await RunAdbAsync("devices", ct);
        foreach (string line in output.Split('\n', StringSplitOptions.RemoveEmptyEntries))
        {
            var trimmed = line.Trim();
            if (trimmed.EndsWith("\tdevice", StringComparison.Ordinal))
            {
                return trimmed.Split('\t')[0];
            }
        }
        return null;
    }

    private async Task<string> RunAdbAsync(string arguments, CancellationToken ct)
    {
        using var process = new Process
        {
            StartInfo = new ProcessStartInfo
            {
                FileName = _adbPath,
                Arguments = arguments,
                RedirectStandardOutput = true,
                RedirectStandardError = true,
                UseShellExecute = false,
                CreateNoWindow = true
            }
        };

        process.Start();
        string stdout = await process.StandardOutput.ReadToEndAsync(ct);
        await process.WaitForExitAsync(ct);
        return stdout;
    }

    public void StopMonitoring()
    {
        _cts?.Cancel();
        _connectedSerial = null;
    }

    public void Dispose() => StopMonitoring();
}
