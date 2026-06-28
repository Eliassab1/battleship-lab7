package battleship.client;

import battleship.event.EventBus;
import battleship.event.GameEvent;
import battleship.model.*;
import ocsf.AbstractClient;

import java.io.IOException;

/**
 * OCSF client for Battleship.  Translates raw {@link GameMessage}s into
 * typed {@link GameEvent}s on the {@link EventBus}.
 */
public class BattleshipClient extends AbstractClient {

    private final EventBus bus = EventBus.getInstance();

    public BattleshipClient(String host, int port) {
        super(host, port);
    }

    // ── OCSF hooks ─────────────────────────────────────────────────────────

    @Override
    protected void connectionEstablished() {
        bus.publish(new GameEvent(GameEvent.Type.CONNECTED, null));
    }

    @Override
    protected void connectionException(Exception e) {
        bus.publish(new GameEvent(GameEvent.Type.DISCONNECTED, null));
    }

    @Override
    protected void handleMessageFromServer(Object raw) {
        if (!(raw instanceof GameMessage msg)) return;

        GameEvent.Type evtType = switch (msg.type()) {
            case PLAYER_ASSIGNED  -> GameEvent.Type.PLAYER_ASSIGNED;
            case WAITING_FOR_PLAYER -> GameEvent.Type.WAITING_FOR_PLAYER;
            case START_PLACEMENT  -> GameEvent.Type.PLACEMENT_START;
            case SHIP_PLACED_ACK  -> GameEvent.Type.SHIP_PLACED;
            case ALL_SHIPS_PLACED -> GameEvent.Type.GAME_STARTING;
            case YOUR_TURN        -> GameEvent.Type.YOUR_TURN;
            case WAIT_TURN        -> GameEvent.Type.WAIT_TURN;
            case FIRE_RESULT      -> GameEvent.Type.FIRE_RESULT;
            case NEW_GAME         -> GameEvent.Type.NEW_GAME;
            case CHAT             -> GameEvent.Type.STATUS_MESSAGE;
            default               -> GameEvent.Type.STATUS_MESSAGE;
        };

        bus.publish(new GameEvent(evtType, msg));
    }

    // ── Game actions ───────────────────────────────────────────────────────

    public void placeShip(ShipPlacement placement) {
        trySend(new GameMessage(MessageType.PLACE_SHIP, placement, 0));
    }

    public void fire(int row, int col) {
        trySend(new GameMessage(MessageType.FIRE, new int[]{row, col}, 0));
    }

    public void requestNewGame() {
        trySend(new GameMessage(MessageType.NEW_GAME, null, 0));
    }

    // ── Helper ─────────────────────────────────────────────────────────────

    private void trySend(GameMessage msg) {
        try { sendToServer(msg); }
        catch (IOException e) { e.printStackTrace(); }
    }
}
