package net.orekhov.banking.mock;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.extension.ResponseDefinitionTransformerV2;
import com.github.tomakehurst.wiremock.http.Request;
import com.github.tomakehurst.wiremock.http.ResponseDefinition;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;
import net.orekhov.banking.mock.store.EntityStore;
import net.orekhov.banking.mock.store.IdempotencyStore;
import net.orekhov.banking.mock.store.TransactionStore;
import net.orekhov.banking.model.request.*;
import net.orekhov.banking.model.response.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

public class BankingMockServer {

    private static final Logger log = LoggerFactory.getLogger(BankingMockServer.class);
    private static final String VALID_TOKEN = "test-jwt-token-2024";
    private static final String ADMIN_TOKEN = "admin-jwt-token-2024";

    private final WireMockServer server;
    private final ObjectMapper mapper = new ObjectMapper();

    private final EntityStore<UserResponse> users = new EntityStore<>();
    private final EntityStore<AccountResponse> accounts = new EntityStore<>();
    private final IdempotencyStore idempotency = new IdempotencyStore();
    private final TransactionStore transactions = new TransactionStore();
    private final AtomicInteger transferSeq = new AtomicInteger(1);
    private final ReentrantLock transferLock = new ReentrantLock(true);

    private volatile int faultRatePercent = 0;
    private volatile long latencyMs = 0;

    public BankingMockServer(int port) {
        server = new WireMockServer(options().port(port).extensions(new BankingTransformer()));
    }

    public void enableFaultInjection(int faultRatePercent, long latencyMs) {
        this.faultRatePercent = faultRatePercent;
        this.latencyMs = latencyMs;
    }

    public void disableFaultInjection() {
        this.faultRatePercent = 0;
        this.latencyMs = 0;
    }

    public void start() {
        server.start();
        WireMock.configureFor("localhost", server.port());
        registerStubs();
        log.info("mock=started port={}", server.port());
    }

    public void stop() {
        server.stop();
    }

    public void reset() {
        users.clear();
        accounts.clear();
        idempotency.clear();
        transactions.clear();
        transferSeq.set(1);
    }

    private void registerStubs() {
        stubFor(post(urlEqualTo("/api/v1/auth/login")).willReturn(aResponse().withTransformers("banking-transformer")));
        stubFor(post(urlEqualTo("/api/v1/users")).willReturn(aResponse().withTransformers("banking-transformer")));
        stubFor(get(urlMatching("/api/v1/users/\\d+")).willReturn(aResponse().withTransformers("banking-transformer")));
        stubFor(post(urlEqualTo("/api/v1/accounts")).willReturn(aResponse().withTransformers("banking-transformer")));
        stubFor(get(urlMatching("/api/v1/accounts/\\d+")).willReturn(aResponse().withTransformers("banking-transformer")));
        stubFor(post(urlEqualTo("/api/v1/transfers")).willReturn(aResponse().withTransformers("banking-transformer")));
        stubFor(get(urlMatching("/api/v1/transactions.*")).willReturn(aResponse().withTransformers("banking-transformer")));
    }

    private class BankingTransformer implements ResponseDefinitionTransformerV2 {
        @Override public String getName() { return "banking-transformer"; }
        @Override public boolean applyGlobally() { return false; }

        @Override
        public ResponseDefinition transform(ServeEvent serveEvent) {
            Request request = serveEvent.getRequest();
            String url = request.getUrl();
            String path = url.contains("?") ? url.substring(0, url.indexOf('?')) : url;
            String method = request.getMethod().getName();

            log.info("[{}] {} {}", request.getHeader("X-Correlation-ID"), method, url);

            if (latencyMs > 0) {
                try { Thread.sleep(latencyMs); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }
            if (faultRatePercent > 0 && java.util.concurrent.ThreadLocalRandom.current().nextInt(100) < faultRatePercent) {
                return error(500, "Internal Server Error", "Simulated fault injection", path);
            }

            try {
                if ("POST".equals(method) && path.equals("/api/v1/auth/login")) return handleLogin(request, path);

                ResponseDefinition authErr = checkAuth(request, path);
                if (authErr != null) return authErr;

                if ("POST".equals(method) && path.equals("/api/v1/users")) return handleCreateUser(request);
                if ("GET".equals(method) && path.matches("/api/v1/users/\\d+")) return handleGetUser(path);
                if ("POST".equals(method) && path.equals("/api/v1/accounts")) return handleCreateAccount(request);
                if ("GET".equals(method) && path.matches("/api/v1/accounts/\\d+")) return handleGetAccount(path);
                if ("POST".equals(method) && path.equals("/api/v1/transfers")) return handleTransfer(request, path);
                if ("GET".equals(method) && path.equals("/api/v1/transactions")) return handleGetTransactions(url);
            } catch (Exception e) {
                log.error("error={}", e.getMessage(), e);
                return error(500, "Internal Server Error", e.getMessage(), path);
            }
            return error(404, "Not Found", "Endpoint not found", path);
        }

        private ResponseDefinition handleLogin(Request request, String path) throws JsonProcessingException {
            AuthRequest body = mapper.readValue(request.getBodyAsString(), AuthRequest.class);
            if ("testuser".equals(body.getUsername()) && "password123".equals(body.getPassword()))
                return json(200, AuthResponse.builder().token(VALID_TOKEN).expiresAt(Instant.now().plusSeconds(3600).toString()).build());
            if ("admin".equals(body.getUsername()) && "admin123".equals(body.getPassword()))
                return json(200, AuthResponse.builder().token(ADMIN_TOKEN).expiresAt(Instant.now().plusSeconds(3600).toString()).build());
            return error(401, "Unauthorized", "Invalid credentials", path);
        }

        private ResponseDefinition checkAuth(Request request, String path) {
            String h = request.getHeader("Authorization");
            if (h == null || !h.startsWith("Bearer ")) return error(401, "Unauthorized", "Missing or invalid Authorization header", path);
            String token = h.substring(7);
            if (!VALID_TOKEN.equals(token) && !ADMIN_TOKEN.equals(token)) return error(403, "Forbidden", "Invalid or expired token", path);
            return null;
        }

        private ResponseDefinition handleCreateUser(Request req) throws JsonProcessingException {
            CreateUserRequest body = mapper.readValue(req.getBodyAsString(), CreateUserRequest.class);
            int id = users.nextId();
            UserResponse user = UserResponse.builder().id(id).name(body.getName()).email(body.getEmail()).build();
            users.put(id, user);
            return json(201, user);
        }

        private ResponseDefinition handleGetUser(String path) {
            UserResponse u = users.get(extractId(path));
            return u != null ? json(200, u) : error(404, "Not Found", "User not found", path);
        }

        private ResponseDefinition handleCreateAccount(Request req) throws JsonProcessingException {
            CreateAccountRequest body = mapper.readValue(req.getBodyAsString(), CreateAccountRequest.class);
            int id = accounts.nextId();
            AccountResponse acc = AccountResponse.builder()
                    .id(id).userId(body.getUserId()).balance(body.getBalance())
                    .currency(body.getCurrency() != null ? body.getCurrency() : "RUB").build();
            accounts.put(id, acc);
            return json(201, acc);
        }

        private ResponseDefinition handleGetAccount(String path) {
            AccountResponse a = accounts.get(extractId(path));
            return a != null ? json(200, a) : error(404, "Not Found", "Account not found", path);
        }

        private ResponseDefinition handleTransfer(Request req, String path) throws JsonProcessingException {
            TransferRequest body = mapper.readValue(req.getBodyAsString(), TransferRequest.class);
            if (body.getAmount() == null || body.getAmount().compareTo(BigDecimal.ZERO) < 0)
                return error(400, "Bad Request", "Amount must be positive", path);
            if (body.getAmount().compareTo(BigDecimal.ZERO) == 0)
                return error(400, "Bad Request", "Amount must not be zero", path);

            String key = req.getHeader("Idempotency-Key");
            if (idempotency.contains(key)) return json(200, idempotency.get(key));

            transferLock.lock();
            try {
                if (idempotency.contains(key)) return json(200, idempotency.get(key));

                AccountResponse from = accounts.get(body.getFromAccountId());
                AccountResponse to = accounts.get(body.getToAccountId());
                if (from == null || to == null) return error(404, "Not Found", "Account not found", path);
                if (from.getBalance().compareTo(body.getAmount()) < 0)
                    return error(422, "Unprocessable Entity", "Insufficient funds", path);

                from.setBalance(from.getBalance().subtract(body.getAmount()));
                to.setBalance(to.getBalance().add(body.getAmount()));

                TransferResponse tx = TransferResponse.builder()
                        .id(transferSeq.getAndIncrement())
                        .fromAccountId(body.getFromAccountId()).toAccountId(body.getToAccountId())
                        .amount(body.getAmount()).status("COMPLETED").idempotencyKey(key).build();

                idempotency.put(key, tx);
                transactions.add(tx);
                return json(201, tx);
            } finally {
                transferLock.unlock();
            }
        }

        private ResponseDefinition handleGetTransactions(String url) {
            String accountIdParam = qp(url, "accountId");
            List<TransferResponse> result = accountIdParam != null
                    ? transactions.findByAccount(Integer.parseInt(accountIdParam))
                    : transactions.findAll();

            String page = qp(url, "page"), size = qp(url, "size");
            if (page != null && size != null)
                result = transactions.paginate(result, Integer.parseInt(page), Integer.parseInt(size));

            return json(200, result);
        }

        private String qp(String url, String param) {
            if (!url.contains("?")) return null;
            for (String pair : url.substring(url.indexOf('?') + 1).split("&")) {
                String[] kv = pair.split("=");
                if (kv.length == 2 && kv[0].equals(param)) return kv[1];
            }
            return null;
        }

        private int extractId(String path) {
            String[] p = path.split("/");
            return Integer.parseInt(p[p.length - 1]);
        }

        private ResponseDefinition error(int status, String err, String msg, String path) {
            return json(status, ErrorResponse.builder().status(status).error(err).message(msg)
                    .path(path).timestamp(Instant.now().toString()).build());
        }

        private ResponseDefinition json(int status, Object body) {
            try {
                return new ResponseDefinitionBuilder().withStatus(status)
                        .withHeader("Content-Type", "application/json")
                        .withBody(mapper.writeValueAsString(body)).build();
            } catch (JsonProcessingException e) {
                return new ResponseDefinitionBuilder().withStatus(500)
                        .withBody("{\"error\":\"serialization failed\"}").build();
            }
        }
    }
}
