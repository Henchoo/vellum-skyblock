package dev.vellum.accessorypower;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

public final class ProfilePower {
    private static final Pattern TAB_PROFILE = Pattern.compile("Profile:\\s*([A-Za-z]{1,32})[\\s\\p{Co}\\p{S}\\p{M}]*");
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final URI endpoint;

    ProfilePower(URI endpoint) {
        this.endpoint = endpoint;
    }

    public static ProfilePower configured() {
        try (var stream = ProfilePower.class.getResourceAsStream("/vellum-mp-endpoint.txt")) {
            if (stream == null) return new ProfilePower(null);
            return new ProfilePower(endpoint(new String(stream.readAllBytes(), StandardCharsets.UTF_8).strip()));
        } catch (IOException | IllegalArgumentException invalid) {
            return new ProfilePower(null);
        }
    }

    static URI endpoint(String url) {
        if (url.isEmpty()) return null;
        var uri = URI.create(url);
        boolean local = "http".equalsIgnoreCase(uri.getScheme())
                && ("127.0.0.1".equals(uri.getHost()) || "localhost".equalsIgnoreCase(uri.getHost()));
        if ((!local && !"https".equalsIgnoreCase(uri.getScheme())) || uri.getHost() == null
                || uri.getRawQuery() != null || uri.getRawFragment() != null || uri.getRawUserInfo() != null) {
            throw new IllegalArgumentException("Expected a Vellum HTTPS endpoint");
        }
        return uri;
    }

    public static Optional<String> fromTabLine(String line) {
        var match = TAB_PROFILE.matcher(line.strip());
        return match.matches() ? Optional.of(match.group(1)) : Optional.empty();
    }

    public CompletableFuture<OptionalInt> lookup(UUID player, Optional<String> profile) {
        if (endpoint == null) return CompletableFuture.completedFuture(OptionalInt.empty());
        String profileQuery = profile.map(name -> "&profile=" + URLEncoder.encode(name, StandardCharsets.UTF_8)).orElse("");
        var request = HttpRequest.newBuilder(URI.create(endpoint + "?uuid=" + player + profileQuery))
                .timeout(Duration.ofSeconds(12)).GET().build();
        return http.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> response.statusCode() == 200 ? read(response.body()) : OptionalInt.empty())
                .exceptionally(error -> OptionalInt.empty());
    }

    static OptionalInt read(String body) {
        if (!(JsonParser.parseString(body) instanceof JsonObject object)) return OptionalInt.empty();
        var value = object.get("highestMagicalPower");
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            return OptionalInt.empty();
        }
        try {
            int power = value.getAsBigDecimal().intValueExact();
            return power < 0 ? OptionalInt.empty() : OptionalInt.of(power);
        } catch (ArithmeticException invalid) {
            return OptionalInt.empty();
        }
    }
}
