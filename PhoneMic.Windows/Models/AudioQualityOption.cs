namespace PhoneMic.Windows.Models;

public sealed record AudioQualityOption(string Label, int SampleRate)
{
    public override string ToString() => Label;
}
