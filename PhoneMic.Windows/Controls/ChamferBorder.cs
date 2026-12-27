using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;

namespace PhoneMic.Windows.Controls;

/// <summary>
/// Custom WPF Decorator rendering 45-degree chamfered polygon geometry with crisp hairline border
/// and optional tactical corner ticks (Cyberpunk: Edgerunners HUD geometry).
/// </summary>
public class ChamferBorder : Decorator
{
    public static readonly DependencyProperty BackgroundProperty =
        DependencyProperty.Register(nameof(Background), typeof(Brush), typeof(ChamferBorder),
            new FrameworkPropertyMetadata(null, FrameworkPropertyMetadataOptions.AffectsRender));

    public static readonly DependencyProperty BorderBrushProperty =
        DependencyProperty.Register(nameof(BorderBrush), typeof(Brush), typeof(ChamferBorder),
            new FrameworkPropertyMetadata(null, FrameworkPropertyMetadataOptions.AffectsRender));

    public static readonly DependencyProperty BorderThicknessProperty =
        DependencyProperty.Register(nameof(BorderThickness), typeof(double), typeof(ChamferBorder),
            new FrameworkPropertyMetadata(1.0,
                FrameworkPropertyMetadataOptions.AffectsMeasure |
                FrameworkPropertyMetadataOptions.AffectsArrange |
                FrameworkPropertyMetadataOptions.AffectsRender));

    public static readonly DependencyProperty CornerCutProperty =
        DependencyProperty.Register(nameof(CornerCut), typeof(double), typeof(ChamferBorder),
            new FrameworkPropertyMetadata(10.0,
                FrameworkPropertyMetadataOptions.AffectsArrange |
                FrameworkPropertyMetadataOptions.AffectsRender));

    public static readonly DependencyProperty CutTopLeftProperty =
        DependencyProperty.Register(nameof(CutTopLeft), typeof(bool), typeof(ChamferBorder),
            new FrameworkPropertyMetadata(false,
                FrameworkPropertyMetadataOptions.AffectsArrange |
                FrameworkPropertyMetadataOptions.AffectsRender));

    public static readonly DependencyProperty CutTopRightProperty =
        DependencyProperty.Register(nameof(CutTopRight), typeof(bool), typeof(ChamferBorder),
            new FrameworkPropertyMetadata(true,
                FrameworkPropertyMetadataOptions.AffectsArrange |
                FrameworkPropertyMetadataOptions.AffectsRender));

    public static readonly DependencyProperty CutBottomRightProperty =
        DependencyProperty.Register(nameof(CutBottomRight), typeof(bool), typeof(ChamferBorder),
            new FrameworkPropertyMetadata(false,
                FrameworkPropertyMetadataOptions.AffectsArrange |
                FrameworkPropertyMetadataOptions.AffectsRender));

    public static readonly DependencyProperty CutBottomLeftProperty =
        DependencyProperty.Register(nameof(CutBottomLeft), typeof(bool), typeof(ChamferBorder),
            new FrameworkPropertyMetadata(true,
                FrameworkPropertyMetadataOptions.AffectsArrange |
                FrameworkPropertyMetadataOptions.AffectsRender));

    public static readonly DependencyProperty PaddingProperty =
        DependencyProperty.Register(nameof(Padding), typeof(Thickness), typeof(ChamferBorder),
            new FrameworkPropertyMetadata(new Thickness(0),
                FrameworkPropertyMetadataOptions.AffectsMeasure |
                FrameworkPropertyMetadataOptions.AffectsArrange));

    public static readonly DependencyProperty ShowCornerTicksProperty =
        DependencyProperty.Register(nameof(ShowCornerTicks), typeof(bool), typeof(ChamferBorder),
            new FrameworkPropertyMetadata(false, FrameworkPropertyMetadataOptions.AffectsRender));

    public static readonly DependencyProperty CornerTickBrushProperty =
        DependencyProperty.Register(nameof(CornerTickBrush), typeof(Brush), typeof(ChamferBorder),
            new FrameworkPropertyMetadata(null, FrameworkPropertyMetadataOptions.AffectsRender));

    public static readonly DependencyProperty CornerTickLengthProperty =
        DependencyProperty.Register(nameof(CornerTickLength), typeof(double), typeof(ChamferBorder),
            new FrameworkPropertyMetadata(7.0, FrameworkPropertyMetadataOptions.AffectsRender));

    public static readonly DependencyProperty ClipChildProperty =
        DependencyProperty.Register(nameof(ClipChild), typeof(bool), typeof(ChamferBorder),
            new FrameworkPropertyMetadata(false, FrameworkPropertyMetadataOptions.AffectsArrange));

    public Brush? Background
    {
        get => (Brush?)GetValue(BackgroundProperty);
        set => SetValue(BackgroundProperty, value);
    }

    public Brush? BorderBrush
    {
        get => (Brush?)GetValue(BorderBrushProperty);
        set => SetValue(BorderBrushProperty, value);
    }

    public double BorderThickness
    {
        get => (double)GetValue(BorderThicknessProperty);
        set => SetValue(BorderThicknessProperty, value);
    }

    public double CornerCut
    {
        get => (double)GetValue(CornerCutProperty);
        set => SetValue(CornerCutProperty, value);
    }

    public bool CutTopLeft
    {
        get => (bool)GetValue(CutTopLeftProperty);
        set => SetValue(CutTopLeftProperty, value);
    }

    public bool CutTopRight
    {
        get => (bool)GetValue(CutTopRightProperty);
        set => SetValue(CutTopRightProperty, value);
    }

    public bool CutBottomRight
    {
        get => (bool)GetValue(CutBottomRightProperty);
        set => SetValue(CutBottomRightProperty, value);
    }

    public bool CutBottomLeft
    {
        get => (bool)GetValue(CutBottomLeftProperty);
        set => SetValue(CutBottomLeftProperty, value);
    }

    public Thickness Padding
    {
        get => (Thickness)GetValue(PaddingProperty);
        set => SetValue(PaddingProperty, value);
    }

    public bool ShowCornerTicks
    {
        get => (bool)GetValue(ShowCornerTicksProperty);
        set => SetValue(ShowCornerTicksProperty, value);
    }

    public Brush? CornerTickBrush
    {
        get => (Brush?)GetValue(CornerTickBrushProperty);
        set => SetValue(CornerTickBrushProperty, value);
    }

    public double CornerTickLength
    {
        get => (double)GetValue(CornerTickLengthProperty);
        set => SetValue(CornerTickLengthProperty, value);
    }

    public bool ClipChild
    {
        get => (bool)GetValue(ClipChildProperty);
        set => SetValue(ClipChildProperty, value);
    }

    public ChamferBorder()
    {
        SnapsToDevicePixels = true;
        UseLayoutRounding = true;
    }

    protected override Size MeasureOverride(Size constraint)
    {
        double border = Math.Max(0, BorderThickness) * 2.0;
        var pad = Padding;
        double padW = pad.Left + pad.Right + border;
        double padH = pad.Top + pad.Bottom + border;

        var child = Child;
        if (child is null)
        {
            return new Size(padW, padH);
        }

        var available = new Size(
            Math.Max(0, constraint.Width - padW),
            Math.Max(0, constraint.Height - padH));
        child.Measure(available);

        return new Size(child.DesiredSize.Width + padW, child.DesiredSize.Height + padH);
    }

    protected override Size ArrangeOverride(Size arrangeSize)
    {
        var child = Child;
        if (child is not null)
        {
            double b = Math.Max(0, BorderThickness);
            var pad = Padding;
            var rect = new Rect(
                b + pad.Left,
                b + pad.Top,
                Math.Max(0, arrangeSize.Width - b * 2.0 - pad.Left - pad.Right),
                Math.Max(0, arrangeSize.Height - b * 2.0 - pad.Top - pad.Bottom));
            child.Arrange(rect);

            if (ClipChild && CornerCut > 0.1 && rect.Width > 0 && rect.Height > 0)
            {
                double innerCut = Math.Max(0, CornerCut - Math.Max(b, Math.Min(pad.Left, pad.Top)) * 0.5);
                var clipRect = new Rect(0, 0, rect.Width, rect.Height);
                var clipGeom = BuildChamferGeometry(clipRect, innerCut, CutTopLeft, CutTopRight, CutBottomRight, CutBottomLeft);
                child.Clip = clipGeom;
            }
            else if (ClipChild)
            {
                child.Clip = null;
            }
        }

        return arrangeSize;
    }

    protected override void OnRender(DrawingContext dc)
    {
        double w = ActualWidth;
        double h = ActualHeight;
        if (w <= 0 || h <= 0) return;

        double thickness = Math.Max(0, BorderThickness);
        double half = thickness * 0.5;
        var rect = new Rect(half, half, Math.Max(0, w - thickness), Math.Max(0, h - thickness));
        if (rect.Width <= 0 || rect.Height <= 0) return;

        var geom = BuildChamferGeometry(rect, CornerCut, CutTopLeft, CutTopRight, CutBottomRight, CutBottomLeft);

        Pen? pen = null;
        if (thickness > 0 && BorderBrush is not null)
        {
            pen = new Pen(BorderBrush, thickness)
            {
                LineJoin = PenLineJoin.Miter,
                StartLineCap = PenLineCap.Square,
                EndLineCap = PenLineCap.Square
            };
        }

        if (Background is not null || pen is not null)
        {
            dc.DrawGeometry(Background, pen, geom);
        }

        if (ShowCornerTicks && CornerTickBrush is not null && CornerTickLength > 0)
        {
            double tickLen = Math.Min(CornerTickLength, Math.Min(rect.Width, rect.Height) * 0.25);
            var tickPen = new Pen(CornerTickBrush, Math.Max(1.5, thickness + 0.5))
            {
                LineJoin = PenLineJoin.Miter,
                StartLineCap = PenLineCap.Square,
                EndLineCap = PenLineCap.Square
            };

            if (!CutTopLeft)
            {
                dc.DrawLine(tickPen, new Point(rect.Left, rect.Top + tickLen), new Point(rect.Left, rect.Top));
                dc.DrawLine(tickPen, new Point(rect.Left, rect.Top), new Point(rect.Left + tickLen, rect.Top));
            }
            if (!CutBottomRight)
            {
                dc.DrawLine(tickPen, new Point(rect.Right - tickLen, rect.Bottom), new Point(rect.Right, rect.Bottom));
                dc.DrawLine(tickPen, new Point(rect.Right, rect.Bottom), new Point(rect.Right, rect.Bottom - tickLen));
            }
            if (CutTopRight)
            {
                double c = ClampCut(CornerCut, rect);
                dc.DrawLine(tickPen, new Point(rect.Right - c - tickLen * 0.6, rect.Top), new Point(rect.Right - c, rect.Top));
                dc.DrawLine(tickPen, new Point(rect.Right - c, rect.Top), new Point(rect.Right, rect.Top + c));
            }
            if (CutBottomLeft)
            {
                double c = ClampCut(CornerCut, rect);
                dc.DrawLine(tickPen, new Point(rect.Left, rect.Bottom - c), new Point(rect.Left + c, rect.Bottom));
                dc.DrawLine(tickPen, new Point(rect.Left + c, rect.Bottom), new Point(rect.Left + c + tickLen * 0.6, rect.Bottom));
            }
        }
    }

    public static StreamGeometry BuildChamferGeometry(
        Rect rect,
        double cut,
        bool topLeft,
        bool topRight,
        bool bottomRight,
        bool bottomLeft)
    {
        double c = ClampCut(cut, rect);
        var geom = new StreamGeometry();
        using (var ctx = geom.Open())
        {
            var start = topLeft ? new Point(rect.Left + c, rect.Top) : new Point(rect.Left, rect.Top);
            ctx.BeginFigure(start, true, true);

            if (topRight)
            {
                ctx.LineTo(new Point(rect.Right - c, rect.Top), true, false);
                ctx.LineTo(new Point(rect.Right, rect.Top + c), true, false);
            }
            else
            {
                ctx.LineTo(new Point(rect.Right, rect.Top), true, false);
            }

            if (bottomRight)
            {
                ctx.LineTo(new Point(rect.Right, rect.Bottom - c), true, false);
                ctx.LineTo(new Point(rect.Right - c, rect.Bottom), true, false);
            }
            else
            {
                ctx.LineTo(new Point(rect.Right, rect.Bottom), true, false);
            }

            if (bottomLeft)
            {
                ctx.LineTo(new Point(rect.Left + c, rect.Bottom), true, false);
                ctx.LineTo(new Point(rect.Left, rect.Bottom - c), true, false);
            }
            else
            {
                ctx.LineTo(new Point(rect.Left, rect.Bottom), true, false);
            }

            if (topLeft)
            {
                ctx.LineTo(new Point(rect.Left, rect.Top + c), true, false);
            }
        }

        geom.Freeze();
        return geom;
    }

    private static double ClampCut(double cut, Rect rect)
    {
        double max = Math.Min(rect.Width, rect.Height) * 0.45;
        return Math.Clamp(cut, 0, Math.Max(0, max));
    }
}
