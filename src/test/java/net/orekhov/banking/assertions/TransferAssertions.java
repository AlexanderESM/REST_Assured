package net.orekhov.banking.assertions;

import io.qameta.allure.Step;
import net.orekhov.banking.client.TransferClient;
import net.orekhov.banking.model.response.TransferResponse;
import org.assertj.core.api.SoftAssertions;
import org.assertj.core.data.Offset;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

public final class TransferAssertions {

    private static final Offset<BigDecimal> TOLERANCE = Offset.offset(new BigDecimal("0.01"));
    private final TransferResponse tx;

    private TransferAssertions(TransferResponse tx) {
        this.tx = tx;
    }

    public static TransferAssertions assertTransfer(TransferResponse tx) {
        return new TransferAssertions(tx);
    }

    @Step("Assert transfer completed")
    public TransferAssertions isCompleted() {
        assertThat(tx.getStatus()).as("Transfer status").isEqualTo("COMPLETED");
        return this;
    }

    public TransferAssertions hasAmount(double expected) {
        assertThat(tx.getAmount()).as("Transfer amount")
                .isCloseTo(BigDecimal.valueOf(expected), TOLERANCE);
        return this;
    }

    public TransferAssertions hasAccounts(int from, int to) {
        SoftAssertions.assertSoftly(soft -> {
            soft.assertThat(tx.getFromAccountId()).as("From account").isEqualTo(from);
            soft.assertThat(tx.getToAccountId()).as("To account").isEqualTo(to);
        });
        return this;
    }

    @Step("Assert transaction exists in history")
    public TransferAssertions existsInHistory() {
        TransferClient.getTransactions()
                .statusCode(200)
                .body("id", org.hamcrest.Matchers.hasItem(tx.getId()));
        return this;
    }

    public TransferAssertions isSameAs(TransferResponse other) {
        assertThat(tx.getId()).as("Transaction ID").isEqualTo(other.getId());
        return this;
    }
}
