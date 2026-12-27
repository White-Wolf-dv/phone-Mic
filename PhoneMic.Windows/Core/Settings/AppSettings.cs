using System.IO;
using System.Text.Json;

namespace PhoneMic.Windows.Core.Settings;

public sealed class AppSettings
{
    public string? SelectedOutputDeviceId { get; set; }
    public bool AllowSpeakerMonitor { get; set; } = false; // پیش‌فرض خاموش برای جلوگیری از شنیدن صدای خود
    public int UdpPort { get; set; } = 5555;
    public int UsbPort { get; set; } = 5556;
    public double GainValue { get; set; } = 1.0;
    public double NoiseGatePercent { get; set; } = 0.0;
    public bool EnableLimiter { get; set; } = true;
    public int LatencyMs { get; set; } = 10;
    public bool AutoAdbEnabled { get; set; } = true;
    public int PreferredSampleRate { get; set; } = 48000;
    public string ThemeMode { get; set; } = "Dark";
    public bool IsFxEnabled { get; set; } = true;
}

public static class SettingsService
{
    private static readonly string SettingsDir = Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),
        "PhoneMic");

    private static readonly string SettingsFile = Path.Combine(SettingsDir, "settings.json");

    private static readonly JsonSerializerOptions JsonOpts = new()
    {
        WriteIndented = true
    };

    public static AppSettings Load()
    {
        try
        {
            if (File.Exists(SettingsFile))
            {
                string json = File.ReadAllText(SettingsFile);
                return JsonSerializer.Deserialize<AppSettings>(json) ?? new AppSettings();
            }
        }
        catch { }

        return new AppSettings();
    }

    public static void Save(AppSettings settings)
    {
        try
        {
            Directory.CreateDirectory(SettingsDir);
            string json = JsonSerializer.Serialize(settings, JsonOpts);
            File.WriteAllText(SettingsFile, json);
        }
        catch { }
    }
}
