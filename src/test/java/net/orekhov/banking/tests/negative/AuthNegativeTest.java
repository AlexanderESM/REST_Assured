package net.orekhov.banking.tests.negative;

import io.qameta.allure.*;
import net.orekhov.banking.assertions.ErrorAssertions;
import net.orekhov.banking.base.BaseTest;
import net.orekhov.banking.client.AuthClient;
import net.orekhov.banking.client.BaseClient;
import net.orekhov.banking.config.ApiRoutes;
import net.orekhov.banking.model.request.AuthRequest;
import net.orekhov.banking.model.response.ErrorResponse;
import net.orekhov.banking.utils.TestDataGenerator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

@Tag("negative")
@Epic("Banking API")
@Feature("Authentication")
@Story("Auth Validation")
@Owner("QA Team")
@DisplayName("Auth API — Negative")
class AuthNegativeTest extends BaseTest {

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("401 — invalid credentials")
    void shouldReturn401ForInvalidCredentials() {
        ErrorResponse error = AuthClient.login(AuthRequest.builder()
                        .username("wrong").password("wrong").build())
                .statusCode(401)
                .extract().as(ErrorResponse.class);

        ErrorAssertions.assertError(error)
                .hasFullContract(401, "Unauthorized", "Invalid credentials");
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("401 — request without Authorization header")
    void shouldReturn401WithoutToken() {
        BaseClient.postNoAuth(ApiRoutes.USERS, TestDataGenerator.randomUser())
                .statusCode(401)
                .body(matchesJsonSchemaInClasspath("schemas/error-schema.json"));
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("403 — request with expired/invalid token")
    void shouldReturn403WithInvalidToken() {
        ErrorResponse error = BaseClient.postWithToken(
                        ApiRoutes.USERS, TestDataGenerator.randomUser(), "expired-token-xxx")
                .statusCode(403)
                .body(matchesJsonSchemaInClasspath("schemas/error-schema.json"))
                .extract().as(ErrorResponse.class);

        ErrorAssertions.assertError(error)
                .hasFullContract(403, "Forbidden", "Invalid or expired");
    }
}
