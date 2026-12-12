package dev.vellum.accessorypower;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProfilePowerTest {
    @Test
    void requestsPowerForTheLocalAccountAndHandlesUnavailableData() throws Exception {
        UUID player = UUID.fromString("eedf8b8c-5249-47de-89b3-7e665921d45d");
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/mp", exchange -> {
            try (exchange) {
                boolean matches = exchange.getRequestMethod().equals("GET")
                        && ("uuid=" + player).equals(exchange.getRequestURI().getQuery());
                byte[] body = (matches ? "{\"highestMagicalPower\":1234}" : "{}").getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(matches ? 200 : 404, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
        try {
            var client = new ProfilePower(ProfilePower.endpoint("http://127.0.0.1:" + server.getAddress().getPort() + "/mp"));
            assertEquals(OptionalInt.of(1234), client.lookup(player).get(5, TimeUnit.SECONDS));
            assertEquals(OptionalInt.empty(), client.lookup(UUID.randomUUID()).get(5, TimeUnit.SECONDS));
            assertEquals(OptionalInt.empty(), new ProfilePower(null).lookup(player).get(5, TimeUnit.SECONDS));
        } finally {
            server.stop(0);
        }
    }
}
