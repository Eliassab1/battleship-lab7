package battleship.model;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;

/**
 * A single ship on a player's board.  Tracks which of its cells have been hit.
 */
public class Ship implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final ShipPlacement placement;
    private final Set<String>   hitCells = new HashSet<>();

    public Ship(ShipPlacement placement) {
        this.placement = placement;
    }

    /** Returns true if this ship occupies the given cell. */
    public boolean containsCell(int row, int col) {
        if (placement.horizontal()) {
            return row == placement.startRow()
                && col >= placement.startCol()
                && col <= placement.endCol();
        } else {
            return col == placement.startCol()
                && row >= placement.startRow()
                && row <= placement.endRow();
        }
    }

    /** Record a hit on this ship at (row, col). */
    public void hit(int row, int col) {
        hitCells.add(row + "," + col);
    }

    /** True when every cell of the ship has been hit. */
    public boolean isSunk() {
        return hitCells.size() >= placement.length();
    }

    public ShipPlacement getPlacement() { return placement; }
    public int           getLength()    { return placement.length(); }
}
