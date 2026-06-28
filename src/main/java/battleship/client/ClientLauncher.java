package battleship.client;

/**
 * Fat-JAR entry point for the Battleship client.
 *
 * This class must NOT extend {@code javafx.application.Application}.
 * When a class that extends Application is set as the JAR Main-Class,
 * the JVM rejects it unless JavaFX is on the module path.  Using a
 * plain launcher and delegating to Application.launch() inside
 * ClientApp avoids that check and lets the fat JAR double-click work.
 */
public class ClientLauncher {
    public static void main(String[] args) {
        ClientApp.main(args);
    }
}
