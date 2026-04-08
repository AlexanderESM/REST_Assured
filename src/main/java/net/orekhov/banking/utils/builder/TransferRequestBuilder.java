package net.orekhov.banking.utils.builder;

import net.orekhov.banking.model.request.TransferRequest;

import java.math.BigDecimal;

public final class TransferRequestBuilder {

    private int fromAccountId = 1;
    private int toAccountId = 2;
    private BigDecimal amount = new BigDecimal("1000.00");

    private TransferRequestBuilder() {}

    public static TransferRequestBuilder aTransfer() {
        return new TransferRequestBuilder();
    }

    public TransferRequestBuilder from(int fromAccountId) {
        this.fromAccountId = fromAccountId;
        return this;
    }

    public TransferRequestBuilder to(int toAccountId) {
        this.toAccountId = toAccountId;
        return this;
    }

    public TransferRequestBuilder amount(double amount) {
        this.amount = BigDecimal.valueOf(amount);
        return this;
    }

    public TransferRequestBuilder amount(BigDecimal amount) {
        this.amount = amount;
        return this;
    }

    public TransferRequest build() {
        return TransferRequest.builder()
                .fromAccountId(fromAccountId).toAccountId(toAccountId).amount(amount).build();
    }
}
