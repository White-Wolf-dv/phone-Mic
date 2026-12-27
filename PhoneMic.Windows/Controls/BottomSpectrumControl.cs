using System.Windows;
using System.Windows.Media;

namespace PhoneMic.Windows.Controls;

/// <summary>
/// Sharp-cut segmented HUD spectrum analyzer with drifting peak caps.
/// Cyan/Yellow/Crimson theme-adaptive palette; pauses when hidden, minimized, or FX off.
/// </summary>
public sealed class BottomSpectrumControl : FrameworkElement
{
    public static readonly DependencyProperty AudioLevelProperty =
        DependencyProperty.Register(nameof(AudioLevel), typeof(double), typeof(BottomSpectrumControl),
            new PropertyMetadata(0.0, OnStateChanged));

    public static readonly DependencyProperty IsActiveProperty =
        DependencyProperty.Register(nameof(IsActive), typeof(bool), typeof(BottomSpectrumControl),
            new PropertyMetadata(true, OnStateChanged));

    public static readonly DependencyProperty IsFxEnabledProperty =
        DependencyProperty.Register(nameof(IsFxEnabled), typeof(bool), typeof(BottomSpectrumControl),
            new PropertyMetadata(true, OnStateChanged));

    public static readonly DependencyProperty NormalColorProperty =
        DependencyProperty.Register(nameof(NormalColor), typeof(Color), typeof(BottomSpectrumControl),
            new PropertyMetadata(Color.FromRgb(0x00, 0xF0, 0xFF), OnPaletteChanged));

    public static readonly DependencyProperty HighColorProperty =
        DependencyProperty.Register(nameof(HighColor), typeof(Color), typeof(BottomSpectrumControl),
            new PropertyMetadata(Color.FromRgb(0xFC, 0xEE, 0x0A), OnPaletteChanged));

    public static readonly DependencyProperty PeakColorProperty =
        DependencyProperty.Register(nameof(PeakColor), typeof(Color), typeof(BottomSpectrumControl),
            new PropertyMetadata(Color.FromRgb(0xFF, 0x2A, 0x5F), OnPaletteChanged));

    public static readonly DependencyProperty InactiveBrushProperty =
        DependencyProperty.Register(nameof(InactiveBrush), typeof(Brush), typeof(BottomSpectrumControl),
            new FrameworkPropertyMetadata(null, FrameworkPropertyMetadataOptions.AffectsRender));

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

    public bool IsFxEnabled
    {
        get => (bool)GetValue(IsFxEnabledProperty);
        set => SetValue(IsFxEnabledProperty, value);
    }

    public Color NormalColor
    {
        get => (Color)GetValue(NormalColorProperty);
        set => SetValue(NormalColorProperty, value);
    }

    public Color HighColor
    {
        get => (Color)GetValue(HighColorProperty);
        set => SetValue(HighColorProperty, value);
    }

    public Color PeakColor
    {
        get => (Color)GetValue(PeakColorProperty);
        set => SetValue(PeakColorProperty, value);
    }

    public Brush? InactiveBrush
    {
        get => (Brush?)GetValue(InactiveBrushProperty);
        set => SetValue(InactiveBrushProperty, value);
    }

    private const int BarCount = 48;
    private const int SegmentsPerBar = 8;

    private readonly double[] _heights = new double[BarCount];
    private readonly double[] _peaks = new double[BarCount];
    private double _phase;
    private bool _isHooked;
    private bool _isMinimized;
    private Window? _hostWindow;

    private SolidColorBrush _normalBrush;
    private SolidColorBrush _highBrush;
    private SolidColorBrush _peakBrush;
    private SolidColorBrush _fallbackInactive;

    public BottomSpectrumControl()
    {
        SnapsToDevicePixels = true;
        UseLayoutRounding = true;

        _normalBrush = MakeFrozen(NormalColor);
        _highBrush = MakeFrozen(HighColor);
        _peakBrush = MakeFrozen(PeakColor);
        _fallbackInactive = MakeFrozen(Color.FromArgb(42, 35, 44, 61));

        Loaded += OnLoaded;
        Unloaded += OnUnloaded;
        IsVisibleChanged += (_, _) => UpdateLoop();
    }

    private static SolidColorBrush MakeFrozen(Color c)
    {
        var b = new SolidColorBrush(c);
        b.Freeze();
        return b;
    }

    private static void OnPaletteChanged(DependencyObject d, DependencyPropertyChangedEventArgs e)
    {
        if (d is BottomSpectrumControl s)
        {
            s._normalBrush = MakeFrozen(s.NormalColor);
            s._highBrush = MakeFrozen(s.HighColor);
            s._peakBrush = MakeFrozen(s.PeakColor);
            s.InvalidateVisual();
        }
    }

    private static void OnStateChanged(DependencyObject d, DependencyPropertyChangedEventArgs e)
    {
        if (d is BottomSpectrumControl s)
        {
            if (!s.IsFxEnabled)
            {
                s.UpdateStaticLevels();
                s.InvalidateVisual();
            }
            s.UpdateLoop();
        }
    }

    private void OnLoaded(object sender, RoutedEventArgs e)
    {
        _hostWindow = Window.GetWindow(this);
        if (_hostWindow is not null)
        {
            _isMinimized = _hostWindow.WindowState == WindowState.Minimized;
            _hostWindow.StateChanged += OnHostStateChanged;
        }
        UpdateStaticLevels();
        UpdateLoop();
    }

    private void OnUnloaded(object sender, RoutedEventArgs e)
    {
        if (_hostWindow is not null)
        {
            _hostWindow.StateChanged -= OnHostStateChanged;
            _hostWindow = null;
        }
        Detach();
    }

    private void OnHostStateChanged(object? sender, EventArgs e)
    {
        if (_hostWindow is not null)
        {
            _isMinimized = _hostWindow.WindowState == WindowState.Minimized;
            UpdateLoop();
        }
    }

    private void UpdateLoop()
    {
        bool run = IsLoaded && IsVisible && !_isMinimized && IsFxEnabled && SystemParameters.ClientAreaAnimation;
        if (run) Attach();
        else Detach();
    }

    private void Attach()
    {
        if (_isHooked) return;
        _isHooked = true;
        CompositionTarget.Rendering += OnRendering;
    }

    private void Detach()
    {
        if (!_isHooked) return;
        _isHooked = false;
        CompositionTarget.Rendering -= OnRendering;
    }

    private void UpdateStaticLevels()
    {
        double level = IsActive ? Math.Clamp(AudioLevel, 0.0, 1.0) : 0.0;
        for (int i = 0; i < BarCount; i++)
        {
            double x = (double)i / (BarCount - 1);
            double envelope = 0.25
                + 0.45 * Math.Exp(-Math.Pow((x - 0.14) / 0.09, 2))
                + 0.35 * Math.Exp(-Math.Pow((x - 0.46) / 0.11, 2))
                + 0.50 * Math.Exp(-Math.Pow((x - 0.76) / 0.10, 2));
            _heights[i] = Math.Clamp(0.08 * envelope + level * envelope * 0.85, 0.0, 1.0);
            _peaks[i] = _heights[i];
        }
    }

    private void OnRendering(object? sender, EventArgs e)
    {
        if (!IsVisible || _isMinimized || !IsFxEnabled)
        {
            Detach();
            return;
        }

        _phase += 0.085;
        double level = IsActive ? Math.Clamp(AudioLevel, 0.0, 1.0) : 0.0;

        for (int i = 0; i < BarCount; i++)
        {
            double x = (double)i / (BarCount - 1);
            double envelope = 0.25
                + 0.48 * Math.Exp(-Math.Pow((x - 0.14) / 0.09, 2))
                + 0.36 * Math.Exp(-Math.Pow((x - 0.46) / 0.11, 2))
                + 0.52 * Math.Exp(-Math.Pow((x - 0.76) / 0.10, 2));

            double harmonic = 0.42 + 0.58 * Math.Abs(Math.Sin(_phase * 1.18 + i * 0.45));
            double baseFloor = IsActive ? 0.10 * envelope : 0.0;
            double target = Math.Clamp(baseFloor + level * envelope * harmonic * 0.94, 0.0, 1.0);

            double rate = target > _heights[i] ? 0.34 : 0.12;
            _heights[i] += (target - _heights[i]) * rate;

            if (_heights[i] >= _peaks[i])
                _peaks[i] = _heights[i];
            else
                _peaks[i] = Math.Max(_heights[i], _peaks[i] - 0.012);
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
        double barW = Math.Max(3.0, step * 0.62);
        const double segGap = 2.0;
        double segH = Math.Max(2.0, (h - segGap * (SegmentsPerBar - 1)) / SegmentsPerBar);
        Brush inactive = InactiveBrush ?? _fallbackInactive;

        for (int i = 0; i < BarCount; i++)
        {
            double x = i * step + (step - barW) * 0.5;
            int litCount = (int)Math.Round(_heights[i] * SegmentsPerBar);
            int peakSeg = _peaks[i] > 0.14 ? Math.Clamp((int)Math.Ceiling(_peaks[i] * SegmentsPerBar) - 1, 0, SegmentsPerBar - 1) : -1;

            for (int s = 0; s < SegmentsPerBar; s++)
            {
                bool lit = s < litCount;
                bool isCap = !lit && IsActive && s == peakSeg;

                double y = h - (s + 1) * segH - s * segGap;
                if (lit)
                {
                    Brush fill = s >= SegmentsPerBar - 1
                        ? _peakBrush
                        : (s >= SegmentsPerBar - 3 ? _highBrush : _normalBrush);
                    dc.DrawRectangle(fill, null, new Rect(x, y, barW, segH));
                }
                else if (isCap)
                {
                    Brush capFill = s >= SegmentsPerBar - 2 ? _peakBrush : _highBrush;
                    dc.DrawRectangle(capFill, null, new Rect(x, y + segH * 0.4, barW, Math.Max(1.5, segH * 0.5)));
                }
                else
                {
                    dc.DrawRectangle(inactive, null, new Rect(x, y, barW, segH));
                }
            }
        }
    }
}
