package battleship.client;

import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * JavaFX entry point for the Battleship client.
 *
 * <p>Run with: {@code mvn javafx:run}
 */
public class ClientApp extends Application {

    @Override
    public void start(Stage stage) {
        GameController controller = new GameController(stage);

        Scene scene = new Scene((Parent) controller.getRoot(), 980, 660);
        scene.getStylesheets().add(
                getClass().getResource("/battleship/game.css").toExternalForm());

        stage.setTitle("Battleship");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();

        stage.setOnCloseRequest(e -> {
            controller.disconnect();
            System.exit(0);
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}
