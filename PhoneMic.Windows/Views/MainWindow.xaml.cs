using System.ComponentModel;
using System.Windows;
using System.Windows.Input;
using System.Windows.Media;
using System.Windows.Media.Animation;
using PhoneMic.Windows.Controls;
using PhoneMic.Windows.ViewModels;

namespace PhoneMic.Windows.Views;

public partial class MainWindow : Window
{
    private readonly MainViewModel _viewModel;
    private Storyboard? _reactorPulseStoryboard;
    private bool _lastConnected;

    public MainWindow()
    {
        InitializeComponent();
        MaxHeight = SystemParameters.MaximizedPrimaryScreenHeight;

        _viewModel = new MainViewModel();
        DataContext = _viewModel;
        _lastConnected = _viewModel.IsConnected;

        _viewModel.PropertyChanged += OnViewModelPropertyChanged;
        Loaded += (_, _) =>
        {
            UpdateWindowChromeVisuals();
            UpdateReactorPulse();
            MotionHelper.RunPageTransition(GetActivePageElement(), _viewModel.IsFxEnabled);
        };
        StateChanged += (_, _) =>
        {
            UpdateWindowChromeVisuals();
            UpdateReactorPulse();
        };
        IsVisibleChanged += (_, _) => UpdateReactorPulse();
        Closed += (_, _) =>
        {
            _reactorPulseStoryboard?.Stop();
            _viewModel.PropertyChanged -= OnViewModelPropertyChanged;
            _viewModel.Dispose();
        };
    }

    private void OnViewModelPropertyChanged(object? sender, PropertyChangedEventArgs e)
    {
        switch (e.PropertyName)
        {
            case nameof(MainViewModel.CurrentPage):
                MotionHelper.RunPageTransition(GetActivePageElement(), _viewModel.IsFxEnabled);
                MotionHelper.RunSandevistanSweep(SandevistanSweep, ContentViewport, _viewModel.IsFxEnabled);
                MotionHelper.RunTitleGlitch(GlitchCyanTitle, GlitchCrimsonTitle, _viewModel.IsFxEnabled);
                break;

            case nameof(MainViewModel.ThemeMode):
                MotionHelper.RunSandevistanSweep(SandevistanSweep, ContentViewport, _viewModel.IsFxEnabled);
                MotionHelper.RunTitleGlitch(GlitchCyanTitle, GlitchCrimsonTitle, _viewModel.IsFxEnabled);
                break;

            case nameof(MainViewModel.IsConnected):
                if (_viewModel.IsConnected != _lastConnected)
                {
                    _lastConnected = _viewModel.IsConnected;
                    MotionHelper.RunSandevistanSweep(SandevistanSweep, ContentViewport, _viewModel.IsFxEnabled);
                    MotionHelper.RunTitleGlitch(GlitchCyanTitle, GlitchCrimsonTitle, _viewModel.IsFxEnabled);
                }
                UpdateReactorPulse();
                break;

            case nameof(MainViewModel.IsFxEnabled):
            case nameof(MainViewModel.IsListening):
            case nameof(MainViewModel.IsPaused):
                UpdateReactorPulse();
                break;
        }
    }

    private UIElement GetActivePageElement() => _viewModel.CurrentPage switch
    {
        NavPage.Settings => SettingsPageView,
        NavPage.About => AboutPageView,
        _ => HomePageView
    };

    private void UpdateWindowChromeVisuals()
    {
        bool maximized = WindowState == WindowState.Maximized;
        ShellFrame.CornerCut = maximized ? 0 : 14;
        ShellFrame.BorderThickness = maximized ? 0 : 1;

        MaxIconPath.Data = maximized
            ? Geometry.Parse("M2,0 H10 V8 M0,2 H8 V10 H0 Z")
            : Geometry.Parse("M0,0 H10 V10 H0 Z");
    }

    private void UpdateReactorPulse()
    {
        bool shouldPulse = IsVisible &&
                           WindowState != WindowState.Minimized &&
                           _viewModel.IsFxEnabled &&
                           SystemParameters.ClientAreaAnimation &&
                           _viewModel.IsListening &&
                           !_viewModel.IsPaused;

        if (!shouldPulse)
        {
            _reactorPulseStoryboard?.Stop();
            if (ReactorPulseRing.RenderTransform is ScaleTransform st)
            {
                st.ScaleX = 1.0;
                st.ScaleY = 1.0;
            }
            ReactorPulseRing.Opacity = _viewModel.IsConnected ? 0.55 : 0.25;
            return;
        }

        if (_reactorPulseStoryboard is null)
        {
            var scaleX = new DoubleAnimation
            {
                From = 0.96,
                To = 1.06,
                Duration = TimeSpan.FromMilliseconds(1400),
                AutoReverse = true,
                RepeatBehavior = RepeatBehavior.Forever,
                EasingFunction = new SineEase { EasingMode = EasingMode.EaseInOut }
            };
            var scaleY = scaleX.Clone();
            var opacity = new DoubleAnimation
            {
                From = 0.28,
                To = 0.78,
                Duration = TimeSpan.FromMilliseconds(1400),
                AutoReverse = true,
                RepeatBehavior = RepeatBehavior.Forever,
                EasingFunction = new SineEase { EasingMode = EasingMode.EaseInOut }
            };

            Storyboard.SetTarget(scaleX, ReactorPulseRing);
            Storyboard.SetTargetProperty(scaleX, new PropertyPath("(UIElement.RenderTransform).(ScaleTransform.ScaleX)"));
            Storyboard.SetTarget(scaleY, ReactorPulseRing);
            Storyboard.SetTargetProperty(scaleY, new PropertyPath("(UIElement.RenderTransform).(ScaleTransform.ScaleY)"));
            Storyboard.SetTarget(opacity, ReactorPulseRing);
            Storyboard.SetTargetProperty(opacity, new PropertyPath(UIElement.OpacityProperty));

            _reactorPulseStoryboard = new Storyboard();
            _reactorPulseStoryboard.Children.Add(scaleX);
            _reactorPulseStoryboard.Children.Add(scaleY);
            _reactorPulseStoryboard.Children.Add(opacity);
        }

        _reactorPulseStoryboard.Begin(this, true);
    }

    private void TitleBar_MouseLeftButtonDown(object sender, MouseButtonEventArgs e)
    {
        if (e.ClickCount == 2)
        {
            ToggleMaximize();
        }
        else if (e.LeftButton == MouseButtonState.Pressed)
        {
            DragMove();
        }
    }

    private void Minimize_Click(object sender, RoutedEventArgs e) => WindowState = WindowState.Minimized;

    private void Maximize_Click(object sender, RoutedEventArgs e) => ToggleMaximize();

    private void Close_Click(object sender, RoutedEventArgs e) => Close();

    private void ToggleMaximize()
    {
        WindowState = WindowState == WindowState.Maximized
            ? WindowState.Normal
            : WindowState.Maximized;
    }
}
