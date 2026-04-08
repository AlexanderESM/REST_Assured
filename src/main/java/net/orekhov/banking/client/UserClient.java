package net.orekhov.banking.client;

import io.restassured.response.ValidatableResponse;
import net.orekhov.banking.config.ApiRoutes;
import net.orekhov.banking.model.request.CreateUserRequest;
import net.orekhov.banking.model.response.UserResponse;

public final class UserClient {

    private UserClient() {}

    public static ValidatableResponse create(CreateUserRequest request) {
        return BaseClient.post(ApiRoutes.USERS, request);
    }

    public static ValidatableResponse getById(int id) {
        return BaseClient.getById(ApiRoutes.USER_BY_ID, id);
    }

    public static UserResponse createAndExtract(CreateUserRequest request) {
        return create(request)
                .statusCode(201)
                .extract().as(UserResponse.class);
    }
}
