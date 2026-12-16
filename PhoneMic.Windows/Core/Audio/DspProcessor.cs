namespace PhoneMic.Windows.Core.Audio;

/// <summary>
/// پردازشگر لحظه‌ای و بدون تخصیص حافظه (Zero-GC) روی بافر PCM16
/// شامل Gain، Noise Gate نرم و Soft Limiter با tanh
/// </summary>
public sealed class DspProcessor
{
    private float _gateEnvelope = 1.0f;

    public float Gain { get; set; } = 1.0f;
    public float NoiseGateThreshold { get; set; } = 0.0f;
    public bool EnableLimiter { get; set; } = true;

    public float ProcessPcm16(byte[] pcm16, int offset, int count)
    {
        if (count < 2) return 0f;

        int end = offset + count - 1;
        bool useGate = NoiseGateThreshold > 0.001f;

        if (useGate)
        {
            double sumSq = 0;
            int sampleCount = count / 2;
            for (int i = offset; i < end; i += 2)
            {
                short raw = (short)(pcm16[i] | (pcm16[i + 1] << 8));
                float norm = raw / 32768f;
                sumSq += norm * norm;
            }

            float rms = (float)Math.Sqrt(sumSq / sampleCount);
            float targetGate = rms >= NoiseGateThreshold ? 1.0f : 0.0f;
            float smoothing = targetGate > _gateEnvelope ? 0.35f : 0.08f;
            _gateEnvelope += (targetGate - _gateEnvelope) * smoothing;
        }
        else
        {
            _gateEnvelope = 1.0f;
        }

        float peak = 0f;
        float effectiveGain = Gain * _gateEnvelope;
        bool bypassScale = Math.Abs(effectiveGain - 1.0f) < 0.005f;

        for (int i = offset; i < end; i += 2)
        {
            short sample = (short)(pcm16[i] | (pcm16[i + 1] << 8));
            float scaled = bypassScale ? (sample / 32768f) : ((sample / 32768f) * effectiveGain);

            if (EnableLimiter && Math.Abs(scaled) > 0.88f)
            {
                scaled = (float)Math.Tanh(scaled);
            }

            scaled = Math.Clamp(scaled, -1.0f, 1.0f);
            if (!bypassScale || EnableLimiter)
            {
                short finalSample = (short)(scaled * 32767f);
                pcm16[i] = (byte)(finalSample & 0xFF);
                pcm16[i + 1] = (byte)((finalSample >> 8) & 0xFF);
            }

            float abs = Math.Abs(scaled);
            if (abs > peak) peak = abs;
        }

        return peak;
    }
}
