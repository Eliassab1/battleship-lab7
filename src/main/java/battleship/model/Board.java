package battleship.model;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Server-side 10×10 board for one player.
 * Stores ship positions and processes incoming shots.
 */
public class Board implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final int SIZE = 10;

    /** Ship lengths players must place, in order. */
    public static final int[] SHIP_LENGTHS = {1, 2, 3};

    private final CellState[][] grid;
    private final List<Ship>    ships = new ArrayList<>();

    public Board() {
        grid = new CellState[SIZE][SIZE];
        for (int r = 0; r < SIZE; r++)
            for (int c = 0; c < SIZE; c++)
                grid[r][c] = CellState.EMPTY;
    }

    // ── Placement ──────────────────────────────────────────────────────────

    /** Returns true if the placement fits on the board and does not overlap. */
    public boolean canPlace(ShipPlacement p) {
        if (p.startRow() < 0 || p.startCol() < 0) return false;
        if (p.endRow() >= SIZE || p.endCol() >= SIZE) return false;
        for (int r = p.startRow(); r <= p.endRow(); r++)
            for (int c = p.startCol(); c <= p.endCol(); c++)
                if (grid[r][c] != CellState.EMPTY) return false;
        return true;
    }

    /**
     * Places the ship if valid.
     *
     * @return true on success, false on invalid placement
     */
    public boolean placeShip(ShipPlacement p) {
        if (!canPlace(p)) return false;
        Ship ship = new Ship(p);
        ships.add(ship);
        for (int r = p.startRow(); r <= p.endRow(); r++)
            for (int c = p.startCol(); c <= p.endCol(); c++)
                grid[r][c] = CellState.SHIP;
        return true;
    }

    // ── Gameplay ───────────────────────────────────────────────────────────

    /**
     * Process a shot at (row, col).
     *
     * @param firingPlayer the player number who fired
     * @return a {@link FireResult}, or {@code null} if the cell was already fired at
     */
    public FireResult processShot(int row, int col, int firingPlayer) {
        CellState cell = grid[row][col];
        if (cell == CellState.HIT || cell == CellState.MISS || cell == CellState.SUNK) {
            return null; // duplicate shot
        }

        if (cell == CellState.SHIP) {
            grid[row][col] = CellState.HIT;

            Ship hitShip = ships.stream()
                    .filter(s -> s.containsCell(row, col))
                    .findFirst().orElse(null);

            boolean sunk = false;
            if (hitShip != null) {
                hitShip.hit(row, col);
                if (hitShip.isSunk()) {
                    sunk = true;
                    // Mark all cells of the sunk ship
                    ShipPlacement sp = hitShip.getPlacement();
                    for (int r = sp.startRow(); r <= sp.endRow(); r++)
                        for (int c = sp.startCol(); c <= sp.endCol(); c++)
                            grid[r][c] = CellState.SUNK;
                }
            }

            boolean over   = allShipsSunk();
            int     winner = over ? firingPlayer : 0;
            return new FireResult(row, col, true, sunk, over, winner, firingPlayer);
        }

        // Miss
        grid[row][col] = CellState.MISS;
        return new FireResult(row, col, false, false, false, 0, firingPlayer);
    }

    // ── Queries ────────────────────────────────────────────────────────────

    public boolean allShipsSunk()  { return ships.stream().allMatch(Ship::isSunk); }
    public boolean allShipsPlaced(){ return ships.size() >= SHIP_LENGTHS.length; }
    public int     shipsPlaced()   { return ships.size(); }

    public CellState getCell(int row, int col) { return grid[row][col]; }
    public List<Ship> getShips()               { return ships; }
}
