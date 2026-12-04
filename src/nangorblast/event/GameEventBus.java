package nangorblast.event;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

// Observer pattern. Yang nerbitin event nggak perlu tahu siapa yang dengerin,
// jadi Enemy nggak perlu megang referensi ke ScoreManager atau ke HUD.

public final class GameEventBus {

    private final Map<Class<?>, List<GameListener<?>>> listeners = new ConcurrentHashMap<>();

    public <E extends GameEvent> void subscribe(Class<E> type, GameListener<E> listener) {
        listeners.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>()).add(listener);
    }

    @SuppressWarnings("unchecked")
    public <E extends GameEvent> void publish(E event) {
        List<GameListener<?>> subs = listeners.get(event.getClass());
        if (subs == null) {
            return;
        }
        for (GameListener<?> raw : subs) {
            ((GameListener<E>) raw).onEvent(event);
        }
    }

    public void clear() {
        listeners.clear();
    }
}
