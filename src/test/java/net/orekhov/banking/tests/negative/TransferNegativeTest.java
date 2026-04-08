package net.orekhov.banking.tests.negative;

import io.qameta.allure.*;
import net.orekhov.banking.assertions.ErrorAssertions;
import net.orekhov.banking.base.BaseTest;
import net.orekhov.banking.client.AccountClient;
import net.orekhov.banking.client.TransferClient;
import net.orekhov.banking.client.UserClient;
import net.orekhov.banking.model.response.AccountResponse;
import net.orekhov.banking.model.response.ErrorResponse;
import net.orekhov.banking.model.response.UserResponse;
import net.orekhov.banking.utils.TestDataGenerator;
import net.orekhov.banking.utils.builder.TransferRequestBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

@Tag("negative")
@Epic("Banking API")
@Feature("Transfers")
@Story("Transfer Validation")
@Owner("QA Team")
@DisplayName("Transfer API — Negative")
class TransferNegativeTest extends BaseTest {

    private AccountResponse sender;
    private AccountResponse receiver;

    @BeforeEach
    void createAccounts() {
        UserResponse user = UserClient.createAndExtract(TestDataGenerator.randomUser());
        sender = AccountClient.createAndExtract(TestDataGenerator.accountForUser(user.getId(), 10000.0));
        receiver = AccountClient.createAndExtract(TestDataGenerator.accountForUser(user.getId(), 5000.0));
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Transfer fails with insufficient funds — full error contract")
    void shouldFailWithInsufficientFunds() {
        var request = TransferRequestBuilder.aTransfer()
                .from(sender.getId()).to(receiver.getId()).amount(99999.0).build();

        ErrorResponse error = TransferClient.transfer(request)
                .statusCode(422)
                .body(matchesJsonSchemaInClasspath("schemas/error-schema.json"))
                .extract().as(ErrorResponse.class);

        ErrorAssertions.assertError(error)
                .hasFullContract(422, "Unprocessable Entity", "Insufficient funds");
    }

    @Test
    @DisplayName("Transfer fails with non-existent account")
    void shouldFailWithInvalidAccount() {
        var request = TransferRequestBuilder.aTransfer()
                .from(999999).to(receiver.getId()).amount(100.0).build();

        ErrorResponse error = TransferClient.transfer(request)
                .statusCode(404)
                .body(matchesJsonSchemaInClasspath("schemas/error-schema.json"))
                .extract().as(ErrorResponse.class);

        ErrorAssertions.assertError(error)
                .hasFullContract(404, "Not Found", "not found");
    }

    static Stream<Arguments> invalidAmounts() {
        return Stream.of(
                Arguments.of(-1.0, "negative amount"),
                Arguments.of(-100.0, "large negative amount"),
                Arguments.of(-0.01, "small negative amount"),
                Arguments.of(0.0, "zero amount")
        );
    }

    @ParameterizedTest(name = "Transfer fails with {1}: {0}")
    @MethodSource("invalidAmounts")
    @DisplayName("Transfer fails with invalid amount")
    void shouldFailWithInvalidAmount(double amount, String description) {
        var request = TransferRequestBuilder.aTransfer()
                .from(sender.getId()).to(receiver.getId()).amount(amount).build();

        ErrorResponse error = TransferClient.transfer(request)
                .statusCode(400)
                .body(matchesJsonSchemaInClasspath("schemas/error-schema.json"))
                .extract().as(ErrorResponse.class);

        ErrorAssertions.assertError(error).hasStatus(400).hasError("Bad Request");
    }

    @Test
    @DisplayName("404 for non-existent user")
    void shouldReturn404ForMissingUser() {
        UserClient.getById(999999)
                .statusCode(404)
                .body(matchesJsonSchemaInClasspath("schemas/error-schema.json"));
    }

    @Test
    @DisplayName("404 for non-existent account")
    void shouldReturn404ForMissingAccount() {
        AccountClient.getById(999999)
                .statusCode(404)
                .body(matchesJsonSchemaInClasspath("schemas/error-schema.json"));
    }
}
