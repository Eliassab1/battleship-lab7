package battleship.server;

import battleship.model.*;
import ocsf.AbstractServer;
import ocsf.ConnectionToClient;

import java.io.IOException;
import java.util.function.Consumer;

/**
 * Game server.  Manages two player connections, ship-placement phase, turns,
 * and broadcasts results to both clients.
 */
public class BattleshipServer extends AbstractServer {

    /** Optional log sink for the server UI. */
    private Consumer<String> logSink;

    // ── Per-game state ─────────────────────────────────────────────────────
    private ConnectionToClient player1;
    private ConnectionToClient player2;
    private Board board1;          // player 1's ships (player 2 fires at this)
    private Board board2;          // player 2's ships (player 1 fires at this)
    private GamePhase phase = GamePhase.WAITING_FOR_PLAYERS;
    private int currentTurn = 1;   // whose turn it is

    private static final String KEY_NUM = "playerNumber";

    // ── Construction ───────────────────────────────────────────────────────

    public BattleshipServer(int port) {
        super(port);
        resetBoards();
    }

    public void setLogSink(Consumer<String> sink) { this.logSink = sink; }

    // ── OCSF hooks ─────────────────────────────────────────────────────────

    @Override
    protected void serverStarted() {
        log("Server started on port " + getPort());
    }

    @Override
    protected void clientConnected(ConnectionToClient client) {
        if (player1 == null) {
            player1 = client;
            client.setInfo(KEY_NUM, 1);
            send(client, new GameMessage(MessageType.PLAYER_ASSIGNED, 1, 0));
            send(client, new GameMessage(MessageType.WAITING_FOR_PLAYER,
                    "Waiting for Player 2 to connect…", 0));
            log("Player 1 connected from " + client.getInetAddress());

        } else if (player2 == null) {
            player2 = client;
            client.setInfo(KEY_NUM, 2);
            phase = GamePhase.PLACING_SHIPS;
            send(client, new GameMessage(MessageType.PLAYER_ASSIGNED, 2, 0));

            // Tell both players to start placing ships
            broadcast(new GameMessage(MessageType.START_PLACEMENT,
                    "Both players connected!  Place your ships.", 0));
            log("Player 2 connected from " + client.getInetAddress()
                + " – placement phase started");

        } else {
            send(client, new GameMessage(MessageType.CHAT, "Game is full!", 0));
            try { client.closeConnection(); } catch (IOException ignored) {}
            log("Rejected extra connection from " + client.getInetAddress());
        }
    }

    @Override
    protected void clientDisconnected(ConnectionToClient client) {
        int num = playerNumber(client);
        log("Player " + num + " disconnected.");

        // Capture the other player BEFORE nulling out the reference
        ConnectionToClient other;
        if (client == player1) {
            player1 = null;
            other   = player2;
        } else {
            player2 = null;
            other   = player1;
        }

        if (other != null) {
            send(other, new GameMessage(MessageType.CHAT,
                    "Player " + num + " disconnected.  Waiting for reconnect…", 0));
        }

        phase = GamePhase.WAITING_FOR_PLAYERS;
    }

    // ── Message dispatch ───────────────────────────────────────────────────

    @Override
    protected void handleMessageFromClient(Object raw, ConnectionToClient client) {
        if (!(raw instanceof GameMessage msg)) return;

        switch (msg.type()) {
            case PLACE_SHIP -> handlePlaceShip(client, (ShipPlacement) msg.payload());
            case FIRE       -> handleFire(client, (int[]) msg.payload());
            case NEW_GAME   -> handleNewGame();
            default         -> {}
        }
    }

    // ── Placement ──────────────────────────────────────────────────────────

    private void handlePlaceShip(ConnectionToClient client, ShipPlacement placement) {
        if (phase != GamePhase.PLACING_SHIPS) return;

        int   num   = playerNumber(client);
        Board board = boardOf(num);

        // Validate ship index / length
        int expectedIdx = board.shipsPlaced();
        if (expectedIdx >= Board.SHIP_LENGTHS.length) return;
        if (placement.length() != Board.SHIP_LENGTHS[expectedIdx]) {
            send(client, new GameMessage(MessageType.CHAT,
                    "Wrong ship length!  Expected " + Board.SHIP_LENGTHS[expectedIdx], 0));
            return;
        }

        if (board.placeShip(placement)) {
            send(client, new GameMessage(MessageType.SHIP_PLACED_ACK, placement, 0));
            log("Player " + num + " placed ship len=" + placement.length());

            // Both fully placed → start the game
            if (board1.allShipsPlaced() && board2.allShipsPlaced()) {
                phase = GamePhase.IN_PROGRESS;
                currentTurn = 1;
                broadcast(new GameMessage(MessageType.ALL_SHIPS_PLACED,
                        "All ships placed!  Game begins.", 0));
                send(player1, new GameMessage(MessageType.YOUR_TURN, null, 0));
                send(player2, new GameMessage(MessageType.WAIT_TURN,
                        "Player 1 fires first.", 0));
                log("Game started – Player 1 fires first.");
            }
        } else {
            send(client, new GameMessage(MessageType.CHAT,
                    "Invalid placement – try again.", 0));
        }
    }

    // ── Firing ─────────────────────────────────────────────────────────────

    private void handleFire(ConnectionToClient client, int[] coords) {
        if (phase != GamePhase.IN_PROGRESS) return;

        int num = playerNumber(client);
        if (num != currentTurn) {
            send(client, new GameMessage(MessageType.CHAT, "Not your turn!", 0));
            return;
        }

        int row = coords[0], col = coords[1];
        Board target = (num == 1) ? board2 : board1;

        FireResult result = target.processShot(row, col, num);
        if (result == null) {
            send(client, new GameMessage(MessageType.CHAT,
                    "Already fired there!  Try another cell.", 0));
            return;
        }

        broadcast(new GameMessage(MessageType.FIRE_RESULT, result, 0));
        log("Player " + num + " fired (" + row + "," + col + ") → "
            + (result.hit() ? (result.sunk() ? "SUNK" : "HIT") : "MISS")
            + (result.gameOver() ? " – GAME OVER" : ""));

        if (result.gameOver()) {
            phase = GamePhase.GAME_OVER;
        } else {
            // Switch turn
            currentTurn = (num == 1) ? 2 : 1;
            send(playerOf(currentTurn),    new GameMessage(MessageType.YOUR_TURN, null, 0));
            send(playerOf(3 - currentTurn), new GameMessage(MessageType.WAIT_TURN, null, 0));
        }
    }

    // ── New-game reset ─────────────────────────────────────────────────────

    private void handleNewGame() {
        log("New game requested – resetting.");
        resetBoards();
        phase = (player1 != null && player2 != null)
                ? GamePhase.PLACING_SHIPS
                : GamePhase.WAITING_FOR_PLAYERS;
        currentTurn = 1;

        broadcast(new GameMessage(MessageType.NEW_GAME, null, 0));

        if (phase == GamePhase.PLACING_SHIPS) {
            broadcast(new GameMessage(MessageType.START_PLACEMENT,
                    "New game – place your ships!", 0));
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private void resetBoards() {
        board1 = new Board();
        board2 = new Board();
    }

    private int playerNumber(ConnectionToClient client) {
        Object o = client.getInfo(KEY_NUM);
        return (o instanceof Integer i) ? i : 0;
    }

    private Board boardOf(int playerNum) {
        return (playerNum == 1) ? board1 : board2;
    }

    private ConnectionToClient playerOf(int num) {
        return (num == 1) ? player1 : player2;
    }

    private void send(ConnectionToClient client, GameMessage msg) {
        if (client == null) return;
        try { client.sendToClient(msg); } catch (IOException e) { e.printStackTrace(); }
    }

    private void broadcast(GameMessage msg) {
        send(player1, msg);
        send(player2, msg);
    }

    private void log(String text) {
        System.out.println("[Server] " + text);
        if (logSink != null) logSink.accept(text);
    }
}
