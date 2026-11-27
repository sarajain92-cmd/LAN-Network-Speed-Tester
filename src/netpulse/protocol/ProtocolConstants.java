package netpulse.protocol;

/**
 * Protocol constants, magic signatures, opcodes, and buffer sizes for NetPulse LAN testing.
 */
public class ProtocolConstants {

    // Magic Protocol Identifier (NetPulse Version 1: "NP01")
    public static final int MAGIC_HEADER = 0x4E503031;

    // Default Port
    public static final int DEFAULT_PORT = 5201;

    // Buffer chunk sizes
    public static final int BUFFER_SIZE = 64 * 1024; // 64 KB per stream chunk
    public static final int SO_TIMEOUT_MS = 15000;   // 15 seconds socket timeout

    // Protocol OpCodes (1 byte)
    public static final byte CMD_PING_REQ       = 0x01; // Client -> Server: Ping probe
    public static final byte CMD_PING_RESP      = 0x02; // Server -> Client: Pong response

    public static final byte CMD_UPLOAD_REQ     = 0x10; // Client -> Server: Request to upload N bytes
    public static final byte CMD_UPLOAD_READY   = 0x11; // Server -> Client: Server is ready to receive
    public static final byte CMD_UPLOAD_DATA    = 0x12; // Client -> Server: Raw data chunks
    public static final byte CMD_UPLOAD_ACK     = 0x13; // Server -> Client: Final upload stats & ack

    public static final byte CMD_DOWNLOAD_REQ   = 0x20; // Client -> Server: Request to download N bytes
    public static final byte CMD_DOWNLOAD_READY = 0x21; // Server -> Client: Server starting stream
    public static final byte CMD_DOWNLOAD_DATA  = 0x22; // Server -> Client: Raw data chunks
    public static final byte CMD_DOWNLOAD_ACK   = 0x23; // Client -> Server: Final download ack

    public static final byte CMD_CANCEL         = 0x30; // Client/Server cancel test
    public static final byte CMD_ERROR          = (byte) 0xFF; // Error signal

    // Sampling interval for UI speed updates
    public static final int SAMPLE_INTERVAL_MS = 100; // 100 ms per live update
}
