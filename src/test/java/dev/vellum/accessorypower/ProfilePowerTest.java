package dev.vellum.accessorypower;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProfilePowerTest {
    @Test
    void readsTheProfileLineWithAnIcon() {
        assertEquals(Optional.of("Strawberry"), ProfilePower.fromTabLine(" Profile: Strawberry ♲ "));
        assertEquals(Optional.of("Kiwi"), ProfilePower.fromTabLine("Profile: Kiwi"));
        assertEquals(Optional.empty(), ProfilePower.fromTabLine("Area: Private Island"));
        assertEquals(Optional.empty(), ProfilePower.fromTabLine("Profile: "));
    }

    @Test
    void requestsPowerForTheLocalAccountAndHandlesUnavailableData() throws Exception {
        UUID player = UUID.fromString("eedf8b8c-5249-47de-89b3-7e665921d45d");
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/mp", exchange -> {
            try (exchange) {
                String query = exchange.getRequestURI().getQuery();
                boolean get = exchange.getRequestMethod().equals("GET");
                int power = get && ("uuid=" + player + "&profile=Strawberry").equals(query) ? 2200
                        : get && ("uuid=" + player).equals(query) ? 1234 : -1;
                byte[] body = (power >= 0 ? "{\"highestMagicalPower\":" + power + "}" : "{}").getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(power >= 0 ? 200 : 404, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
        try {
            var client = new ProfilePower(ProfilePower.endpoint("http://127.0.0.1:" + server.getAddress().getPort() + "/mp"));
            assertEquals(OptionalInt.of(2200), client.lookup(player, Optional.of("Strawberry")).get(5, TimeUnit.SECONDS));
            assertEquals(OptionalInt.of(1234), client.lookup(player, Optional.empty()).get(5, TimeUnit.SECONDS));
            assertEquals(OptionalInt.empty(), client.lookup(UUID.randomUUID(), Optional.empty()).get(5, TimeUnit.SECONDS));
            assertEquals(OptionalInt.empty(), new ProfilePower(null).lookup(player, Optional.empty()).get(5, TimeUnit.SECONDS));
        } finally {
            server.stop(0);
        }
    }
}
