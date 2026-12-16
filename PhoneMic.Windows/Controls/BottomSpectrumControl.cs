using System.Windows;
using System.Windows.Media;

namespace PhoneMic.Windows.Controls;

public sealed class BottomSpectrumControl : FrameworkElement
{
    public static readonly DependencyProperty AudioLevelProperty =
        DependencyProperty.Register(nameof(AudioLevel), typeof(double), typeof(BottomSpectrumControl),
            new PropertyMetadata(0.0));

    public static readonly DependencyProperty IsActiveProperty =
        DependencyProperty.Register(nameof(IsActive), typeof(bool), typeof(BottomSpectrumControl),
            new PropertyMetadata(true));

    public double AudioLevel
    {
        get => (double)GetValue(AudioLevelProperty);
        set => SetValue(AudioLevelProperty, value);
    }

    public bool IsActive
    {
        get => (bool)GetValue(IsActiveProperty);
        set => SetValue(IsActiveProperty, value);
    }

    private const int BarCount = 64;
    private readonly double[] _heights = new double[BarCount];
    private double _phase;

    private static readonly Brush SpectrumBrush;

    static BottomSpectrumControl()
    {
        var g = new LinearGradientBrush
        {
            StartPoint = new Point(0, 0.5),
            EndPoint = new Point(1, 0.5)
        };
        g.GradientStops.Add(new GradientStop((Color)ColorConverter.ConvertFromString("#1D4ED8"), 0.0));
        g.GradientStops.Add(new GradientStop((Color)ColorConverter.ConvertFromString("#00D4FF"), 0.25));
        g.GradientStops.Add(new GradientStop((Color)ColorConverter.ConvertFromString("#4F46E5"), 0.52));
        g.GradientStops.Add(new GradientStop((Color)ColorConverter.ConvertFromString("#A855F7"), 0.78));
        g.GradientStops.Add(new GradientStop((Color)ColorConverter.ConvertFromString("#6D28D9"), 1.0));
        g.Freeze();
        SpectrumBrush = g;
    }

    public BottomSpectrumControl()
    {
        Loaded += (_, _) => CompositionTarget.Rendering += OnRendering;
        Unloaded += (_, _) => CompositionTarget.Rendering -= OnRendering;
    }

    private void OnRendering(object? sender, EventArgs e)
    {
        if (!IsVisible) return;
        _phase += 0.08;
        double level = IsActive ? Math.Clamp(AudioLevel, 0.0, 1.0) : 0.0;

        for (int i = 0; i < BarCount; i++)
        {
            double x = (double)i / (BarCount - 1);
            double envelope = 0.25
                + 0.45 * Math.Exp(-Math.Pow((x - 0.14) / 0.08, 2))
                + 0.35 * Math.Exp(-Math.Pow((x - 0.44) / 0.10, 2))
                + 0.50 * Math.Exp(-Math.Pow((x - 0.72) / 0.09, 2));

            double harmonic = 0.45 + 0.55 * Math.Abs(Math.Sin(_phase * 1.15 + i * 0.43));
            double baseFloor = 0.10 * envelope;
            double target = baseFloor + level * envelope * harmonic * 0.88;

            double rate = target > _heights[i] ? 0.30 : 0.10;
            _heights[i] += (target - _heights[i]) * rate;
        }

        InvalidateVisual();
    }

    protected override void OnRender(DrawingContext dc)
    {
        base.OnRender(dc);
        double w = ActualWidth;
        double h = ActualHeight;
        if (w <= 0 || h <= 0) return;

        double step = w / BarCount;
        double barW = Math.Max(2.5, step * 0.45);

        for (int i = 0; i < BarCount; i++)
        {
            double barH = Math.Max(3.0, _heights[i] * h);
            double x = i * step + (step - barW) / 2.0;
            double y = h - barH;

            dc.DrawRoundedRectangle(SpectrumBrush, null, new Rect(x, y, barW, barH), barW / 2.0, barW / 2.0);
        }
    }
}
