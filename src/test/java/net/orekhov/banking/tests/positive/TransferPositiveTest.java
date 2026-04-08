package net.orekhov.banking.tests.positive;

import io.qameta.allure.*;
import net.orekhov.banking.assertions.AccountAssertions;
import net.orekhov.banking.assertions.TransferAssertions;
import net.orekhov.banking.base.BaseTest;
import net.orekhov.banking.client.AccountClient;
import net.orekhov.banking.client.TransferClient;
import net.orekhov.banking.client.UserClient;
import net.orekhov.banking.model.response.AccountResponse;
import net.orekhov.banking.model.response.TransferResponse;
import net.orekhov.banking.model.response.UserResponse;
import net.orekhov.banking.utils.TestDataGenerator;
import net.orekhov.banking.utils.builder.TransferRequestBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

@Tag("positive")
@Epic("Banking API")
@Feature("Transfers")
@Story("Money Transfer")
@Owner("QA Team")
@DisplayName("Transfer API — Positive")
class TransferPositiveTest extends BaseTest {

    private AccountResponse sender;
    private AccountResponse receiver;

    @BeforeEach
    void createAccounts() {
        UserResponse user = UserClient.createAndExtract(TestDataGenerator.randomUser());
        sender = AccountClient.createAndExtract(TestDataGenerator.accountForUser(user.getId(), 10000.0));
        receiver = AccountClient.createAndExtract(TestDataGenerator.accountForUser(user.getId(), 5000.0));
    }

    @Test
    @Tag("smoke")
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Successful transfer — status COMPLETED, schema valid")
    void shouldTransferSuccessfully() {
        var request = TransferRequestBuilder.aTransfer()
                .from(sender.getId()).to(receiver.getId()).amount(1000.0).build();

        TransferResponse tx = TransferClient.transfer(request, TestDataGenerator.randomIdempotencyKey())
                .statusCode(201)
                .body(matchesJsonSchemaInClasspath("schemas/transfer-schema.json"))
                .extract().as(TransferResponse.class);

        TransferAssertions.assertTransfer(tx)
                .isCompleted()
                .hasAmount(1000.0)
                .hasAccounts(sender.getId(), receiver.getId());
    }

    @Test
    @Tag("smoke")
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Sender balance decreases, receiver balance increases")
    void shouldUpdateBalancesCorrectly() {
        double amount = 3000.0;

        TransferClient.transferAndExtract(
                TransferRequestBuilder.aTransfer()
                        .from(sender.getId()).to(receiver.getId()).amount(amount).build(),
                TestDataGenerator.randomIdempotencyKey());

        AccountAssertions.assertBalancesAfterTransfer(
                sender.getId(), sender.getBalance(),
                receiver.getId(), receiver.getBalance(),
                java.math.BigDecimal.valueOf(amount));
    }

    @Test
    @DisplayName("Transaction appears in history")
    void shouldAppearInTransactionHistory() {
        TransferResponse tx = TransferClient.transferAndExtract(
                TransferRequestBuilder.aTransfer()
                        .from(sender.getId()).to(receiver.getId()).amount(500.0).build(),
                TestDataGenerator.randomIdempotencyKey());

        TransferAssertions.assertTransfer(tx).existsInHistory();
    }

    @Test
    @DisplayName("Filter transactions by accountId")
    void shouldFilterTransactionsByAccount() {
        TransferClient.transferAndExtract(
                TransferRequestBuilder.aTransfer()
                        .from(sender.getId()).to(receiver.getId()).amount(100.0).build(),
                TestDataGenerator.randomIdempotencyKey());

        TransferClient.getTransactionsByAccount(sender.getId())
                .statusCode(200)
                .body("size()", greaterThan(0));
    }
}
