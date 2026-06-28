package battleship.server;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * JavaFX console for launching and monitoring the Battleship server.
 *
 * <p>Run with: {@code mvn javafx:run@server}
 */
public class ServerApp extends Application {

    private static final int DEFAULT_PORT = 5000;

    private BattleshipServer server;
    private TextArea         logArea;
    private Label            statusLabel;
    private Button           startStopBtn;
    private TextField        portField;

    @Override
    public void start(Stage stage) {
        stage.setTitle("Battleship Server");

        // ── Port row ──
        Label portLbl = new Label("Port:");
        portLbl.setStyle("-fx-text-fill:#aabbcc;-fx-font-size:13px;");

        portField = new TextField(String.valueOf(DEFAULT_PORT));
        portField.setPrefWidth(80);
        portField.setStyle("-fx-background-color:#0a1628;-fx-text-fill:white;"
                + "-fx-border-color:#1e3a5f;-fx-border-radius:4;-fx-background-radius:4;");

        startStopBtn = new Button("Start Server");
        startStopBtn.setStyle("-fx-background-color:#0a5a2a;-fx-text-fill:white;"
                + "-fx-font-weight:bold;-fx-background-radius:5;-fx-padding:6 16;");
        startStopBtn.setOnAction(e -> toggleServer());

        HBox portRow = new HBox(10, portLbl, portField, startStopBtn);
        portRow.setAlignment(Pos.CENTER_LEFT);
        portRow.setPadding(new Insets(12, 16, 8, 16));

        // ── IP info ──
        String localIp = "unknown";
        try { localIp = InetAddress.getLocalHost().getHostAddress(); }
        catch (UnknownHostException ignored) {}

        Label ipLabel = new Label("Local IP: " + localIp);
        ipLabel.setStyle("-fx-text-fill:#88ccff;-fx-font-size:12px;");
        ipLabel.setPadding(new Insets(0, 16, 4, 16));

        // ── Status ──
        statusLabel = new Label("Server stopped.");
        statusLabel.setStyle("-fx-text-fill:#ffcc00;-fx-font-size:13px;");
        statusLabel.setPadding(new Insets(0, 16, 6, 16));

        // ── Log area ──
        logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setStyle("-fx-control-inner-background:#060e1a;-fx-text-fill:#00ff88;"
                + "-fx-font-family:'Courier New';-fx-font-size:12px;");
        logArea.setPrefHeight(340);
        VBox.setVgrow(logArea, Priority.ALWAYS);

        Label logTitle = new Label("Server Log");
        logTitle.setStyle("-fx-text-fill:#4477aa;-fx-font-size:12px;");
        logTitle.setPadding(new Insets(0, 16, 2, 16));

        VBox root = new VBox(portRow, ipLabel, statusLabel, logTitle, logArea);
        root.setStyle("-fx-background-color:#0a1628;");
        VBox.setMargin(logArea, new Insets(0, 12, 12, 12));

        Scene scene = new Scene(root, 520, 480);
        scene.getStylesheets().add(
                getClass().getResource("/battleship/game.css").toExternalForm());
        stage.setScene(scene);
        stage.show();

        stage.setOnCloseRequest(e -> {
            if (server != null) server.stopListening();
        });
    }

    private void toggleServer() {
        if (server == null || !server.isListening()) {
            startServer();
        } else {
            stopServer();
        }
    }

    private void startServer() {
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            appendLog("Invalid port number.");
            return;
        }

        server = new BattleshipServer(port);
        server.setLogSink(msg -> Platform.runLater(() -> appendLog(msg)));

        try {
            server.listen();
            statusLabel.setText("Server running on port " + port);
            startStopBtn.setText("Stop Server");
            startStopBtn.setStyle("-fx-background-color:#882200;-fx-text-fill:white;"
                    + "-fx-font-weight:bold;-fx-background-radius:5;-fx-padding:6 16;");
            portField.setDisable(true);
        } catch (IOException ex) {
            appendLog("ERROR: " + ex.getMessage());
        }
    }

    private void stopServer() {
        if (server != null) server.stopListening();
        server = null;
        statusLabel.setText("Server stopped.");
        startStopBtn.setText("Start Server");
        startStopBtn.setStyle("-fx-background-color:#0a5a2a;-fx-text-fill:white;"
                + "-fx-font-weight:bold;-fx-background-radius:5;-fx-padding:6 16;");
        portField.setDisable(false);
        appendLog("Server stopped.");
    }

    private void appendLog(String msg) {
        logArea.appendText(msg + "\n");
    }

    public static void main(String[] args) {
        launch(args);
    }
}
