package battleship.client;

import battleship.event.EventBus;
import battleship.event.GameEvent;
import battleship.model.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Master controller: owns the root layout, all game state, and wires
 * every {@link EventBus} subscription to the appropriate UI update.
 */
public class GameController {

    // ── Constants ──────────────────────────────────────────────────────────

    private static final int BOARD_SIZE  = Board.SIZE;          // 10
    private static final int CELL_PX     = 38;
    private static final int[] LENGTHS   = Board.SHIP_LENGTHS;  // {1,2,3}

    // ── Network ────────────────────────────────────────────────────────────

    private BattleshipClient client;

    // ── Local game state ───────────────────────────────────────────────────

    private int         myPlayerNumber  = 0;
    private boolean     myTurn          = false;
    private int         shipsPlacedCount = 0;    // 0..LENGTHS.length
    private boolean     horizontal      = true;
    private ClientPhase phase           = ClientPhase.CONNECTING;

    private final CellState[][] myBoard    = new CellState[BOARD_SIZE][BOARD_SIZE];
    private final CellState[][] enemyBoard = new CellState[BOARD_SIZE][BOARD_SIZE];

    private enum ClientPhase {
        CONNECTING, WAITING_FOR_PLAYER, PLACING_SHIPS,
        WAITING_FOR_TURN, MY_TURN, GAME_OVER
    }

    // ── UI components ──────────────────────────────────────────────────────

    private final BorderPane root = new BorderPane();

    // Connection screen
    private VBox       connectView;
    private TextField  ipField;
    private TextField  portField;
    private Label      connectStatusLbl;

    // Game screen
    private BorderPane gameView;
    private Label      playerLbl;
    private Label      statusLbl;
    private Button     newGameBtn;

    private final Button[][] myButtons    = new Button[BOARD_SIZE][BOARD_SIZE];
    private final Button[][] enemyButtons = new Button[BOARD_SIZE][BOARD_SIZE];

    private Label  shipToPlaceLbl;
    private Button rotateBtn;
    private HBox   footerBar;

    // ── Constructor ────────────────────────────────────────────────────────

    public GameController(Stage stage) {
        clearBoards();
        buildConnectView();
        buildGameView();

        root.setCenter(connectView);
        root.setStyle("-fx-background-color:#0a1628;");

        wireEventBus();
    }

    public Node getRoot() { return root; }

    // ──────────────────────────────────────────────────────────────────────
    // UI construction
    // ──────────────────────────────────────────────────────────────────────

    private void buildConnectView() {
        // ── Title ──
        Label title = new Label("BATTLESHIP");
        title.getStyleClass().add("connect-title");

        Label subtitle = new Label("Enter server host to join a game");
        subtitle.getStyleClass().add("connect-field-label");

        // ── Host field (primary) ──
        Label hostLbl = new Label("Host / IP address");
        hostLbl.getStyleClass().add("connect-field-label");

        ipField = new TextField("localhost");
        ipField.getStyleClass().add("connect-field");
        ipField.setPromptText("localhost or 192.168.x.x");
        ipField.setPrefWidth(260);

        // Select all text on focus so the user can just start typing
        ipField.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (isFocused) ipField.selectAll();
        });

        // Press Enter in host field → connect
        ipField.setOnAction(e -> doConnect());

        // ── Port field (secondary, collapsed) ──
        Label portLbl = new Label("Port");
        portLbl.getStyleClass().add("connect-field-label");

        portField = new TextField("5000");
        portField.getStyleClass().add("connect-field");
        portField.setPrefWidth(72);
        portField.setOnAction(e -> doConnect());

        HBox portRow = new HBox(8, portLbl, portField);
        portRow.setAlignment(Pos.CENTER_LEFT);

        // ── Connect button ──
        Button connectBtn = new Button("Connect  →");
        connectBtn.getStyleClass().add("connect-btn");
        connectBtn.setMaxWidth(Double.MAX_VALUE);
        connectBtn.setOnAction(e -> doConnect());

        // ── Status ──
        connectStatusLbl = new Label("");
        connectStatusLbl.getStyleClass().add("connect-status");
        connectStatusLbl.setWrapText(true);

        // ── Assemble panel ──
        VBox panel = new VBox(14,
                title,
                subtitle,
                new VBox(6, hostLbl, ipField),
                portRow,
                connectBtn,
                connectStatusLbl);
        panel.setAlignment(Pos.TOP_LEFT);
        panel.getStyleClass().add("connect-panel");
        panel.setMaxWidth(320);

        connectView = new VBox(panel);
        connectView.setAlignment(Pos.CENTER);
        connectView.setStyle("-fx-background-color:#0a1628;");
    }

    private void buildGameView() {
        // ── Header ──
        playerLbl = new Label("Connecting…");
        playerLbl.getStyleClass().add("player-label");

        statusLbl = new Label("");
        statusLbl.getStyleClass().add("status-label");

        newGameBtn = new Button("New Game");
        newGameBtn.getStyleClass().add("new-game-btn");
        newGameBtn.setOnAction(e -> onNewGameClicked());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(16, playerLbl, spacer, statusLbl, newGameBtn);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("header-bar");

        // ── Boards ──
        VBox mySection    = buildBoardSection("YOUR FLEET",    myButtons,    true);
        VBox enemySection = buildBoardSection("ENEMY WATERS",  enemyButtons, false);

        HBox boards = new HBox(32, mySection, enemySection);
        boards.setAlignment(Pos.CENTER);
        boards.setPadding(new Insets(20, 24, 12, 24));
        boards.setStyle("-fx-background-color:#0a1628;");

        // ── Footer / placement bar ──
        shipToPlaceLbl = new Label("");
        shipToPlaceLbl.getStyleClass().add("ship-to-place-label");

        rotateBtn = new Button("Rotate: HORIZONTAL");
        rotateBtn.getStyleClass().add("rotate-btn");
        rotateBtn.setOnAction(e -> {
            horizontal = !horizontal;
            rotateBtn.setText("Rotate: " + (horizontal ? "HORIZONTAL" : "VERTICAL"));
        });

        footerBar = new HBox(16, shipToPlaceLbl, rotateBtn);
        footerBar.setAlignment(Pos.CENTER_LEFT);
        footerBar.getStyleClass().add("footer-bar");
        footerBar.setVisible(false);

        gameView = new BorderPane();
        gameView.setTop(header);
        gameView.setCenter(boards);
        gameView.setBottom(footerBar);
        gameView.setStyle("-fx-background-color:#0a1628;");
    }

    /** Build one 10×10 board with column/row labels. */
    private VBox buildBoardSection(String title, Button[][] buttons, boolean isMyBoard) {
        Label lbl = new Label(title);
        lbl.getStyleClass().add("board-title");

        // Column letters A-J
        HBox colLabels = new HBox(1);
        colLabels.getChildren().add(spacer(20)); // offset for row labels
        for (int c = 0; c < BOARD_SIZE; c++) {
            Label cl = new Label(String.valueOf((char)('A' + c)));
            cl.getStyleClass().add("axis-label");
            colLabels.getChildren().add(cl);
        }

        GridPane grid = new GridPane();
        grid.setHgap(1);
        grid.setVgap(1);

        for (int r = 0; r < BOARD_SIZE; r++) {
            // Row number label
            Label rl = new Label(String.valueOf(r + 1));
            rl.getStyleClass().add("row-axis-label");
            grid.add(rl, 0, r);

            for (int c = 0; c < BOARD_SIZE; c++) {
                Button btn = new Button();
                btn.getStyleClass().add("board-cell");
                btn.getStyleClass().add(isMyBoard ? "cell-my-empty" : "cell-empty");
                btn.setMinSize(CELL_PX, CELL_PX);
                btn.setMaxSize(CELL_PX, CELL_PX);

                final int row = r, col = c;
                if (isMyBoard) {
                    btn.setOnMouseEntered(e -> onMyBoardHover(row, col));
                    btn.setOnMouseExited( e -> clearPreview());
                    btn.setOnAction(     e -> onMyBoardClick(row, col));
                } else {
                    btn.setOnAction(e -> onEnemyBoardClick(row, col));
                }

                buttons[r][c] = btn;
                grid.add(btn, c + 1, r); // +1 for row label column
            }
        }

        VBox section = new VBox(4, lbl, colLabels, grid);
        section.setAlignment(Pos.TOP_LEFT);
        return section;
    }

    private Region spacer(double w) {
        Region r = new Region();
        r.setMinWidth(w);
        r.setMaxWidth(w);
        return r;
    }

    // ──────────────────────────────────────────────────────────────────────
    // EventBus wiring
    // ──────────────────────────────────────────────────────────────────────

    private void wireEventBus() {
        EventBus bus = EventBus.getInstance();

        bus.subscribe(GameEvent.Type.CONNECTED,           e -> onConnected());
        bus.subscribe(GameEvent.Type.DISCONNECTED,        e -> onDisconnected());
        bus.subscribe(GameEvent.Type.PLAYER_ASSIGNED,     e -> onPlayerAssigned(e));
        bus.subscribe(GameEvent.Type.WAITING_FOR_PLAYER,  e -> onWaitingForPlayer(e));
        bus.subscribe(GameEvent.Type.PLACEMENT_START,     e -> onPlacementStart(e));
        bus.subscribe(GameEvent.Type.SHIP_PLACED,         e -> onShipPlaced(e));
        bus.subscribe(GameEvent.Type.GAME_STARTING,       e -> onGameStarting(e));
        bus.subscribe(GameEvent.Type.YOUR_TURN,           e -> onYourTurn());
        bus.subscribe(GameEvent.Type.WAIT_TURN,           e -> onWaitTurn());
        bus.subscribe(GameEvent.Type.FIRE_RESULT,         e -> onFireResult(e));
        bus.subscribe(GameEvent.Type.NEW_GAME,            e -> onNewGameFromServer());
        bus.subscribe(GameEvent.Type.STATUS_MESSAGE,      e -> onStatusMessage(e));
    }

    // ──────────────────────────────────────────────────────────────────────
    // Connection actions
    // ──────────────────────────────────────────────────────────────────────

    private void doConnect() {
        String ip   = ipField.getText().trim();
        int    port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException ex) {
            connectStatusLbl.setText("Invalid port.");
            return;
        }

        connectStatusLbl.setText("Connecting…");
        client = new BattleshipClient(ip, port);
        try {
            client.openConnection();
        } catch (IOException ex) {
            connectStatusLbl.setText("Cannot connect: " + ex.getMessage());
            client = null;
        }
    }

    public void disconnect() {
        if (client != null && client.isConnected()) {
            try { client.closeConnection(); } catch (IOException ignored) {}
        }
    }

    // ──────────────────────────────────────────────────────────────────────
    // EventBus handlers
    // ──────────────────────────────────────────────────────────────────────

    private void onConnected() {
        connectStatusLbl.setText("Connected – waiting for server…");
    }

    private void onDisconnected() {
        setStatus("Disconnected from server.");
        phase = ClientPhase.CONNECTING;
        root.setCenter(connectView);
        connectStatusLbl.setText("Disconnected.");
    }

    private void onPlayerAssigned(GameEvent e) {
        myPlayerNumber = (Integer) e.message().payload();
        playerLbl.setText("Player " + myPlayerNumber);
        root.setCenter(gameView);
    }

    private void onWaitingForPlayer(GameEvent e) {
        phase = ClientPhase.WAITING_FOR_PLAYER;
        setStatus((String) e.message().payload());
        footerBar.setVisible(false);
    }

    private void onPlacementStart(GameEvent e) {
        phase = ClientPhase.PLACING_SHIPS;
        shipsPlacedCount = 0;
        clearBoards();
        refreshAllCells();
        updateShipLabel();
        footerBar.setVisible(true);
        setStatus("Place your ships!");
        root.setCenter(gameView);
    }

    private void onShipPlaced(GameEvent e) {
        ShipPlacement p = (ShipPlacement) e.message().payload();
        // Update our local board display
        for (int r = p.startRow(); r <= p.endRow(); r++)
            for (int c = p.startCol(); c <= p.endCol(); c++) {
                myBoard[r][c] = CellState.SHIP;
                applyStyle(myButtons[r][c], CellState.SHIP, true);
            }

        shipsPlacedCount++;
        if (shipsPlacedCount < LENGTHS.length) {
            updateShipLabel();
        } else {
            setStatus("All ships placed!  Waiting for opponent…");
            footerBar.setVisible(false);
        }
    }

    private void onGameStarting(GameEvent e) {
        phase = ClientPhase.WAITING_FOR_TURN;
        footerBar.setVisible(false);
        setStatus("Game started!");
    }

    private void onYourTurn() {
        myTurn = true;
        phase  = ClientPhase.MY_TURN;
        setStatus("Your turn – fire!");
        enableEnemyBoard(true);
    }

    private void onWaitTurn() {
        myTurn = false;
        phase  = ClientPhase.WAITING_FOR_TURN;
        setStatus("Opponent's turn…");
        enableEnemyBoard(false);
    }

    private void onFireResult(GameEvent e) {
        FireResult r = (FireResult) e.message().payload();
        boolean iMyShot = (r.firingPlayer() == myPlayerNumber);

        if (iMyShot) {
            // Update enemy board display
            CellState state = r.sunk() ? CellState.SUNK : (r.hit() ? CellState.HIT : CellState.MISS);
            enemyBoard[r.row()][r.col()] = state;
            applyStyle(enemyButtons[r.row()][r.col()], state, false);
        } else {
            // Update my board display
            CellState state = r.sunk() ? CellState.SUNK : (r.hit() ? CellState.HIT : CellState.MISS);
            myBoard[r.row()][r.col()] = state;
            applyStyle(myButtons[r.row()][r.col()], state, true);
        }

        if (r.gameOver()) {
            phase = ClientPhase.GAME_OVER;
            enableEnemyBoard(false);
            boolean iWon = (r.winner() == myPlayerNumber);
            setStatus(iWon ? "YOU WIN!" : "You lose.  Better luck next time.");
        }
    }

    private void onNewGameFromServer() {
        phase            = ClientPhase.PLACING_SHIPS;
        myTurn           = false;
        shipsPlacedCount = 0;
        clearBoards();
        refreshAllCells();
        enableEnemyBoard(false);
        updateShipLabel();
        footerBar.setVisible(true);
        setStatus("New game – place your ships!");
    }

    private void onStatusMessage(GameEvent e) {
        Object payload = e.message().payload();
        if (payload instanceof String s) setStatus(s);
    }

    // ──────────────────────────────────────────────────────────────────────
    // Board interaction
    // ──────────────────────────────────────────────────────────────────────

    private void onMyBoardHover(int row, int col) {
        if (phase != ClientPhase.PLACING_SHIPS) return;
        if (shipsPlacedCount >= LENGTHS.length) return;

        clearPreview();
        int length = LENGTHS[shipsPlacedCount];
        List<int[]> cells = previewCells(row, col, length);
        boolean valid     = isValidPreview(cells);

        for (int[] cell : cells) {
            if (inBounds(cell[0], cell[1]) && myBoard[cell[0]][cell[1]] == CellState.EMPTY) {
                Button btn = myButtons[cell[0]][cell[1]];
                btn.getStyleClass().removeAll("cell-my-empty", "cell-preview", "cell-preview-invalid");
                btn.getStyleClass().add(valid ? "cell-preview" : "cell-preview-invalid");
            }
        }
    }

    private void clearPreview() {
        for (int r = 0; r < BOARD_SIZE; r++)
            for (int c = 0; c < BOARD_SIZE; c++) {
                Button btn = myButtons[r][c];
                btn.getStyleClass().removeAll("cell-preview", "cell-preview-invalid");
                if (!btn.getStyleClass().contains("cell-ship")
                        && !btn.getStyleClass().contains("cell-hit")
                        && !btn.getStyleClass().contains("cell-miss")
                        && !btn.getStyleClass().contains("cell-sunk")) {
                    if (!btn.getStyleClass().contains("cell-my-empty"))
                        btn.getStyleClass().add("cell-my-empty");
                }
            }
    }

    private void onMyBoardClick(int row, int col) {
        if (phase != ClientPhase.PLACING_SHIPS) return;
        if (shipsPlacedCount >= LENGTHS.length) return;

        int length = LENGTHS[shipsPlacedCount];
        ShipPlacement placement = new ShipPlacement(row, col, horizontal, length);

        // Basic client-side validation before sending
        if (!canPlaceLocally(placement)) {
            setStatus("Can't place there!  Try rotating or choosing a different cell.");
            return;
        }

        client.placeShip(placement);
    }

    private void onEnemyBoardClick(int row, int col) {
        if (phase != ClientPhase.MY_TURN) return;
        if (!myTurn) return;
        if (enemyBoard[row][col] != CellState.EMPTY) return;

        myTurn = false;  // prevent double-click
        enableEnemyBoard(false);
        setStatus("Firing…");
        client.fire(row, col);
    }

    private void onNewGameClicked() {
        if (client != null && client.isConnected()) {
            client.requestNewGame();
        }
    }

    // ──────────────────────────────────────────────────────────────────────
    // Helpers
    // ──────────────────────────────────────────────────────────────────────

    private List<int[]> previewCells(int startRow, int startCol, int length) {
        List<int[]> cells = new ArrayList<>();
        for (int i = 0; i < length; i++) {
            int r = horizontal ? startRow         : startRow + i;
            int c = horizontal ? startCol + i     : startCol;
            cells.add(new int[]{r, c});
        }
        return cells;
    }

    private boolean isValidPreview(List<int[]> cells) {
        for (int[] cell : cells) {
            if (!inBounds(cell[0], cell[1])) return false;
            if (myBoard[cell[0]][cell[1]] != CellState.EMPTY) return false;
        }
        return true;
    }

    private boolean canPlaceLocally(ShipPlacement p) {
        if (p.startRow() < 0 || p.startCol() < 0) return false;
        if (p.endRow() >= BOARD_SIZE || p.endCol() >= BOARD_SIZE) return false;
        for (int r = p.startRow(); r <= p.endRow(); r++)
            for (int c = p.startCol(); c <= p.endCol(); c++)
                if (myBoard[r][c] != CellState.EMPTY) return false;
        return true;
    }

    private boolean inBounds(int r, int c) {
        return r >= 0 && r < BOARD_SIZE && c >= 0 && c < BOARD_SIZE;
    }

    private void clearBoards() {
        for (int r = 0; r < BOARD_SIZE; r++)
            for (int c = 0; c < BOARD_SIZE; c++) {
                myBoard[r][c]    = CellState.EMPTY;
                enemyBoard[r][c] = CellState.EMPTY;
            }
    }

    private void refreshAllCells() {
        for (int r = 0; r < BOARD_SIZE; r++)
            for (int c = 0; c < BOARD_SIZE; c++) {
                applyStyle(myButtons[r][c],    myBoard[r][c],    true);
                applyStyle(enemyButtons[r][c], enemyBoard[r][c], false);
            }
    }

    private void applyStyle(Button btn, CellState state, boolean isMyBoard) {
        btn.getStyleClass().removeAll(
                "cell-my-empty", "cell-empty", "cell-ship",
                "cell-hit", "cell-miss", "cell-sunk",
                "cell-preview", "cell-preview-invalid");

        String style = switch (state) {
            case EMPTY -> isMyBoard ? "cell-my-empty" : "cell-empty";
            case SHIP  -> "cell-ship";
            case HIT   -> "cell-hit";
            case MISS  -> "cell-miss";
            case SUNK  -> "cell-sunk";
        };
        btn.getStyleClass().add(style);

        // Text symbol for hit / miss / sunk
        btn.setText(switch (state) {
            case HIT  -> "✕";
            case MISS -> "·";
            case SUNK -> "✕";
            default   -> "";
        });
    }

    private void enableEnemyBoard(boolean enabled) {
        for (int r = 0; r < BOARD_SIZE; r++)
            for (int c = 0; c < BOARD_SIZE; c++) {
                Button btn = enemyButtons[r][c];
                btn.setDisable(!enabled || enemyBoard[r][c] != CellState.EMPTY);
            }
    }

    private void setStatus(String text) {
        statusLbl.setText(text);
    }

    private void updateShipLabel() {
        if (shipsPlacedCount < LENGTHS.length) {
            int next = LENGTHS[shipsPlacedCount];
            shipToPlaceLbl.setText(
                    "Place ship " + (shipsPlacedCount + 1) + " of " + LENGTHS.length
                    + "  (length " + next + ")");
        } else {
            shipToPlaceLbl.setText("All ships placed.");
        }
    }
}
