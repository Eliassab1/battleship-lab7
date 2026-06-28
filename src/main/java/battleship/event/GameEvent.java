package battleship.event;

import battleship.model.GameMessage;

/**
 * Internal application event published on the {@link EventBus}.
 * Wraps the raw {@link GameMessage} received from the server.
 */
public record GameEvent(Type type, GameMessage message) {

    public enum Type {
        CONNECTED,
        DISCONNECTED,
        PLAYER_ASSIGNED,
        WAITING_FOR_PLAYER,
        PLACEMENT_START,
        SHIP_PLACED,
        PLACEMENT_ERROR,
        GAME_STARTING,
        YOUR_TURN,
        WAIT_TURN,
        FIRE_RESULT,
        NEW_GAME,
        STATUS_MESSAGE
    }
}
