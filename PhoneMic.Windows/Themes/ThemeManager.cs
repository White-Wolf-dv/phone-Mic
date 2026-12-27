using System.Windows;

namespace PhoneMic.Windows.Themes;

public static class ThemeManager
{
    public const string DarkTheme = "Dark";
    public const string LightTheme = "Light";

    private const string DarkUriPath = "Themes/NightCityDark.xaml";
    private const string LightUriPath = "Themes/CorpLight.xaml";

    public static string CurrentTheme { get; private set; } = DarkTheme;

    public static event EventHandler<string>? ThemeChanged;

    public static string Normalize(string? mode) =>
        string.Equals(mode, LightTheme, StringComparison.OrdinalIgnoreCase)
            ? LightTheme
            : DarkTheme;

    public static void Apply(string? mode)
    {
        var app = Application.Current;
        if (app is null) return;

        string normalized = Normalize(mode);
        string targetPath = normalized == LightTheme ? LightUriPath : DarkUriPath;
        var targetUri = new Uri(targetPath, UriKind.Relative);

        var merged = app.Resources.MergedDictionaries;
        int existingIndex = -1;

        for (int i = 0; i < merged.Count; i++)
        {
            string? src = merged[i].Source?.OriginalString;
            if (src is not null &&
                (src.Contains("NightCityDark.xaml", StringComparison.OrdinalIgnoreCase) ||
                 src.Contains("CorpLight.xaml", StringComparison.OrdinalIgnoreCase)))
            {
                existingIndex = i;
                break;
            }
        }

        var newDict = new ResourceDictionary { Source = targetUri };

        if (existingIndex >= 0)
        {
            merged[existingIndex] = newDict;
        }
        else
        {
            merged.Insert(0, newDict);
        }

        CurrentTheme = normalized;
        ThemeChanged?.Invoke(null, normalized);
    }
}
