package battleship.server;

/** Server-side game lifecycle phases. */
public enum GamePhase {
    WAITING_FOR_PLAYERS,
    PLACING_SHIPS,
    IN_PROGRESS,
    GAME_OVER
}
