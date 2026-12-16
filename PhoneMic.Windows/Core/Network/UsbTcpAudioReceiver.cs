using System.Buffers.Binary;
using System.IO;
using System.Net;
using System.Net.Sockets;
using PhoneMic.Windows.Core.Protocol;

namespace PhoneMic.Windows.Core.Network;

public sealed class UsbTcpAudioReceiver : IDisposable
{
    private TcpListener? _listener;
    private TcpClient? _activeClient;
    private CancellationTokenSource? _cts;

    public event AudioPacketHandler? AudioReceived;
    public event Action? ClientConnected;
    public event Action? ClientDisconnected;
    public event Action<string>? ReceiverError;

    public int Port { get; private set; }

    public UsbTcpAudioReceiver(int port = 5556)
    {
        Port = port;
    }

    public void Start(int? newPort = null)
    {
        Stop();
        if (newPort.HasValue) Port = newPort.Value;

        try
        {
            _cts = new CancellationTokenSource();
            _listener = new TcpListener(IPAddress.Loopback, Port);
            _listener.Start();

            _ = Task.Run(() => AcceptLoopAsync(_cts.Token));
        }
        catch (Exception ex)
        {
            ReceiverError?.Invoke($"USB Port {Port} error: {ex.Message}");
        }
    }

    private async Task AcceptLoopAsync(CancellationToken ct)
    {
        if (_listener is null) return;

        while (!ct.IsCancellationRequested)
        {
            try
            {
                using var client = await _listener.AcceptTcpClientAsync(ct);
                _activeClient = client;
                client.NoDelay = true;
                client.ReceiveBufferSize = 32 * 1024;

                ClientConnected?.Invoke();
                await HandleClientAsync(client.GetStream(), ct);
                _activeClient = null;
                ClientDisconnected?.Invoke();
            }
            catch (OperationCanceledException) { break; }
            catch
            {
                _activeClient = null;
                ClientDisconnected?.Invoke();
            }
        }
    }

    private async Task HandleClientAsync(NetworkStream stream, CancellationToken ct)
    {
        byte[] lengthPrefix = new byte[2];
        byte[] packetBuffer = new byte[16384];

        while (!ct.IsCancellationRequested)
        {
            try
            {
                await stream.ReadExactlyAsync(lengthPrefix, ct);
                ushort packetLength = BinaryPrimitives.ReadUInt16LittleEndian(lengthPrefix);

                if (packetLength == 0 || packetLength > packetBuffer.Length)
                    break;

                await stream.ReadExactlyAsync(packetBuffer.AsMemory(0, packetLength), ct);
                DispatchPacket(packetBuffer, packetLength);
            }
            catch (EndOfStreamException) { break; }
            catch (IOException) { break; }
        }
    }

    private void DispatchPacket(byte[] buffer, int length)
    {
        if (AudioPacketHeader.TryParse(buffer.AsSpan(0, length), out var header, out var payload))
        {
            AudioReceived?.Invoke(in header, payload);
        }
    }

    public void DisconnectCurrentClient()
    {
        try { _activeClient?.Close(); } catch { }
    }

    public void Stop()
    {
        _cts?.Cancel();
        DisconnectCurrentClient();
        try { _listener?.Stop(); } catch { }
        _listener = null;
    }

    public void Dispose() => Stop();
}
