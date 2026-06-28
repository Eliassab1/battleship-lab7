package battleship.model;

import java.io.Serial;
import java.io.Serializable;

/**
 * Describes where a ship is placed on the board.
 *
 * @param startRow   top-left row   (0-based)
 * @param startCol   top-left col   (0-based)
 * @param horizontal true = placed along columns; false = along rows
 * @param length     number of cells the ship occupies
 */
public record ShipPlacement(
        int     startRow,
        int     startCol,
        boolean horizontal,
        int     length
) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** Last row occupied by this ship. */
    public int endRow() { return horizontal ? startRow : startRow + length - 1; }

    /** Last column occupied by this ship. */
    public int endCol() { return horizontal ? startCol + length - 1 : startCol; }
}
