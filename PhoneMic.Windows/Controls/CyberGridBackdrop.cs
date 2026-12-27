using System.Windows;
using System.Windows.Media;

namespace PhoneMic.Windows.Controls;

/// <summary>
/// Subtle drifting technical HUD grid and low-opacity CRT scanlines.
/// Non-hit-testable backdrop; pauses cleanly when hidden, minimized, or FX off.
/// </summary>
public sealed class CyberGridBackdrop : FrameworkElement
{
    public static readonly DependencyProperty GridLineBrushProperty =
        DependencyProperty.Register(nameof(GridLineBrush), typeof(Brush), typeof(CyberGridBackdrop),
            new FrameworkPropertyMetadata(null, FrameworkPropertyMetadataOptions.AffectsRender));

    public static readonly DependencyProperty ScanlineAlphaProperty =
        DependencyProperty.Register(nameof(ScanlineAlpha), typeof(double), typeof(CyberGridBackdrop),
            new FrameworkPropertyMetadata(0.04, FrameworkPropertyMetadataOptions.AffectsRender));

    public static readonly DependencyProperty IsFxEnabledProperty =
        DependencyProperty.Register(nameof(IsFxEnabled), typeof(bool), typeof(CyberGridBackdrop),
            new PropertyMetadata(true, OnFxChanged));

    public Brush? GridLineBrush
    {
        get => (Brush?)GetValue(GridLineBrushProperty);
        set => SetValue(GridLineBrushProperty, value);
    }

    public double ScanlineAlpha
    {
        get => (double)GetValue(ScanlineAlphaProperty);
        set => SetValue(ScanlineAlphaProperty, value);
    }

    public bool IsFxEnabled
    {
        get => (bool)GetValue(IsFxEnabledProperty);
        set => SetValue(IsFxEnabledProperty, value);
    }

    private const double CellSize = 36.0;
    private double _offset;
    private long _lastTick;
    private bool _isHooked;
    private bool _isMinimized;
    private Window? _hostWindow;

    public CyberGridBackdrop()
    {
        IsHitTestVisible = false;
        SnapsToDevicePixels = true;
        Loaded += OnLoaded;
        Unloaded += OnUnloaded;
        IsVisibleChanged += (_, _) => UpdateLoop();
    }

    private static void OnFxChanged(DependencyObject d, DependencyPropertyChangedEventArgs e)
    {
        if (d is CyberGridBackdrop b)
        {
            b.InvalidateVisual();
            b.UpdateLoop();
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
        _lastTick = Environment.TickCount64;
        CompositionTarget.Rendering += OnRendering;
    }

    private void Detach()
    {
        if (!_isHooked) return;
        _isHooked = false;
        CompositionTarget.Rendering -= OnRendering;
    }

    private void OnRendering(object? sender, EventArgs e)
    {
        if (!IsVisible || _isMinimized || !IsFxEnabled)
        {
            Detach();
            return;
        }

        long now = Environment.TickCount64;
        long delta = now - _lastTick;
        if (delta < 40) return; // Throttle to ~25 fps for subtle zero-jank drift
        _lastTick = now;

        _offset = (_offset + delta * 0.008) % CellSize;
        InvalidateVisual();
    }

    protected override void OnRender(DrawingContext dc)
    {
        base.OnRender(dc);
        double w = ActualWidth;
        double h = ActualHeight;
        if (w <= 0 || h <= 0) return;

        Brush gridBrush = GridLineBrush ?? new SolidColorBrush(Color.FromArgb(14, 0, 240, 255));
        var gridPen = new Pen(gridBrush, 1.0);

        double startX = _offset - CellSize;
        double startY = _offset - CellSize;

        for (double x = startX; x <= w; x += CellSize)
        {
            dc.DrawLine(gridPen, new Point(x, 0), new Point(x, h));
        }

        for (double y = startY; y <= h; y += CellSize)
        {
            dc.DrawLine(gridPen, new Point(0, y), new Point(w, y));
        }

        // Low-opacity CRT scanlines
        double alpha = Math.Clamp(ScanlineAlpha, 0.0, 0.12);
        if (alpha > 0.002)
        {
            byte a = (byte)Math.Round(alpha * 255);
            var scanBrush = new SolidColorBrush(Color.FromArgb(a, 0, 0, 0));
            scanBrush.Freeze();
            for (double y = 0; y < h; y += 4.0)
            {
                dc.DrawRectangle(scanBrush, null, new Rect(0, y, w, 1.0));
            }
        }
    }
}
