package ocsf;

import java.io.*;
import java.net.InetAddress;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;

/**
 * OCSF ConnectionToClient – one instance per connected client, running on its
 * own read-thread.  Arbitrary per-connection info can be stored via
 * {@link #setInfo}/{@link #getInfo}.
 */
public class ConnectionToClient extends Thread {

    private final Socket socket;
    private final AbstractServer server;

    private final ObjectOutputStream output;
    private final ObjectInputStream  input;

    private volatile boolean connected = true;

    /** Arbitrary per-client metadata (player number, name, …). */
    private final Map<String, Object> info = new HashMap<>();

    ConnectionToClient(Socket socket, AbstractServer server) throws IOException {
        this.socket = socket;
        this.server = server;

        // OOS must be created and flushed before OIS on both ends to avoid deadlock.
        this.output = new ObjectOutputStream(socket.getOutputStream());
        this.output.flush();
        this.input  = new ObjectInputStream(socket.getInputStream());

        setDaemon(true);
        setName("OCSF-Client-" + socket.getInetAddress());
    }

    // ── Thread body ────────────────────────────────────────────────────────

    @Override
    public void run() {
        while (connected) {
            try {
                Object msg = input.readObject();
                server.handleMessageFromClient(msg, this);
            } catch (Exception e) {
                connected = false;
                server.removeClient(this);
                break;
            }
        }
    }

    // ── Messaging ──────────────────────────────────────────────────────────

    public synchronized void sendToClient(Object message) throws IOException {
        output.writeObject(message);
        output.flush();
        output.reset(); // force re-serialise updated objects
    }

    public void closeConnection() throws IOException {
        connected = false;
        socket.close();
    }

    // ── Info map ───────────────────────────────────────────────────────────

    public void    setInfo(String key, Object value) { info.put(key, value); }
    public Object  getInfo(String key)               { return info.get(key); }

    // ── Accessors ──────────────────────────────────────────────────────────

    public InetAddress getInetAddress() { return socket.getInetAddress(); }
    public boolean     isConnected()    { return connected; }
}
