
package monitoring;

import com.sun.net.httpserver.HttpServer;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public class MetricsServer {

    private final HttpServer server;
    private final PrometheusMeterRegistry registry;

    public MetricsServer(PrometheusMeterRegistry registry)
            throws IOException {

        this.registry = registry;

        server = HttpServer.create(
                new InetSocketAddress("0.0.0.0", 8081), 0);

        server.createContext("/metrics", exchange -> {
            String response = registry.scrape();

            byte[] data = response.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "text/plain; version=0.0.4; charset=utf-8");

            exchange.sendResponseHeaders(200, data.length);

            try (OutputStream output = exchange.getResponseBody()) {
                output.write(data);
            }
        });

        server.setExecutor(null);
    }

    public void start() {
        server.start();
        System.out.println("Metrics endpoint: http://localhost:8081/metrics");
    }

    public void stop() {
        server.stop(0);
    }
}

