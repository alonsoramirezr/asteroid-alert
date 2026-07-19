package com.asteroidalert.asteroidalert.infrastructure.nasa;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A tiny controllable stand-in for the NASA API, backed by the JDK's built-in {@link HttpServer}
 * (module {@code jdk.httpserver}, no extra dependency). Unlike {@code MockRestServiceServer} it is a
 * <em>real</em> socket, so it can exercise read timeouts and be driven through the live Resilience4j
 * proxy while counting exactly how many requests actually reached the endpoint.
 *
 * <p>Behaviour is mutable per test via the {@code volatile} fields; call {@link #reset()} in a
 * {@code @BeforeEach}.
 */
final class FakeNasaServer {

    private final HttpServer server;
    private final AtomicInteger hits = new AtomicInteger();

    /** How long to block before responding (simulates a slow/hanging endpoint). */
    private volatile long delayMillis = 0;
    /** The first N requests fail with 500; request N+1 onward succeed with {@link #successBody}. */
    private volatile int failuresBeforeSuccess = 0;
    /** Body returned on a successful (200) response. */
    private volatile String successBody = "{}";

    FakeNasaServer() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException("Could not start FakeNasaServer", e);
        }
        server.createContext("/", exchange -> {
            int hit = hits.incrementAndGet();

            long delay = delayMillis;
            if (delay > 0) {
                try {
                    Thread.sleep(delay);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }
            }

            boolean fail = hit <= failuresBeforeSuccess;
            byte[] body = (fail ? "{\"error\":\"server error\"}" : successBody)
                    .getBytes(StandardCharsets.UTF_8);
            int status = fail ? 500 : 200;

            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();
    }

    String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    int hitCount() {
        return hits.get();
    }

    /** Always respond 500 (used to force retries and open the circuit). */
    void alwaysFail() {
        this.failuresBeforeSuccess = Integer.MAX_VALUE;
    }

    /** Fail the first {@code n} requests with 500, then succeed with {@code body}. */
    void failThenSucceed(int n, String body) {
        this.failuresBeforeSuccess = n;
        this.successBody = body;
    }

    /** Delay every response by {@code millis} to trigger a read timeout. */
    void delay(long millis) {
        this.delayMillis = millis;
    }

    void reset() {
        hits.set(0);
        delayMillis = 0;
        failuresBeforeSuccess = 0;
        successBody = "{}";
    }

    void stop() {
        server.stop(0);
    }
}
