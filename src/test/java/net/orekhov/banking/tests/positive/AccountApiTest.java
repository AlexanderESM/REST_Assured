package net.orekhov.banking.tests.positive;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import net.orekhov.banking.base.BaseTest;
import net.orekhov.banking.client.AccountClient;
import net.orekhov.banking.client.UserClient;
import net.orekhov.banking.model.response.AccountResponse;
import net.orekhov.banking.model.response.UserResponse;
import net.orekhov.banking.utils.TestDataGenerator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

@Tag("positive")
@Epic("Banking API")
@Feature("Accounts")
@DisplayName("Account API — Positive")
class AccountApiTest extends BaseTest {

    @Test
    @DisplayName("POST /accounts — create account, validate schema")
    void shouldCreateAccount() {
        UserResponse user = UserClient.createAndExtract(TestDataGenerator.randomUser());

        AccountClient.create(TestDataGenerator.accountForUser(user.getId(), 5000.0))
                .statusCode(201)
                .body(matchesJsonSchemaInClasspath("schemas/account-schema.json"))
                .body("userId", equalTo(user.getId()))
                .body("currency", equalTo("RUB"));
    }

    @Test
    @DisplayName("GET /accounts/{id} — get account balance")
    void shouldGetAccountBalance() {
        UserResponse user = UserClient.createAndExtract(TestDataGenerator.randomUser());
        AccountResponse created = AccountClient.createAndExtract(
                TestDataGenerator.accountForUser(user.getId(), 10000.0));

        BigDecimal balance = AccountClient.getBalance(created.getId());
        assertThat(balance).isEqualByComparingTo(new BigDecimal("10000.0"));
    }
}
