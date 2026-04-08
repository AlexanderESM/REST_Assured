package net.orekhov.banking.base;

import net.orekhov.banking.client.AuthClient;
import net.orekhov.banking.client.BaseClient;
import net.orekhov.banking.config.ConfigProvider;
import net.orekhov.banking.mock.BankingMockServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;

public abstract class BaseTest {

    protected static BankingMockServer mockServer;

    @BeforeAll
    static void startMockAndAuth() {
        mockServer = new BankingMockServer(ConfigProvider.port());
        mockServer.start();
        AuthClient.loginAndGetToken(
                ConfigProvider.get("auth.username", "testuser"),
                ConfigProvider.get("auth.password", "password123"));
    }

    @AfterAll
    static void stopMock() {
        BaseClient.clearAuthToken();
        if (mockServer != null) mockServer.stop();
    }
}
