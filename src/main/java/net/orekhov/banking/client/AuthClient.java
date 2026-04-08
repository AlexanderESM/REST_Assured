package net.orekhov.banking.client;

import io.qameta.allure.Step;
import io.restassured.response.ValidatableResponse;
import net.orekhov.banking.config.ApiRoutes;
import net.orekhov.banking.model.request.AuthRequest;
import net.orekhov.banking.model.response.AuthResponse;

public final class AuthClient {

    private AuthClient() {}

    @Step("Login as {request.username}")
    public static ValidatableResponse login(AuthRequest request) {
        return BaseClient.post(ApiRoutes.AUTH_LOGIN, request);
    }

    public static AuthResponse loginAndExtract(AuthRequest request) {
        return login(request)
                .statusCode(200)
                .extract().as(AuthResponse.class);
    }

    public static String loginAndGetToken(String username, String password) {
        AuthRequest request = AuthRequest.builder()
                .username(username)
                .password(password)
                .build();
        AuthResponse response = loginAndExtract(request);
        BaseClient.setAuthToken(response.getToken());
        return response.getToken();
    }
}
