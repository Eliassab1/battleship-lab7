package battleship.server;

/**
 * Fat-JAR entry point for the Battleship server.
 *
 * See {@code ClientLauncher} for why this indirection is required.
 */
public class ServerLauncher {
    public static void main(String[] args) {
        ServerApp.main(args);
    }
}
