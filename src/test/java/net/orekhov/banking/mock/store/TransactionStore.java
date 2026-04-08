package net.orekhov.banking.mock.store;

import net.orekhov.banking.model.response.TransferResponse;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class TransactionStore {

    private final List<TransferResponse> transactions = new CopyOnWriteArrayList<>();

    public void add(TransferResponse tx) {
        transactions.add(tx);
    }

    public List<TransferResponse> findAll() {
        return List.copyOf(transactions);
    }

    public List<TransferResponse> findByAccount(int accountId) {
        return transactions.stream()
                .filter(tx -> tx.getFromAccountId() == accountId || tx.getToAccountId() == accountId)
                .toList();
    }

    public List<TransferResponse> paginate(List<TransferResponse> source, int page, int size) {
        int from = Math.min(page * size, source.size());
        int to = Math.min(from + size, source.size());
        return source.subList(from, to);
    }

    public void clear() {
        transactions.clear();
    }
}
