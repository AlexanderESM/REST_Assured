package net.orekhov.banking.client;

import io.restassured.response.ValidatableResponse;
import net.orekhov.banking.config.ApiRoutes;
import net.orekhov.banking.model.request.CreateAccountRequest;
import net.orekhov.banking.model.response.AccountResponse;

import java.math.BigDecimal;

public final class AccountClient {

    private AccountClient() {}

    public static ValidatableResponse create(CreateAccountRequest request) {
        return BaseClient.post(ApiRoutes.ACCOUNTS, request);
    }

    public static ValidatableResponse getById(int id) {
        return BaseClient.getById(ApiRoutes.ACCOUNT_BY_ID, id);
    }

    public static AccountResponse createAndExtract(CreateAccountRequest request) {
        return create(request)
                .statusCode(201)
                .extract().as(AccountResponse.class);
    }

    public static BigDecimal getBalance(int id) {
        return getById(id)
                .statusCode(200)
                .extract().as(AccountResponse.class)
                .getBalance();
    }
}
