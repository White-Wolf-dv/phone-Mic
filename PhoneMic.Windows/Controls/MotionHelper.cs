using System.Windows;
using System.Windows.Media;
using System.Windows.Media.Animation;

namespace PhoneMic.Windows.Controls;

/// <summary>
/// Damped harmonic oscillator easing for snappy hover/reveal overshoot.
/// </summary>
public sealed class SpringEase : EasingFunctionBase
{
    public static readonly DependencyProperty DampingProperty =
        DependencyProperty.Register(nameof(Damping), typeof(double), typeof(SpringEase),
            new PropertyMetadata(5.2));

    public static readonly DependencyProperty FrequencyProperty =
        DependencyProperty.Register(nameof(Frequency), typeof(double), typeof(SpringEase),
            new PropertyMetadata(8.0));

    public double Damping
    {
        get => (double)GetValue(DampingProperty);
        set => SetValue(DampingProperty, value);
    }

    public double Frequency
    {
        get => (double)GetValue(FrequencyProperty);
        set => SetValue(FrequencyProperty, value);
    }

    protected override double EaseInCore(double normalizedTime)
    {
        if (normalizedTime <= 0) return 0;
        if (normalizedTime >= 1) return 1;

        double decay = Math.Exp(-Damping * normalizedTime);
        double osc = Math.Cos(Frequency * normalizedTime);
        double endDecay = Math.Exp(-Damping);
        double endOsc = Math.Cos(Frequency);

        double raw = 1.0 - decay * osc;
        double end = 1.0 - endDecay * endOsc;
        return end > 0.0001 ? raw / end : normalizedTime;
    }

    protected override Freezable CreateInstanceCore() => new SpringEase();
}

/// <summary>
/// GPU-composited motion primitives for Cyberpunk: Edgerunners HUD transitions.
/// Strictly animates RenderTransform (Translate/Scale) and Opacity.
/// </summary>
public static class MotionHelper
{
    public static readonly DependencyProperty IsFxEnabledProperty =
        DependencyProperty.RegisterAttached(
            "IsFxEnabled",
            typeof(bool),
            typeof(MotionHelper),
            new PropertyMetadata(true));

    public static void SetIsFxEnabled(DependencyObject element, bool value) =>
        element.SetValue(IsFxEnabledProperty, value);

    public static bool GetIsFxEnabled(DependencyObject element) =>
        (bool)element.GetValue(IsFxEnabledProperty);

    public static bool IsMotionAllowed(bool isFxEnabled) =>
        isFxEnabled && SystemParameters.ClientAreaAnimation;

    /// <summary>
    /// Ensures an element has a standalone TranslateTransform on RenderTransform.
    /// </summary>
    public static TranslateTransform EnsureTranslateTransform(UIElement element)
    {
        if (element.RenderTransform is TranslateTransform existing && !existing.IsFrozen)
            return existing;

        var tt = new TranslateTransform();
        element.RenderTransform = tt;
        return tt;
    }

    /// <summary>
    /// Runs a diagonal Sandevistan energy band sweep across the content viewport (~320ms).
    /// </summary>
    public static void RunSandevistanSweep(FrameworkElement? sweepBand, FrameworkElement? container, bool isFxEnabled)
    {
        if (sweepBand is null || container is null) return;
        if (!IsMotionAllowed(isFxEnabled))
        {
            sweepBand.Visibility = Visibility.Collapsed;
            return;
        }

        double width = container.ActualWidth > 0 ? container.ActualWidth : 800;
        double bandWidth = sweepBand.Width > 0 && !double.IsNaN(sweepBand.Width) ? sweepBand.Width : 280;

        sweepBand.Visibility = Visibility.Visible;
        var translate = EnsureSweepTranslate(sweepBand);

        var moveAnim = new DoubleAnimation
        {
            From = -bandWidth * 1.15,
            To = width + bandWidth * 0.65,
            Duration = TimeSpan.FromMilliseconds(320),
            EasingFunction = new CubicEase { EasingMode = EasingMode.EaseOut }
        };

        var fadeAnim = new DoubleAnimationUsingKeyFrames
        {
            Duration = TimeSpan.FromMilliseconds(320)
        };
        fadeAnim.KeyFrames.Add(new LinearDoubleKeyFrame(0.0, KeyTime.FromPercent(0.0)));
        fadeAnim.KeyFrames.Add(new LinearDoubleKeyFrame(0.95, KeyTime.FromPercent(0.22)));
        fadeAnim.KeyFrames.Add(new LinearDoubleKeyFrame(0.85, KeyTime.FromPercent(0.70)));
        fadeAnim.KeyFrames.Add(new LinearDoubleKeyFrame(0.0, KeyTime.FromPercent(1.0)));

        fadeAnim.Completed += (_, _) =>
        {
            sweepBand.Visibility = Visibility.Collapsed;
        };

        translate.BeginAnimation(TranslateTransform.XProperty, moveAnim, HandoffBehavior.SnapshotAndReplace);
        sweepBand.BeginAnimation(UIElement.OpacityProperty, fadeAnim, HandoffBehavior.SnapshotAndReplace);
    }

    private static TranslateTransform EnsureSweepTranslate(FrameworkElement sweepBand)
    {
        if (sweepBand.RenderTransform is TransformGroup group && !group.IsFrozen)
        {
            foreach (var t in group.Children)
            {
                if (t is TranslateTransform tt)
                    return tt;
            }
        }

        var newTranslate = new TranslateTransform();
        var newGroup = new TransformGroup();
        newGroup.Children.Add(new SkewTransform(-18, 0));
        newGroup.Children.Add(newTranslate);
        sweepBand.RenderTransform = newGroup;
        return newTranslate;
    }

    /// <summary>
    /// Runs a brief ~300ms chromatic split flash on duplicate cyan and crimson title layers.
    /// </summary>
    public static void RunTitleGlitch(UIElement? cyanLayer, UIElement? crimsonLayer, bool isFxEnabled)
    {
        if (cyanLayer is null || crimsonLayer is null) return;
        if (!IsMotionAllowed(isFxEnabled))
        {
            cyanLayer.Opacity = 0;
            crimsonLayer.Opacity = 0;
            return;
        }

        var cyanT = EnsureTranslateTransform(cyanLayer);
        var crimsonT = EnsureTranslateTransform(crimsonLayer);

        var cyanX = new DoubleAnimationUsingKeyFrames { Duration = TimeSpan.FromMilliseconds(300) };
        cyanX.KeyFrames.Add(new DiscreteDoubleKeyFrame(0, KeyTime.FromPercent(0.0)));
        cyanX.KeyFrames.Add(new DiscreteDoubleKeyFrame(-5, KeyTime.FromPercent(0.14)));
        cyanX.KeyFrames.Add(new DiscreteDoubleKeyFrame(3, KeyTime.FromPercent(0.32)));
        cyanX.KeyFrames.Add(new DiscreteDoubleKeyFrame(-3, KeyTime.FromPercent(0.54)));
        cyanX.KeyFrames.Add(new DiscreteDoubleKeyFrame(2, KeyTime.FromPercent(0.76)));
        cyanX.KeyFrames.Add(new DiscreteDoubleKeyFrame(0, KeyTime.FromPercent(1.0)));

        var crimsonX = new DoubleAnimationUsingKeyFrames { Duration = TimeSpan.FromMilliseconds(300) };
        crimsonX.KeyFrames.Add(new DiscreteDoubleKeyFrame(0, KeyTime.FromPercent(0.0)));
        crimsonX.KeyFrames.Add(new DiscreteDoubleKeyFrame(5, KeyTime.FromPercent(0.14)));
        crimsonX.KeyFrames.Add(new DiscreteDoubleKeyFrame(-4, KeyTime.FromPercent(0.32)));
        crimsonX.KeyFrames.Add(new DiscreteDoubleKeyFrame(3, KeyTime.FromPercent(0.54)));
        crimsonX.KeyFrames.Add(new DiscreteDoubleKeyFrame(-2, KeyTime.FromPercent(0.76)));
        crimsonX.KeyFrames.Add(new DiscreteDoubleKeyFrame(0, KeyTime.FromPercent(1.0)));

        var alphaFlash = new DoubleAnimationUsingKeyFrames { Duration = TimeSpan.FromMilliseconds(300) };
        alphaFlash.KeyFrames.Add(new DiscreteDoubleKeyFrame(0.0, KeyTime.FromPercent(0.0)));
        alphaFlash.KeyFrames.Add(new DiscreteDoubleKeyFrame(0.82, KeyTime.FromPercent(0.10)));
        alphaFlash.KeyFrames.Add(new DiscreteDoubleKeyFrame(0.42, KeyTime.FromPercent(0.38)));
        alphaFlash.KeyFrames.Add(new DiscreteDoubleKeyFrame(0.75, KeyTime.FromPercent(0.58)));
        alphaFlash.KeyFrames.Add(new DiscreteDoubleKeyFrame(0.0, KeyTime.FromPercent(1.0)));

        cyanT.BeginAnimation(TranslateTransform.XProperty, cyanX, HandoffBehavior.SnapshotAndReplace);
        crimsonT.BeginAnimation(TranslateTransform.XProperty, crimsonX, HandoffBehavior.SnapshotAndReplace);
        cyanLayer.BeginAnimation(UIElement.OpacityProperty, alphaFlash, HandoffBehavior.SnapshotAndReplace);
        crimsonLayer.BeginAnimation(UIElement.OpacityProperty, alphaFlash, HandoffBehavior.SnapshotAndReplace);
    }

    /// <summary>
    /// Smooth GPU-composited view entrance: Opacity 0->1 and TranslateY 14->0.
    /// Zero Width/Height/Margin layout animation.
    /// </summary>
    public static void RunPageTransition(UIElement? pageElement, bool isFxEnabled)
    {
        if (pageElement is null) return;
        var translate = EnsureTranslateTransform(pageElement);

        if (!IsMotionAllowed(isFxEnabled))
        {
            translate.BeginAnimation(TranslateTransform.YProperty, null);
            pageElement.BeginAnimation(UIElement.OpacityProperty, null);
            translate.Y = 0;
            pageElement.Opacity = 1.0;
            return;
        }

        var slideAnim = new DoubleAnimation
        {
            From = 14.0,
            To = 0.0,
            Duration = TimeSpan.FromMilliseconds(260),
            EasingFunction = new SpringEase { Damping = 6.0, Frequency = 7.2, EasingMode = EasingMode.EaseIn }
        };

        var fadeAnim = new DoubleAnimation
        {
            From = 0.0,
            To = 1.0,
            Duration = TimeSpan.FromMilliseconds(200),
            EasingFunction = new CubicEase { EasingMode = EasingMode.EaseOut }
        };

        translate.BeginAnimation(TranslateTransform.YProperty, slideAnim, HandoffBehavior.SnapshotAndReplace);
        pageElement.BeginAnimation(UIElement.OpacityProperty, fadeAnim, HandoffBehavior.SnapshotAndReplace);
    }
}
