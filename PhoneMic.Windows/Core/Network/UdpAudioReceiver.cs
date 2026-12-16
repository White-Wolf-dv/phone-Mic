using System.Net;
using System.Net.NetworkInformation;
using System.Net.Sockets;
using PhoneMic.Windows.Core.Protocol;

namespace PhoneMic.Windows.Core.Network;

public delegate void AudioPacketHandler(in AudioPacketHeader header, ReadOnlySpan<byte> pcmPayload);

public sealed class UdpAudioReceiver : IDisposable
{
    private Socket? _socket;
    private CancellationTokenSource? _cts;
    private uint _lastSequence;
    private bool _hasStarted;

    public event AudioPacketHandler? AudioReceived;
    public event Action<IPEndPoint>? ClientConnected;
    public event Action? ClientDisconnected;
    public event Action<int>? PacketLost;
    public event Action<string>? ReceiverError;

    public int Port { get; private set; }
    public IPEndPoint? ActiveClient { get; private set; }

    public UdpAudioReceiver(int port = 5555)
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
            _socket = new Socket(AddressFamily.InterNetwork, SocketType.Dgram, ProtocolType.Udp)
            {
                ReceiveBufferSize = 32 * 1024
            };
            _socket.SetSocketOption(SocketOptionLevel.Socket, SocketOptionName.ReuseAddress, true);
            _socket.Bind(new IPEndPoint(IPAddress.Any, Port));
            _hasStarted = false;

            _ = Task.Run(() => ReceiveLoopAsync(_cts.Token));
        }
        catch (Exception ex)
        {
            ReceiverError?.Invoke($"UDP Port {Port} error: {ex.Message}");
        }
    }

    private async Task ReceiveLoopAsync(CancellationToken ct)
    {
        if (_socket is null) return;

        // بافر ثابت بدون تخصیص مجدد حافظه در هر پکت (Zero-GC)
        byte[] recvBuffer = new byte[8192];
        EndPoint remoteEp = new IPEndPoint(IPAddress.Any, 0);

        while (!ct.IsCancellationRequested)
        {
            try
            {
                using var timeoutCts = CancellationTokenSource.CreateLinkedTokenSource(ct);
                timeoutCts.CancelAfter(TimeSpan.FromMilliseconds(2500));

                SocketReceiveFromResult result;
                try
                {
                    result = await _socket.ReceiveFromAsync(recvBuffer, SocketFlags.None, remoteEp, timeoutCts.Token);
                }
                catch (OperationCanceledException) when (!ct.IsCancellationRequested)
                {
                    if (ActiveClient is not null)
                    {
                        ActiveClient = null;
                        _hasStarted = false;
                        ClientDisconnected?.Invoke();
                    }
                    continue;
                }

                if (result.RemoteEndPoint is IPEndPoint ipEp)
                {
                    if (ActiveClient is null || !ActiveClient.Equals(ipEp))
                    {
                        ActiveClient = ipEp;
                        _hasStarted = false;
                        ClientConnected?.Invoke(ipEp);
                    }
                }

                ProcessDatagram(recvBuffer.AsSpan(0, result.ReceivedBytes));
            }
            catch (ObjectDisposedException) { break; }
            catch (SocketException) { }
        }
    }

    private void ProcessDatagram(ReadOnlySpan<byte> span)
    {
        if (!AudioPacketHeader.TryParse(span, out var header, out var payload))
            return;

        if (!_hasStarted)
        {
            _lastSequence = header.Sequence;
            _hasStarted = true;
        }
        else
        {
            if (header.Sequence <= _lastSequence)
            {
                // اگر اپ اندروید ریستارت شد و Sequence دوباره از 1 شروع شد، بپذیر
                if (header.Sequence < 10 && _lastSequence > 100)
                {
                    _lastSequence = header.Sequence;
                }
                else
                {
                    return;
                }
            }
            else
            {
                int lost = (int)(header.Sequence - _lastSequence - 1);
                if (lost > 0 && lost < 500)
                    PacketLost?.Invoke(lost);

                _lastSequence = header.Sequence;
            }
        }

        AudioReceived?.Invoke(in header, payload);
    }

    public static string GetPrimaryLocalIpAddress()
    {
        try
        {
            foreach (var ni in NetworkInterface.GetAllNetworkInterfaces())
            {
                if (ni.OperationalStatus != OperationalStatus.Up) continue;
                if (ni.NetworkInterfaceType is NetworkInterfaceType.Loopback or NetworkInterfaceType.Tunnel) continue;

                string desc = ni.Description;
                if (desc.Contains("Virtual", StringComparison.OrdinalIgnoreCase) ||
                    desc.Contains("VMware", StringComparison.OrdinalIgnoreCase) ||
                    desc.Contains("Hyper-V", StringComparison.OrdinalIgnoreCase) ||
                    desc.Contains("VPN", StringComparison.OrdinalIgnoreCase))
                    continue;

                var props = ni.GetIPProperties();
                if (props.GatewayAddresses.Count == 0) continue;

                foreach (var ua in props.UnicastAddresses)
                {
                    if (ua.Address.AddressFamily == AddressFamily.InterNetwork && !IPAddress.IsLoopback(ua.Address))
                    {
                        return ua.Address.ToString();
                    }
                }
            }
        }
        catch { }

        // Fallback به هر آدرس IPv4 فعال
        try
        {
            foreach (var ip in Dns.GetHostEntry(Dns.GetHostName()).AddressList)
            {
                if (ip.AddressFamily == AddressFamily.InterNetwork && !IPAddress.IsLoopback(ip))
                    return ip.ToString();
            }
        }
        catch { }

        return "127.0.0.1";
    }

    public void DisconnectCurrentClient()
    {
        ActiveClient = null;
        _hasStarted = false;
        ClientDisconnected?.Invoke();
    }

    public void Stop()
    {
        _cts?.Cancel();
        try { _socket?.Close(); } catch { }
        _socket?.Dispose();
        _socket = null;
        ActiveClient = null;
        _hasStarted = false;
    }

    public void Dispose() => Stop();
}
