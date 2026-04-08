package net.orekhov.banking.tests.negative;

import io.qameta.allure.*;
import io.restassured.http.ContentType;
import net.orekhov.banking.base.BaseTest;
import net.orekhov.banking.client.AccountClient;
import net.orekhov.banking.client.BaseClient;
import net.orekhov.banking.client.TransferClient;
import net.orekhov.banking.client.UserClient;
import net.orekhov.banking.config.ApiRoutes;
import net.orekhov.banking.model.response.AccountResponse;
import net.orekhov.banking.model.response.TransferResponse;
import net.orekhov.banking.model.response.UserResponse;
import net.orekhov.banking.utils.TestDataGenerator;
import net.orekhov.banking.utils.builder.TransferRequestBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("negative")
@Epic("Banking API")
@Feature("HTTP Headers")
@Story("Header Validation")
@Owner("QA Team")
@DisplayName("Header Negative Tests")
class HeaderNegativeTest extends BaseTest {

    private AccountResponse sender;
    private AccountResponse receiver;

    @BeforeEach
    void createAccounts() {
        UserResponse user = UserClient.createAndExtract(TestDataGenerator.randomUser());
        sender = AccountClient.createAndExtract(TestDataGenerator.accountForUser(user.getId(), 10000.0));
        receiver = AccountClient.createAndExtract(TestDataGenerator.accountForUser(user.getId(), 5000.0));
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Transfer without Idempotency-Key still succeeds (key is optional)")
    void shouldTransferWithoutIdempotencyKey() {
        var request = TransferRequestBuilder.aTransfer()
                .from(sender.getId()).to(receiver.getId()).amount(100.0).build();

        TransferClient.transfer(request)
                .statusCode(201);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Duplicate Idempotency-Key with same payload returns cached response")
    void shouldReturnCachedForDuplicateKey() {
        String key = TestDataGenerator.randomIdempotencyKey();
        var request = TransferRequestBuilder.aTransfer()
                .from(sender.getId()).to(receiver.getId()).amount(500.0).build();

        TransferResponse first = TransferClient.transfer(request, key)
                .statusCode(201).extract().as(TransferResponse.class);
        TransferResponse second = TransferClient.transfer(request, key)
                .statusCode(200).extract().as(TransferResponse.class);

        assertThat(second.getId()).isEqualTo(first.getId());
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Duplicate Idempotency-Key with different amount returns original (not new)")
    void shouldReturnOriginalForDuplicateKeyDifferentPayload() {
        String key = TestDataGenerator.randomIdempotencyKey();
        var request1 = TransferRequestBuilder.aTransfer()
                .from(sender.getId()).to(receiver.getId()).amount(500.0).build();
        var request2 = TransferRequestBuilder.aTransfer()
                .from(sender.getId()).to(receiver.getId()).amount(999.0).build();

        TransferResponse first = TransferClient.transfer(request1, key)
                .statusCode(201).extract().as(TransferResponse.class);
        TransferResponse second = TransferClient.transfer(request2, key)
                .statusCode(200).extract().as(TransferResponse.class);

        assertThat(second.getAmount())
                .as("Should return original amount, not new one")
                .isEqualTo(first.getAmount());
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Request with invalid Content-Type returns error")
    void shouldRejectInvalidContentType() {
        given()
                .spec(BaseClient.baseSpec())
                .contentType(ContentType.XML)
                .body("<transfer/>")
                .when()
                .post(ApiRoutes.TRANSFERS)
                .then()
                .statusCode(org.hamcrest.Matchers.anyOf(
                        org.hamcrest.Matchers.is(400),
                        org.hamcrest.Matchers.is(415),
                        org.hamcrest.Matchers.is(500)));
    }
}
