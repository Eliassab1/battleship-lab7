package battleship.model;

/** Visual / logical state of a single board cell. */
public enum CellState {
    EMPTY,
    SHIP,
    HIT,
    MISS,
    SUNK
}
