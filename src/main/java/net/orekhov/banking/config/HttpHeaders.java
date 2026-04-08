package net.orekhov.banking.config;

public final class HttpHeaders {

    private HttpHeaders() {}

    public static final String AUTHORIZATION = "Authorization";
    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    public static final String X_REQUEST_ID = "X-Request-ID";
    public static final String X_CORRELATION_ID = "X-Correlation-ID";
    public static final String BEARER_PREFIX = "Bearer ";
}
