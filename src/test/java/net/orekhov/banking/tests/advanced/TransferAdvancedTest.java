package net.orekhov.banking.tests.advanced;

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
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.hamcrest.Matchers.hasSize;

@Tag("advanced")
@Epic("Banking API")
@Feature("Transfers — Advanced")
@Story("Reliability & Consistency")
@Owner("QA Team")
@DisplayName("Transfer API — Advanced")
class TransferAdvancedTest extends BaseTest {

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
    @DisplayName("Idempotency — duplicate request does not double-charge")
    void shouldBeIdempotent() {
        String key = TestDataGenerator.randomIdempotencyKey();
        var request = TransferRequestBuilder.aTransfer()
                .from(sender.getId()).to(receiver.getId()).amount(2000.0).build();

        TransferResponse first = TransferClient.transfer(request, key)
                .statusCode(201).extract().as(TransferResponse.class);
        TransferResponse second = TransferClient.transfer(request, key)
                .statusCode(200).extract().as(TransferResponse.class);

        TransferAssertions.assertTransfer(second).isSameAs(first);
        AccountAssertions.assertAccount(sender.getId()).hasBalance(8000.0);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Concurrency — two parallel transfers from same account, one must fail")
    void shouldHandleConcurrentTransfers() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            var r1 = TransferRequestBuilder.aTransfer()
                    .from(sender.getId()).to(receiver.getId()).amount(6000.0).build();
            var r2 = TransferRequestBuilder.aTransfer()
                    .from(sender.getId()).to(receiver.getId()).amount(6000.0).build();

            Future<Integer> f1 = executor.submit(() ->
                    TransferClient.transfer(r1, TestDataGenerator.randomIdempotencyKey()).extract().statusCode());
            Future<Integer> f2 = executor.submit(() ->
                    TransferClient.transfer(r2, TestDataGenerator.randomIdempotencyKey()).extract().statusCode());

            int s1 = f1.get(), s2 = f2.get();
            SoftAssertions.assertSoftly(soft -> {
                soft.assertThat(s1 == 201 || s2 == 201).as("At least one succeeds").isTrue();
                soft.assertThat(s1 == 201 && s2 == 201).as("Both cannot succeed").isFalse();
            });
        } finally {
            executor.shutdown();
        }
    }

    @Test
    @DisplayName("Consistency — total balance unchanged after transfer")
    void shouldMaintainTotalBalance() {
        BigDecimal total = sender.getBalance().add(receiver.getBalance());

        TransferClient.transferAndExtract(
                TransferRequestBuilder.aTransfer()
                        .from(sender.getId()).to(receiver.getId()).amount(2500.0).build(),
                TestDataGenerator.randomIdempotencyKey());

        AccountAssertions.assertTotalBalanceUnchanged(sender.getId(), receiver.getId(), total);
    }

    @Test
    @DisplayName("Consistency — transaction amount matches balance delta")
    void shouldMatchTransactionAmountWithBalanceDelta() {
        BigDecimal senderBefore = sender.getBalance();

        TransferResponse tx = TransferClient.transferAndExtract(
                TransferRequestBuilder.aTransfer()
                        .from(sender.getId()).to(receiver.getId()).amount(1500.0).build(),
                TestDataGenerator.randomIdempotencyKey());

        TransferAssertions.assertTransfer(tx).hasAmount(1500.0);
        AccountAssertions.assertAccount(sender.getId()).hasBalance(senderBefore.subtract(BigDecimal.valueOf(1500.0)));
    }

    @Test
    @DisplayName("Pagination — page 0 size 1 returns single item")
    void shouldPaginateTransactions() {
        TransferClient.transferAndExtract(
                TransferRequestBuilder.aTransfer()
                        .from(sender.getId()).to(receiver.getId()).amount(100.0).build(),
                TestDataGenerator.randomIdempotencyKey());
        TransferClient.transferAndExtract(
                TransferRequestBuilder.aTransfer()
                        .from(sender.getId()).to(receiver.getId()).amount(200.0).build(),
                TestDataGenerator.randomIdempotencyKey());

        TransferClient.getTransactions(0, 1)
                .statusCode(200)
                .body("$", hasSize(1));
    }
}
