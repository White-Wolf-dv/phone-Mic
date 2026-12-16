using System.Buffers.Binary;

namespace PhoneMic.Windows.Core.Protocol;

/// <summary>
/// پروتکل باینری دقیقاً هماهنگ با PhoneMic.Android v1.3.0:
///   0..1  : Magic 0x504D ("PM" Little-Endian -> 0x4D, 0x50)
///   2..5  : Sequence (uint32 LE)
///   6..9  : SampleRate (int32 LE: 48000 / 44100 / 24000)
///   10    : Channels (byte: 1 Mono)
///   11    : Flags (byte: Bit 0 = Remote Paused)
///   12..  : Raw PCM 16-bit Little-Endian
/// </summary>
public readonly struct AudioPacketHeader
{
    public const ushort MagicNumber = 0x504D;
    public const int HeaderSize = 12;

    public uint Sequence { get; init; }
    public int SampleRate { get; init; }
    public byte Channels { get; init; }
    public byte Flags { get; init; }

    public bool IsRemotePaused => (Flags & 0x01) != 0;

    public static bool TryParse(ReadOnlySpan<byte> buffer, out AudioPacketHeader header, out ReadOnlySpan<byte> pcmPayload)
    {
        header = default;
        pcmPayload = default;

        if (buffer.Length < HeaderSize) return false;
        if (BinaryPrimitives.ReadUInt16LittleEndian(buffer[0..2]) != MagicNumber) return false;

        int sampleRate = BinaryPrimitives.ReadInt32LittleEndian(buffer[6..10]);
        byte channels = buffer[10];

        if (sampleRate < 8000 || sampleRate > 192000) return false;
        if (channels < 1 || channels > 2) return false;

        header = new AudioPacketHeader
        {
            Sequence = BinaryPrimitives.ReadUInt32LittleEndian(buffer[2..6]),
            SampleRate = sampleRate,
            Channels = channels,
            Flags = buffer[11]
        };

        pcmPayload = buffer[HeaderSize..];
        return true;
    }
}
