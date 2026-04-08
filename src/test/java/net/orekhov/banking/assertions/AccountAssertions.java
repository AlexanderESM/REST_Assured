package net.orekhov.banking.assertions;

import io.qameta.allure.Step;
import net.orekhov.banking.client.AccountClient;
import org.assertj.core.api.SoftAssertions;
import org.assertj.core.data.Offset;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

public final class AccountAssertions {

    private static final Offset<BigDecimal> TOLERANCE = Offset.offset(new BigDecimal("0.01"));
    private final int accountId;

    private AccountAssertions(int accountId) {
        this.accountId = accountId;
    }

    public static AccountAssertions assertAccount(int accountId) {
        return new AccountAssertions(accountId);
    }

    @Step("Assert balance of account {accountId} equals {expected}")
    public AccountAssertions hasBalance(BigDecimal expected) {
        BigDecimal actual = AccountClient.getBalance(accountId);
        assertThat(actual).as("Balance of account %d", accountId)
                .isCloseTo(expected, TOLERANCE);
        return this;
    }

    public AccountAssertions hasBalance(double expected) {
        return hasBalance(BigDecimal.valueOf(expected));
    }

    @Step("Assert balances after transfer")
    public static void assertBalancesAfterTransfer(
            int senderId, BigDecimal senderBefore,
            int receiverId, BigDecimal receiverBefore,
            BigDecimal amount) {
        BigDecimal senderAfter = AccountClient.getBalance(senderId);
        BigDecimal receiverAfter = AccountClient.getBalance(receiverId);

        SoftAssertions.assertSoftly(soft -> {
            soft.assertThat(senderAfter).as("Sender balance")
                    .isCloseTo(senderBefore.subtract(amount), TOLERANCE);
            soft.assertThat(receiverAfter).as("Receiver balance")
                    .isCloseTo(receiverBefore.add(amount), TOLERANCE);
        });
    }

    @Step("Assert total balance unchanged across accounts {id1} and {id2}")
    public static void assertTotalBalanceUnchanged(int id1, int id2, BigDecimal expectedTotal) {
        BigDecimal actual = AccountClient.getBalance(id1).add(AccountClient.getBalance(id2));
        assertThat(actual).as("Total balance").isCloseTo(expectedTotal, TOLERANCE);
    }
}
