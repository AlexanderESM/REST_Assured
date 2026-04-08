package net.orekhov.banking.client;

import io.restassured.response.ValidatableResponse;
import net.orekhov.banking.config.ApiRoutes;
import net.orekhov.banking.model.request.TransferRequest;
import net.orekhov.banking.model.response.TransferResponse;

import java.util.Map;

public final class TransferClient {

    private TransferClient() {}

    public static ValidatableResponse transfer(TransferRequest request, String idempotencyKey) {
        return BaseClient.postIdempotent(ApiRoutes.TRANSFERS, request, idempotencyKey);
    }

    public static ValidatableResponse transfer(TransferRequest request) {
        return BaseClient.post(ApiRoutes.TRANSFERS, request);
    }

    public static TransferResponse transferAndExtract(TransferRequest request, String idempotencyKey) {
        return transfer(request, idempotencyKey)
                .statusCode(201)
                .extract().as(TransferResponse.class);
    }

    public static ValidatableResponse getTransactions() {
        return BaseClient.get(ApiRoutes.TRANSACTIONS);
    }

    public static ValidatableResponse getTransactions(int page, int size) {
        return BaseClient.getWithParams(ApiRoutes.TRANSACTIONS, Map.of("page", page, "size", size));
    }

    public static ValidatableResponse getTransactionsByAccount(int accountId) {
        return BaseClient.getWithParams(ApiRoutes.TRANSACTIONS, "accountId", accountId);
    }
}
