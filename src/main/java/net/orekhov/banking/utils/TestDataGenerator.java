package net.orekhov.banking.utils;

import net.orekhov.banking.model.request.CreateAccountRequest;
import net.orekhov.banking.model.request.CreateUserRequest;

import java.math.BigDecimal;
import java.util.UUID;

public final class TestDataGenerator {

    private TestDataGenerator() {}

    public static CreateUserRequest randomUser() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return CreateUserRequest.builder()
                .name("user_" + suffix)
                .email("user_" + suffix + "@test.com")
                .build();
    }

    public static CreateAccountRequest accountForUser(int userId, double balance) {
        return CreateAccountRequest.builder()
                .userId(userId)
                .balance(BigDecimal.valueOf(balance))
                .currency("RUB")
                .build();
    }

    public static String randomIdempotencyKey() {
        return UUID.randomUUID().toString();
    }

    public static String randomCorrelationId() {
        return "corr-" + UUID.randomUUID().toString().substring(0, 12);
    }
}
