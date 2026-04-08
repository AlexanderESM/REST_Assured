package net.orekhov.banking.tests.resilience;

import io.qameta.allure.*;
import net.orekhov.banking.base.BaseTest;
import net.orekhov.banking.client.AccountClient;
import net.orekhov.banking.client.TransferClient;
import net.orekhov.banking.client.UserClient;
import net.orekhov.banking.model.response.AccountResponse;
import net.orekhov.banking.model.response.UserResponse;
import net.orekhov.banking.utils.TestDataGenerator;
import net.orekhov.banking.utils.builder.TransferRequestBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

@Execution(ExecutionMode.SAME_THREAD)
@Tag("resilience")
@Epic("Banking API")
@Feature("Resilience")
@Story("Fault Tolerance")
@Owner("QA Team")
@DisplayName("Resilience Tests")
class ResilienceTest extends BaseTest {

    private AccountResponse sender;
    private AccountResponse receiver;

    @BeforeEach
    void createAccounts() {
        UserResponse user = UserClient.createAndExtract(TestDataGenerator.randomUser());
        sender = AccountClient.createAndExtract(TestDataGenerator.accountForUser(user.getId(), 10000.0));
        receiver = AccountClient.createAndExtract(TestDataGenerator.accountForUser(user.getId(), 5000.0));
    }

    @AfterEach
    void disableFaults() {
        mockServer.disableFaultInjection();
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Transfer responds within SLA (< 500ms) under normal conditions")
    void shouldRespondWithinSla() {
        var request = TransferRequestBuilder.aTransfer()
                .from(sender.getId()).to(receiver.getId()).amount(100.0).build();

        long start = System.currentTimeMillis();
        TransferClient.transfer(request, TestDataGenerator.randomIdempotencyKey())
                .statusCode(201);
        long latency = System.currentTimeMillis() - start;

        assertThat(latency)
                .as("Response latency should be under 500ms")
                .isLessThan(500);
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Server returns 500 under fault injection — client gets error response")
    void shouldHandle500FromServer() {
        mockServer.enableFaultInjection(100, 0); // 100% fault rate

        var request = TransferRequestBuilder.aTransfer()
                .from(sender.getId()).to(receiver.getId()).amount(100.0).build();

        TransferClient.transfer(request, TestDataGenerator.randomIdempotencyKey())
                .statusCode(500);
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Latency injection — response still arrives (slow but valid)")
    void shouldHandleLatencyInjection() {
        mockServer.enableFaultInjection(0, 200); // 200ms delay, no errors

        var request = TransferRequestBuilder.aTransfer()
                .from(sender.getId()).to(receiver.getId()).amount(100.0).build();

        long start = System.currentTimeMillis();
        TransferClient.transfer(request, TestDataGenerator.randomIdempotencyKey())
                .statusCode(201);
        long latency = System.currentTimeMillis() - start;

        assertThat(latency)
                .as("Should include injected latency")
                .isGreaterThanOrEqualTo(200);
    }
}
