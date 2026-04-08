package net.orekhov.banking.utils.builder;

import net.orekhov.banking.model.request.CreateAccountRequest;

import java.math.BigDecimal;

public final class AccountRequestBuilder {

    private int userId = 1;
    private BigDecimal balance = new BigDecimal("10000.00");
    private String currency = "RUB";

    private AccountRequestBuilder() {}

    public static AccountRequestBuilder anAccount() {
        return new AccountRequestBuilder();
    }

    public AccountRequestBuilder forUser(int userId) {
        this.userId = userId;
        return this;
    }

    public AccountRequestBuilder withBalance(double balance) {
        this.balance = BigDecimal.valueOf(balance);
        return this;
    }

    public AccountRequestBuilder withCurrency(String currency) {
        this.currency = currency;
        return this;
    }

    public CreateAccountRequest build() {
        return CreateAccountRequest.builder()
                .userId(userId).balance(balance).currency(currency).build();
    }
}
