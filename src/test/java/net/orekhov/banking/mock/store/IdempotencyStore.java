package net.orekhov.banking.mock.store;

import net.orekhov.banking.model.response.TransferResponse;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class IdempotencyStore {

    private final Map<String, TransferResponse> store = new ConcurrentHashMap<>();

    public TransferResponse get(String key) {
        return key != null ? store.get(key) : null;
    }

    public boolean contains(String key) {
        return key != null && store.containsKey(key);
    }

    public void put(String key, TransferResponse response) {
        if (key != null) store.put(key, response);
    }

    public void clear() {
        store.clear();
    }
}
