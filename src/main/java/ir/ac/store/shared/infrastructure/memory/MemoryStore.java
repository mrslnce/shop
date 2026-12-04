package ir.ac.store.shared.infrastructure.memory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;

/** Detached reads/writes prevent mutation from bypassing repository.save(). Single-threaded. */
public abstract class MemoryStore<K, V> implements SnapshotResource {
    private final Map<K, V> values = new LinkedHashMap<>();
    private final UnaryOperator<V> copy;
    protected MemoryStore(UnaryOperator<V> copy) { this.copy = copy; }
    protected Optional<V> get(K key) { return Optional.ofNullable(values.get(key)).map(copy); }
    protected List<V> all() { return values.values().stream().map(copy).toList(); }
    protected void put(K key, V value) { values.put(key, copy.apply(value)); }
    protected void remove(K key) { values.remove(key); }
    @Override public Object checkpoint() {
        Map<K, V> snapshot = new LinkedHashMap<>();
        values.forEach((key, value) -> snapshot.put(key, copy.apply(value)));
        return snapshot;
    }
    @Override @SuppressWarnings("unchecked") public void restore(Object checkpoint) {
        values.clear();
        ((Map<K, V>) checkpoint).forEach((key, value) -> values.put(key, copy.apply(value)));
    }
}
