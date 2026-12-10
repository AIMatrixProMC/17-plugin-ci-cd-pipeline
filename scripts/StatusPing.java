import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

/**
 * Dependency-free Minecraft Server List Ping used as a post-deploy smoke test.
 * Exit code 0 = server answered with valid status JSON, 1 = failure.
 *
 * Usage: java StatusPing.java <host> <port>
 */
public final class StatusPing {

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("usage: java StatusPing.java <host> <port>");
            System.exit(2);
        }
        String host = args[0];
        int port = Integer.parseInt(args[1]);

        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 5000);
            socket.setSoTimeout(5000);
            DataOutputStream out = new DataOutputStream(socket.getOutputStream());
            DataInputStream in = new DataInputStream(socket.getInputStream());

            // Handshake (state = 1, status)
            ByteArrayOutputStream hs = new ByteArrayOutputStream();
            DataOutputStream hsData = new DataOutputStream(hs);
            writeVarInt(hsData, 0x00);
            writeVarInt(hsData, 767); // protocol version we claim
            writeString(hsData, host);
            hsData.writeShort(port);
            writeVarInt(hsData, 1);
            writeFrame(out, hs.toByteArray());

            // Status request
            ByteArrayOutputStream req = new ByteArrayOutputStream();
            writeVarInt(new DataOutputStream(req), 0x00);
            writeFrame(out, req.toByteArray());

            int length = readVarInt(in);
            if (length <= 0 || length > 2_000_000) {
                fail("invalid frame length: " + length);
            }
            byte[] payload = new byte[length];
            in.readFully(payload);
            String json = new String(payload, StandardCharsets.UTF_8);

            if (!json.contains("\"version\"") || !json.contains("\"players\"")) {
                fail("unexpected status payload: " + json);
            }
            System.out.println("OK: server responded with valid status JSON");
            System.out.println(json);
        }
    }

    private static void fail(String message) {
        System.err.println("SMOKE TEST FAILED: " + message);
        System.exit(1);
    }

    private static void writeFrame(DataOutputStream out, byte[] payload) throws IOException {
        writeVarInt(out, payload.length);
        out.write(payload);
        out.flush();
    }

    private static void writeString(DataOutputStream out, String value) throws IOException {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        writeVarInt(out, bytes.length);
        out.write(bytes);
    }

    private static void writeVarInt(DataOutputStream out, int value) throws IOException {
        while (true) {
            if ((value & ~0x7F) == 0) {
                out.writeByte(value);
                return;
            }
            out.writeByte((value & 0x7F) | 0x80);
            value >>>= 7;
        }
    }

    private static int readVarInt(DataInputStream in) throws IOException {
        int value = 0;
        int position = 0;
        while (true) {
            byte current = in.readByte();
            value |= (current & 0x7F) << position;
            if ((current & 0x80) == 0) {
                return value;
            }
            position += 7;
            if (position >= 32) {
                throw new IOException("VarInt too big");
            }
        }
    }
}
