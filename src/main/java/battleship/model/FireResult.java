package battleship.model;

import java.io.Serial;
import java.io.Serializable;

/**
 * Result of a single shot, broadcast to both clients.
 *
 * @param row          target row   (0-based)
 * @param col          target col   (0-based)
 * @param hit          true if a ship occupies (row,col)
 * @param sunk         true if the hit ship is now fully sunk
 * @param gameOver     true if all enemy ships are sunk (game won)
 * @param winner       1 or 2 when gameOver, otherwise 0
 * @param firingPlayer the player who fired (1 or 2)
 */
public record FireResult(
        int     row,
        int     col,
        boolean hit,
        boolean sunk,
        boolean gameOver,
        int     winner,
        int     firingPlayer
) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
}
