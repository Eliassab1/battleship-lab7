package battleship.model;

/**
 * All message types exchanged between server and clients.
 */
public enum MessageType {

    // ── Connection ──────────────────────────────────────────────────────────
    /** Server → Client: payload = Integer (1 or 2). */
    PLAYER_ASSIGNED,
    /** Server → Client: waiting for the other player. */
    WAITING_FOR_PLAYER,
    /** Server → both clients: second player connected, start placing ships. */
    START_PLACEMENT,

    // ── Ship placement ──────────────────────────────────────────────────────
    /** Client → Server: payload = ShipPlacement. */
    PLACE_SHIP,
    /** Server → Client: placement accepted; payload = ShipPlacement echo. */
    SHIP_PLACED_ACK,
    /** Server → both: all ships placed, game begins; payload = String msg. */
    ALL_SHIPS_PLACED,

    // ── Gameplay ────────────────────────────────────────────────────────────
    /** Server → Client: it is your turn to fire. */
    YOUR_TURN,
    /** Server → Client: wait – opponent is firing. */
    WAIT_TURN,
    /** Client → Server: payload = int[]{row, col}. */
    FIRE,
    /** Server → both: payload = FireResult. */
    FIRE_RESULT,

    // ── Control ─────────────────────────────────────────────────────────────
    /** Client → Server OR Server → both: reset the game. */
    NEW_GAME,

    // ── Misc ─────────────────────────────────────────────────────────────────
    /** General status / error text; payload = String. */
    CHAT
}
