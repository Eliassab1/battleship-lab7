# Battleship — OCSF + JavaFX

Two-player networked Battleship (10×10 board, 3 ships per player).

## Requirements

- **Java 21+** (OpenJDK or Oracle JDK)
- **Maven 3.8+**

## Project structure

```
battleship/
├── pom.xml
└── src/main/java/
    ├── ocsf/                    # OCSF framework (AbstractServer/Client, ConnectionToClient)
    ├── battleship/
    │   ├── model/               # GameMessage, Board, Ship, ShipPlacement, FireResult …
    │   ├── event/               # EventBus + GameEvent (pub-sub, always on FX thread)
    │   ├── server/              # BattleshipServer + ServerApp (JavaFX console)
    │   └── client/              # BattleshipClient + ClientApp + GameController
    └── resources/battleship/game.css
```

## Building the double-click JARs

```bash
mvn package
```

This produces two self-contained fat JARs in `target/`:

| File | What it does |
|---|---|
| `target/battleship-server.jar` | Server console – start this first |
| `target/battleship-client.jar` | Player client – run two instances |

The JARs include all JavaFX Windows native libraries, so no extra install is needed beyond Java 21.

### Running by double-click

1. Make sure Java 21 is installed and `.jar` files are associated with `javaw.exe`.
   (The JDK installer usually does this; you can also right-click → Open With → Java.)
2. Double-click **`battleship-server.jar`** first.
3. Double-click **`battleship-client.jar`** once per player (two windows).

### Running from a terminal (fallback)

```bash
# Server
java -jar target/battleship-server.jar

# Client (run twice)
java -jar target/battleship-client.jar
```

### Dev run (no fat JAR, faster iteration)

```bash
mvn javafx:run@server   # server
mvn javafx:run          # client
```

## Gameplay

1. **Placement phase** – Each player places 3 ships (lengths 1, 2, 3) on their own board.
   - Hover your board to preview the ship placement.
   - Use the **Rotate** button to toggle Horizontal / Vertical.
   - Click to confirm.

2. **Battle phase** – Players alternate turns.
   - Your turn: click a cell on the **Enemy Waters** board to fire.
   - Hits shown in red, misses in grey, sunk ships in dark red.

3. **Win condition** – First player to sink all 3 opponent ships wins.

4. **New Game** – Either player can click **New Game** at any time to reset.
   Both boards clear and the placement phase restarts.

## Architecture notes

| Component | Responsibility |
|---|---|
| `AbstractServer` | Accept loop, client list, `sendToAllClients` |
| `AbstractClient` | Connect, read loop, `sendToServer` |
| `ConnectionToClient` | Per-client send/receive thread + info map |
| `BattleshipServer` | Game logic: placement validation, turn enforcement, fire processing |
| `BattleshipClient` | Translates `GameMessage` → `GameEvent` on the `EventBus` |
| `EventBus` | Pub-sub; always delivers on JavaFX Application Thread |
| `GameController` | All UI state, subscribes to EventBus, drives board rendering |
