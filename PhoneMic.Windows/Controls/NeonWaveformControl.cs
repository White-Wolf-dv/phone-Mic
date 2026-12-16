using System.Windows;
using System.Windows.Media;

namespace PhoneMic.Windows.Controls;

public sealed class NeonWaveformControl : FrameworkElement
{
    public static readonly DependencyProperty AudioLevelProperty =
        DependencyProperty.Register(nameof(AudioLevel), typeof(double), typeof(NeonWaveformControl),
            new PropertyMetadata(0.0));

    public static readonly DependencyProperty IsActiveProperty =
        DependencyProperty.Register(nameof(IsActive), typeof(bool), typeof(NeonWaveformControl),
            new PropertyMetadata(true));

    public static readonly DependencyProperty IsRightSideProperty =
        DependencyProperty.Register(nameof(IsRightSide), typeof(bool), typeof(NeonWaveformControl),
            new PropertyMetadata(false));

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

    public bool IsRightSide
    {
        get => (bool)GetValue(IsRightSideProperty);
        set => SetValue(IsRightSideProperty, value);
    }

    private const int BarCount = 13;
    private readonly double[] _barHeights = new double[BarCount];
    private double _phase;

    private static readonly Brush CyanBrush = CreateVerticalGradient("#00F0FF", "#2D6BFF");
    private static readonly Brush PurpleBrush = CreateVerticalGradient("#D946EF", "#7C3AED");

    public NeonWaveformControl()
    {
        Loaded += (_, _) => CompositionTarget.Rendering += OnRendering;
        Unloaded += (_, _) => CompositionTarget.Rendering -= OnRendering;
    }

    private static Brush CreateVerticalGradient(string topHex, string bottomHex)
    {
        var brush = new LinearGradientBrush(
            (Color)ColorConverter.ConvertFromString(topHex),
            (Color)ColorConverter.ConvertFromString(bottomHex),
            90);
        brush.Freeze();
        return brush;
    }

    private void OnRendering(object? sender, EventArgs e)
    {
        if (!IsVisible) return;
        _phase += 0.11;
        double level = IsActive ? Math.Clamp(AudioLevel, 0.0, 1.0) : 0.0;

        for (int i = 0; i < BarCount; i++)
        {
            double normX = (double)i / (BarCount - 1);
            double bell = Math.Sin(normX * Math.PI);
            double wave = 0.55 + 0.45 * Math.Sin(_phase + i * 0.72 + (IsRightSide ? 1.7 : 0.0));

            double idleFloor = IsActive ? 0.08 * bell : 0.04 * bell;
            double target = idleFloor + level * bell * wave * 0.92;

            double speed = target > _barHeights[i] ? 0.35 : 0.12;
            _barHeights[i] += (target - _barHeights[i]) * speed;
        }

        InvalidateVisual();
    }

    protected override void OnRender(DrawingContext dc)
    {
        base.OnRender(dc);
        double w = ActualWidth;
        double h = ActualHeight;
        if (w <= 0 || h <= 0) return;

        double spacing = w / BarCount;
        double barWidth = Math.Max(3.2, spacing * 0.38);
        double centerY = h / 2.0;
        Brush brush = IsRightSide ? PurpleBrush : CyanBrush;

        for (int i = 0; i < BarCount; i++)
        {
            double barH = Math.Max(4.0, _barHeights[i] * (h - 6.0));
            double x = i * spacing + (spacing - barWidth) / 2.0;
            double y = centerY - barH / 2.0;

            dc.DrawRoundedRectangle(brush, null, new Rect(x, y, barWidth, barH), barWidth / 2.0, barWidth / 2.0);
        }
    }
}
