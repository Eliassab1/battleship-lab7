package ocsf;

import java.io.*;
import java.net.Socket;

/**
 * OCSF AbstractClient – opens a TCP connection to an {@link AbstractServer}
 * and delivers incoming messages to {@link #handleMessageFromServer}.
 */
public abstract class AbstractClient extends Thread {

    private final String host;
    private final int    port;

    private Socket             socket;
    private ObjectOutputStream output;
    private ObjectInputStream  input;

    private volatile boolean connected = false;

    public AbstractClient(String host, int port) {
        this.host = host;
        this.port = port;
        setDaemon(true);
        setName("OCSF-Client");
    }

    // ── Lifecycle ──────────────────────────────────────────────────────────

    public void openConnection() throws IOException {
        socket  = new Socket(host, port);

        // OOS first (matches server side)
        output = new ObjectOutputStream(socket.getOutputStream());
        output.flush();
        input  = new ObjectInputStream(socket.getInputStream());

        connected = true;
        start();
        connectionEstablished();
    }

    public void closeConnection() throws IOException {
        connected = false;
        socket.close();
    }

    // ── Thread body ────────────────────────────────────────────────────────

    @Override
    public void run() {
        while (connected) {
            try {
                Object msg = input.readObject();
                handleMessageFromServer(msg);
            } catch (Exception e) {
                connected = false;
                connectionException(e);
                break;
            }
        }
    }

    // ── Messaging ──────────────────────────────────────────────────────────

    public synchronized void sendToServer(Object message) throws IOException {
        output.writeObject(message);
        output.flush();
        output.reset();
    }

    // ── Abstract / hook methods ────────────────────────────────────────────

    protected abstract void handleMessageFromServer(Object message);

    protected void connectionEstablished() {}
    protected void connectionException(Exception e) {}

    // ── Accessors ──────────────────────────────────────────────────────────

    public boolean isConnected() { return connected; }
    public String  getHost()     { return host; }
    public int     getPort()     { return port; }
}
