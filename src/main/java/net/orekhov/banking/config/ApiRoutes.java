package net.orekhov.banking.config;

public final class ApiRoutes {

    private ApiRoutes() {}

    public static final String AUTH_LOGIN = "/auth/login";

    public static final String USERS = "/users";
    public static final String USER_BY_ID = "/users/{id}";

    public static final String ACCOUNTS = "/accounts";
    public static final String ACCOUNT_BY_ID = "/accounts/{id}";

    public static final String TRANSFERS = "/transfers";
    public static final String TRANSACTIONS = "/transactions";
}
