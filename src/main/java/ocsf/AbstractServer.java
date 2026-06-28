package ocsf;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * OCSF AbstractServer – listens for client connections and dispatches
 * messages to {@link #handleMessageFromClient}.
 */
public abstract class AbstractServer {

    private final int port;
    private ServerSocket serverSocket;
    private Thread listenerThread;
    private volatile boolean listening = false;

    private final List<ConnectionToClient> clientList = new CopyOnWriteArrayList<>();

    public AbstractServer(int port) {
        this.port = port;
    }

    // ── Lifecycle ──────────────────────────────────────────────────────────

    public void listen() throws IOException {
        if (listening) return;
        serverSocket = new ServerSocket(port);
        listening = true;
        listenerThread = new Thread(this::acceptLoop, "OCSF-Accept");
        listenerThread.setDaemon(true);
        listenerThread.start();
        serverStarted();
    }

    private void acceptLoop() {
        while (listening) {
            try {
                Socket socket = serverSocket.accept();
                ConnectionToClient client = new ConnectionToClient(socket, this);
                clientList.add(client);
                clientConnected(client);
                client.start();
            } catch (IOException e) {
                if (listening) {
                    listening = false;
                    serverStopped();
                }
            }
        }
    }

    public void stopListening() {
        listening = false;
        try {
            if (serverSocket != null) serverSocket.close();
        } catch (IOException ignored) {}
    }

    public void close() throws IOException {
        stopListening();
        for (ConnectionToClient c : clientList) {
            try { c.closeConnection(); } catch (IOException ignored) {}
        }
        clientList.clear();
    }

    // ── Messaging ──────────────────────────────────────────────────────────

    public void sendToAllClients(Object message) {
        for (ConnectionToClient c : clientList) {
            try { c.sendToClient(message); } catch (IOException ignored) {}
        }
    }

    // ── Internal: called by ConnectionToClient ─────────────────────────────

    void removeClient(ConnectionToClient client) {
        clientList.remove(client);
        clientDisconnected(client);
    }

    // ── Abstract / hook methods ────────────────────────────────────────────

    protected abstract void handleMessageFromClient(Object message, ConnectionToClient client);

    protected void clientConnected(ConnectionToClient client) {}
    protected void clientDisconnected(ConnectionToClient client) {}
    protected void serverStarted() {}
    protected void serverStopped() {}

    // ── Accessors ──────────────────────────────────────────────────────────

    public int getPort() { return port; }
    public boolean isListening() { return listening; }
    public List<ConnectionToClient> getClientConnections() {
        return Collections.unmodifiableList(clientList);
    }
    public int getNumberOfClients() { return clientList.size(); }
}
