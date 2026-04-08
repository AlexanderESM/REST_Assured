package net.orekhov.banking.client;

import io.qameta.allure.Step;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.LogDetail;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import net.orekhov.banking.config.ConfigProvider;
import net.orekhov.banking.config.HttpHeaders;
import net.orekhov.banking.utils.TestDataGenerator;

import static io.restassured.RestAssured.given;

public final class BaseClient {

    private static volatile String authToken;

    private BaseClient() {}

    public static void setAuthToken(String token) {
        authToken = token;
    }

    public static void clearAuthToken() {
        authToken = null;
    }

    public static RequestSpecification baseSpec() {
        return buildSpec(authToken);
    }

    private static RequestSpecification buildSpec(String token) {
        RequestSpecBuilder builder = new RequestSpecBuilder()
                .setBaseUri(ConfigProvider.baseUrl())
                .setPort(ConfigProvider.port())
                .setBasePath(ConfigProvider.basePath())
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .addFilter(new AllureRestAssured())
                .addHeader(HttpHeaders.X_REQUEST_ID, TestDataGenerator.randomIdempotencyKey())
                .addHeader(HttpHeaders.X_CORRELATION_ID, TestDataGenerator.randomCorrelationId())
                .setConfig(io.restassured.RestAssured.config()
                        .httpClient(io.restassured.config.HttpClientConfig.httpClientConfig()
                                .setParam("http.connection.timeout", ConfigProvider.connectTimeout())
                                .setParam("http.socket.timeout", ConfigProvider.responseTimeout())))
                .log(LogDetail.ALL);

        if (token != null) {
            builder.addHeader(HttpHeaders.AUTHORIZATION, HttpHeaders.BEARER_PREFIX + token);
        }

        return builder.build();
    }

    @Step("POST {path}")
    public static ValidatableResponse post(String path, Object body) {
        return given()
                .spec(baseSpec())
                .body(body)
                .when()
                .post(path)
                .then();
    }

    @Step("POST {path} with Idempotency-Key")
    public static ValidatableResponse postIdempotent(String path, Object body, String idempotencyKey) {
        return given()
                .spec(baseSpec())
                .header(HttpHeaders.IDEMPOTENCY_KEY, idempotencyKey)
                .body(body)
                .when()
                .post(path)
                .then();
    }

    @Step("GET {path}")
    public static ValidatableResponse get(String path) {
        return given()
                .spec(baseSpec())
                .when()
                .get(path)
                .then();
    }

    @Step("GET {path}/{id}")
    public static ValidatableResponse getById(String path, int id) {
        return given()
                .spec(baseSpec())
                .pathParam("id", id)
                .when()
                .get(path)
                .then();
    }

    @Step("GET {path} with query params")
    public static ValidatableResponse getWithParams(String path, String paramName, Object paramValue) {
        return given()
                .spec(baseSpec())
                .queryParam(paramName, paramValue)
                .when()
                .get(path)
                .then();
    }

    @Step("GET {path} with multiple query params")
    public static ValidatableResponse getWithParams(String path, java.util.Map<String, Object> params) {
        return given()
                .spec(baseSpec())
                .queryParams(params)
                .when()
                .get(path)
                .then();
    }

    @Step("POST {path} without auth")
    public static ValidatableResponse postNoAuth(String path, Object body) {
        return given()
                .spec(buildSpec(null))
                .body(body)
                .when()
                .post(path)
                .then();
    }

    @Step("POST {path} with token")
    public static ValidatableResponse postWithToken(String path, Object body, String token) {
        return given()
                .spec(buildSpec(token))
                .body(body)
                .when()
                .post(path)
                .then();
    }
}
