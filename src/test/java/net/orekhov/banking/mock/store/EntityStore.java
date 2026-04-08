package net.orekhov.banking.mock.store;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class EntityStore<T> {

    private final Map<Integer, T> data = new ConcurrentHashMap<>();
    private final AtomicInteger sequence = new AtomicInteger(1);

    public int nextId() {
        return sequence.getAndIncrement();
    }

    public void put(int id, T entity) {
        data.put(id, entity);
    }

    public T get(int id) {
        return data.get(id);
    }

    public void clear() {
        data.clear();
        sequence.set(1);
    }
}
