package dev.celestia.skyblockitems;

import net.minecraft.SharedConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

final class SkyBlockCatalogSource {
    private static final Logger LOGGER = LoggerFactory.getLogger(SkyBlockCatalogSource.class);
    private static final URI UPSTREAM = URI.create(
            "https://codeload.github.com/NotEnoughUpdates/NotEnoughUpdates-REPO/zip/refs/heads/master");
    private SkyBlockCatalogSource() {}

    static CompletableFuture<SkyBlockCatalog> fetch() {
        return Download.current;
    }

    private static final class Download {
        static volatile CompletableFuture<SkyBlockCatalog> current = downloadAsync().exceptionally(failed -> {
            LOGGER.warn("Could not load the SkyBlock item catalog from NEU", failed);
            return new SkyBlockCatalog(Map.of(), Map.of(), List.of(), Map.of());
        });
    }

    static void install(SkyBlockCatalog catalog) {
        Download.current = CompletableFuture.completedFuture(catalog);
    }

    static CompletableFuture<SkyBlockCatalog> downloadAsync() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return download();
            } catch (IOException failed) {
                throw new CompletionException(failed);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new CompletionException(interrupted);
            }
        }, Thread.ofVirtual().name("Celestia SkyBlock catalog")::start);
    }

    private static SkyBlockCatalog download() throws IOException, InterruptedException {
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()) {
            HttpRequest request = HttpRequest.newBuilder(UPSTREAM).timeout(Duration.ofSeconds(30)).build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != 200) {
                throw new IOException("SkyBlock catalog HTTP status " + response.statusCode());
            }
            return SkyBlockCatalog.read(new ByteArrayInputStream(response.body()),
                    SharedConstants.getCurrentVersion().dataVersion().version());
        }
    }
}
