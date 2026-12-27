using System.Windows;
using System.Windows.Media;

namespace PhoneMic.Windows.Controls;

/// <summary>
/// Authentic 20-segment Edgerunners VU meter:
/// segments 0..12 = cyan, 13..16 = hazard yellow, 17..19 = overload crimson.
/// Smooth peak hold and decay; pauses rendering when hidden or minimized.
/// </summary>
public sealed class VuMeterControl : FrameworkElement
{
    public static readonly DependencyProperty AudioLevelProperty =
        DependencyProperty.Register(nameof(AudioLevel), typeof(double), typeof(VuMeterControl),
            new PropertyMetadata(0.0, OnVisualInputChanged));

    public static readonly DependencyProperty IsActiveProperty =
        DependencyProperty.Register(nameof(IsActive), typeof(bool), typeof(VuMeterControl),
            new PropertyMetadata(true, OnVisualInputChanged));

    public static readonly DependencyProperty IsFxEnabledProperty =
        DependencyProperty.Register(nameof(IsFxEnabled), typeof(bool), typeof(VuMeterControl),
            new PropertyMetadata(true, OnVisualInputChanged));

    public static readonly DependencyProperty NormalColorProperty =
        DependencyProperty.Register(nameof(NormalColor), typeof(Color), typeof(VuMeterControl),
            new PropertyMetadata(Color.FromRgb(0x00, 0xF0, 0xFF), OnPaletteChanged));

    public static readonly DependencyProperty HighColorProperty =
        DependencyProperty.Register(nameof(HighColor), typeof(Color), typeof(VuMeterControl),
            new PropertyMetadata(Color.FromRgb(0xFC, 0xEE, 0x0A), OnPaletteChanged));

    public static readonly DependencyProperty PeakColorProperty =
        DependencyProperty.Register(nameof(PeakColor), typeof(Color), typeof(VuMeterControl),
            new PropertyMetadata(Color.FromRgb(0xFF, 0x2A, 0x5F), OnPaletteChanged));

    public static readonly DependencyProperty InactiveBrushProperty =
        DependencyProperty.Register(nameof(InactiveBrush), typeof(Brush), typeof(VuMeterControl),
            new FrameworkPropertyMetadata(null, FrameworkPropertyMetadataOptions.AffectsRender));

    public static readonly DependencyProperty YellowBorderBrushProperty =
        DependencyProperty.Register(nameof(YellowBorderBrush), typeof(Brush), typeof(VuMeterControl),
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

    public Brush? YellowBorderBrush
    {
        get => (Brush?)GetValue(YellowBorderBrushProperty);
        set => SetValue(YellowBorderBrushProperty, value);
    }

    private const int SegmentCount = 20;
    private const int HighStartIndex = 13;
    private const int PeakStartIndex = 17;

    private double _displayLevel;
    private double _peakHold;
    private int _peakHoldFrames;
    private bool _isRenderingHooked;
    private Window? _hostWindow;
    private bool _isMinimized;

    private SolidColorBrush _normalBrush;
    private SolidColorBrush _highBrush;
    private SolidColorBrush _peakBrush;
    private SolidColorBrush _fallbackInactive;

    public VuMeterControl()
    {
        SnapsToDevicePixels = true;
        UseLayoutRounding = true;

        _normalBrush = MakeFrozenBrush(NormalColor);
        _highBrush = MakeFrozenBrush(HighColor);
        _peakBrush = MakeFrozenBrush(PeakColor);
        _fallbackInactive = MakeFrozenBrush(Color.FromRgb(0x19, 0x21, 0x30));

        Loaded += OnLoaded;
        Unloaded += OnUnloaded;
        IsVisibleChanged += (_, _) => UpdateRenderLoop();
    }

    private static SolidColorBrush MakeFrozenBrush(Color c)
    {
        var b = new SolidColorBrush(c);
        b.Freeze();
        return b;
    }

    private static void OnPaletteChanged(DependencyObject d, DependencyPropertyChangedEventArgs e)
    {
        if (d is VuMeterControl v)
        {
            v._normalBrush = MakeFrozenBrush(v.NormalColor);
            v._highBrush = MakeFrozenBrush(v.HighColor);
            v._peakBrush = MakeFrozenBrush(v.PeakColor);
            v.InvalidateVisual();
        }
    }

    private static void OnVisualInputChanged(DependencyObject d, DependencyPropertyChangedEventArgs e)
    {
        if (d is VuMeterControl v)
        {
            if (!v.IsFxEnabled || !v.IsActive)
            {
                v._displayLevel = v.IsActive ? Math.Clamp(v.AudioLevel, 0.0, 1.0) : 0.0;
                v._peakHold = v._displayLevel;
            }
            v.InvalidateVisual();
            v.UpdateRenderLoop();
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
        UpdateRenderLoop();
    }

    private void OnUnloaded(object sender, RoutedEventArgs e)
    {
        if (_hostWindow is not null)
        {
            _hostWindow.StateChanged -= OnHostStateChanged;
            _hostWindow = null;
        }
        DetachRendering();
    }

    private void OnHostStateChanged(object? sender, EventArgs e)
    {
        if (_hostWindow is not null)
        {
            _isMinimized = _hostWindow.WindowState == WindowState.Minimized;
            UpdateRenderLoop();
        }
    }

    private void UpdateRenderLoop()
    {
        bool shouldRun = IsLoaded && IsVisible && !_isMinimized && IsFxEnabled &&
                         (IsActive || _displayLevel > 0.002 || _peakHold > 0.002);
        if (shouldRun) AttachRendering();
        else DetachRendering();
    }

    private void AttachRendering()
    {
        if (_isRenderingHooked) return;
        _isRenderingHooked = true;
        CompositionTarget.Rendering += OnRendering;
    }

    private void DetachRendering()
    {
        if (!_isRenderingHooked) return;
        _isRenderingHooked = false;
        CompositionTarget.Rendering -= OnRendering;
    }

    private void OnRendering(object? sender, EventArgs e)
    {
        if (!IsVisible || _isMinimized)
        {
            DetachRendering();
            return;
        }

        double target = IsActive ? Math.Clamp(AudioLevel, 0.0, 1.0) : 0.0;
        double prevDisplay = _displayLevel;
        double prevPeak = _peakHold;

        double rate = target > _displayLevel ? 0.42 : 0.14;
        _displayLevel += (target - _displayLevel) * rate;
        if (_displayLevel < 0.002 && target == 0) _displayLevel = 0;

        if (_displayLevel >= _peakHold)
        {
            _peakHold = _displayLevel;
            _peakHoldFrames = 24;
        }
        else if (_peakHoldFrames > 0)
        {
            _peakHoldFrames--;
        }
        else
        {
            _peakHold = Math.Max(_displayLevel, _peakHold - 0.018);
            if (_peakHold < 0.002) _peakHold = 0;
        }

        if (Math.Abs(_displayLevel - prevDisplay) > 0.001 || Math.Abs(_peakHold - prevPeak) > 0.001)
        {
            InvalidateVisual();
        }

        if (!IsActive && _displayLevel == 0 && _peakHold == 0)
        {
            DetachRendering();
        }
    }

    protected override void OnRender(DrawingContext dc)
    {
        base.OnRender(dc);
        double w = ActualWidth;
        double h = ActualHeight;
        if (w <= 0 || h <= 0) return;

        const double gap = 3.0;
        double segW = (w - gap * (SegmentCount - 1)) / SegmentCount;
        if (segW <= 1) return;

        double level = IsFxEnabled ? _displayLevel : (IsActive ? Math.Clamp(AudioLevel, 0.0, 1.0) : 0.0);
        int activeCount = (int)Math.Round(level * SegmentCount);
        int peakIndex = _peakHold > 0.04 ? Math.Clamp((int)Math.Ceiling(_peakHold * SegmentCount) - 1, 0, SegmentCount - 1) : -1;

        Brush inactive = InactiveBrush ?? _fallbackInactive;
        Pen? yellowBorder = YellowBorderBrush is not null ? new Pen(YellowBorderBrush, 0.75) : null;

        for (int i = 0; i < SegmentCount; i++)
        {
            double x = i * (segW + gap);
            bool isLit = i < activeCount;
            bool isPeakTick = !isLit && IsActive && i == peakIndex;

            Brush fill = inactive;
            Pen? stroke = null;

            if (isLit || isPeakTick)
            {
                if (i >= PeakStartIndex)
                {
                    fill = _peakBrush;
                }
                else if (i >= HighStartIndex)
                {
                    fill = _highBrush;
                    stroke = yellowBorder;
                }
                else
                {
                    fill = _normalBrush;
                }
            }

            double barY = isPeakTick ? 2.0 : 0.0;
            double barH = isPeakTick ? Math.Max(4.0, h - 4.0) : h;

            dc.DrawRectangle(fill, stroke, new Rect(x, barY, segW, barH));
        }
    }
}
