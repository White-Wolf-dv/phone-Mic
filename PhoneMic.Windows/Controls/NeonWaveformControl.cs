using System.Windows;
using System.Windows.Media;

namespace PhoneMic.Windows.Controls;

/// <summary>
/// Edgerunners segmented angular waveform flank bars.
/// Cyan normal bars, hazard yellow high ticks, crimson peak overdrive ticks (>= 0.85).
/// Pauses when hidden, minimized, or FX disabled.
/// </summary>
public sealed class NeonWaveformControl : FrameworkElement
{
    public static readonly DependencyProperty AudioLevelProperty =
        DependencyProperty.Register(nameof(AudioLevel), typeof(double), typeof(NeonWaveformControl),
            new PropertyMetadata(0.0, OnStateChanged));

    public static readonly DependencyProperty IsActiveProperty =
        DependencyProperty.Register(nameof(IsActive), typeof(bool), typeof(NeonWaveformControl),
            new PropertyMetadata(true, OnStateChanged));

    public static readonly DependencyProperty IsRightSideProperty =
        DependencyProperty.Register(nameof(IsRightSide), typeof(bool), typeof(NeonWaveformControl),
            new PropertyMetadata(false, OnStateChanged));

    public static readonly DependencyProperty IsFxEnabledProperty =
        DependencyProperty.Register(nameof(IsFxEnabled), typeof(bool), typeof(NeonWaveformControl),
            new PropertyMetadata(true, OnStateChanged));

    public static readonly DependencyProperty NormalColorProperty =
        DependencyProperty.Register(nameof(NormalColor), typeof(Color), typeof(NeonWaveformControl),
            new PropertyMetadata(Color.FromRgb(0x00, 0xF0, 0xFF), OnPaletteChanged));

    public static readonly DependencyProperty HighColorProperty =
        DependencyProperty.Register(nameof(HighColor), typeof(Color), typeof(NeonWaveformControl),
            new PropertyMetadata(Color.FromRgb(0xFC, 0xEE, 0x0A), OnPaletteChanged));

    public static readonly DependencyProperty PeakColorProperty =
        DependencyProperty.Register(nameof(PeakColor), typeof(Color), typeof(NeonWaveformControl),
            new PropertyMetadata(Color.FromRgb(0xFF, 0x2A, 0x5F), OnPaletteChanged));

    public static readonly DependencyProperty InactiveBrushProperty =
        DependencyProperty.Register(nameof(InactiveBrush), typeof(Brush), typeof(NeonWaveformControl),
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

    public bool IsRightSide
    {
        get => (bool)GetValue(IsRightSideProperty);
        set => SetValue(IsRightSideProperty, value);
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

    private const int BarCount = 11;
    private const int HalfSegments = 6;

    private readonly double[] _barHeights = new double[BarCount];
    private double _phase;
    private bool _isHooked;
    private bool _isMinimized;
    private Window? _hostWindow;

    private SolidColorBrush _normalBrush;
    private SolidColorBrush _highBrush;
    private SolidColorBrush _peakBrush;
    private SolidColorBrush _fallbackInactive;

    public NeonWaveformControl()
    {
        SnapsToDevicePixels = true;
        UseLayoutRounding = true;

        _normalBrush = MakeFrozen(NormalColor);
        _highBrush = MakeFrozen(HighColor);
        _peakBrush = MakeFrozen(PeakColor);
        _fallbackInactive = MakeFrozen(Color.FromArgb(40, 91, 108, 138));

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
        if (d is NeonWaveformControl w)
        {
            w._normalBrush = MakeFrozen(w.NormalColor);
            w._highBrush = MakeFrozen(w.HighColor);
            w._peakBrush = MakeFrozen(w.PeakColor);
            w.InvalidateVisual();
        }
    }

    private static void OnStateChanged(DependencyObject d, DependencyPropertyChangedEventArgs e)
    {
        if (d is NeonWaveformControl w)
        {
            if (!w.IsFxEnabled)
            {
                w.UpdateStaticLevels();
                w.InvalidateVisual();
            }
            w.UpdateLoop();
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
            double normX = (double)i / (BarCount - 1);
            double ramp = IsRightSide ? (1.0 - normX * 0.72) : (0.28 + normX * 0.72);
            _barHeights[i] = Math.Clamp(0.08 * ramp + level * ramp * 0.90, 0.0, 1.0);
        }
    }

    private void OnRendering(object? sender, EventArgs e)
    {
        if (!IsVisible || _isMinimized || !IsFxEnabled)
        {
            Detach();
            return;
        }

        _phase += 0.11;
        double level = IsActive ? Math.Clamp(AudioLevel, 0.0, 1.0) : 0.0;

        for (int i = 0; i < BarCount; i++)
        {
            double normX = (double)i / (BarCount - 1);
            double envelope = IsRightSide
                ? Math.Sin((1.0 - normX * 0.85) * Math.PI * 0.65)
                : Math.Sin((0.15 + normX * 0.85) * Math.PI * 0.65);

            double wave = 0.56 + 0.44 * Math.Sin(_phase + i * 0.78 + (IsRightSide ? 1.85 : 0.0));
            double idleFloor = IsActive ? 0.12 * envelope : 0.04 * envelope;
            double target = idleFloor + level * envelope * wave * 0.94;

            double speed = target > _barHeights[i] ? 0.36 : 0.14;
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

        double colStep = w / BarCount;
        double barW = Math.Max(4.0, colStep * 0.58);
        double centerY = h * 0.5;
        double segGap = 2.0;
        double halfH = centerY - 2.0;
        double segH = Math.Max(2.5, (halfH - segGap * HalfSegments) / HalfSegments);
        double level = IsActive ? Math.Clamp(AudioLevel, 0.0, 1.0) : 0.0;
        bool isOverdrive = level >= 0.85;

        Brush inactive = InactiveBrush ?? _fallbackInactive;

        for (int i = 0; i < BarCount; i++)
        {
            double x = i * colStep + (colStep - barW) * 0.5;
            int litCount = Math.Clamp((int)Math.Round(_barHeights[i] * HalfSegments), IsActive ? 1 : 0, HalfSegments);

            for (int s = 0; s < HalfSegments; s++)
            {
                bool lit = s < litCount;
                Brush fill;

                if (!lit)
                {
                    fill = inactive;
                }
                else if (s == HalfSegments - 1 && (isOverdrive || _barHeights[i] > 0.86))
                {
                    fill = _peakBrush;
                }
                else if (s >= HalfSegments - 2 && (_barHeights[i] > 0.62 || isOverdrive))
                {
                    fill = _highBrush;
                }
                else
                {
                    fill = _normalBrush;
                }

                double topY = centerY - (s + 1) * (segH + segGap) + segGap * 0.5;
                double botY = centerY + s * (segH + segGap) + segGap * 0.5;

                dc.DrawRectangle(fill, null, new Rect(x, topY, barW, segH));
                dc.DrawRectangle(fill, null, new Rect(x, botY, barW, segH));
            }
        }
    }
}
