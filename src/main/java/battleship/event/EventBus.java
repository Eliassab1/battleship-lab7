package battleship.event;

import javafx.application.Platform;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Simple publish-subscribe event bus.
 *
 * <p>All handlers are <em>always</em> invoked on the JavaFX Application Thread,
 * so UI code can subscribe without wrapping in {@code Platform.runLater}.
 */
public final class EventBus {

    private static final EventBus INSTANCE = new EventBus();

    private final Map<GameEvent.Type, List<Consumer<GameEvent>>> listeners =
            new ConcurrentHashMap<>();

    private EventBus() {}

    public static EventBus getInstance() { return INSTANCE; }

    // ── Subscription ───────────────────────────────────────────────────────

    public void subscribe(GameEvent.Type type, Consumer<GameEvent> handler) {
        listeners.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>()).add(handler);
    }

    public void unsubscribe(GameEvent.Type type, Consumer<GameEvent> handler) {
        List<Consumer<GameEvent>> list = listeners.get(type);
        if (list != null) list.remove(handler);
    }

    /** Remove every subscriber (call on new-game / disconnect). */
    public void clearAll() {
        listeners.clear();
    }

    // ── Publishing ─────────────────────────────────────────────────────────

    /**
     * Publish an event.  Delivery is always on the FX thread; callers on any
     * thread are safe.
     */
    public void publish(GameEvent event) {
        if (Platform.isFxApplicationThread()) {
            dispatch(event);
        } else {
            Platform.runLater(() -> dispatch(event));
        }
    }

    private void dispatch(GameEvent event) {
        List<Consumer<GameEvent>> handlers = listeners.get(event.type());
        if (handlers != null) {
            for (Consumer<GameEvent> h : handlers) {
                try { h.accept(event); } catch (Exception ex) { ex.printStackTrace(); }
            }
        }
    }
}
