package dev.skyblockcompanion.skyblockitems;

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

final class SkyBlockCatalogSource {
    private static final Logger LOGGER = LoggerFactory.getLogger(SkyBlockCatalogSource.class);
    private static final URI UPSTREAM = URI.create(
            "https://codeload.github.com/NotEnoughUpdates/NotEnoughUpdates-REPO/zip/refs/heads/master");
    private static final CompletableFuture<SkyBlockCatalog> DOWNLOAD = new CompletableFuture<>();

    static {
        Thread.ofVirtual().name("Vellum SkyBlock catalog").start(() -> {
            try {
                DOWNLOAD.complete(download());
            } catch (IOException | RuntimeException failed) {
                unavailable(failed);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                unavailable(interrupted);
            }
        });
    }

    private SkyBlockCatalogSource() {}

    static CompletableFuture<SkyBlockCatalog> fetch() {
        return DOWNLOAD;
    }

    private static void unavailable(Exception failed) {
        LOGGER.warn("Could not load the SkyBlock item catalog from NEU", failed);
        DOWNLOAD.complete(new SkyBlockCatalog(Map.of(), Map.of(), List.of(), Map.of()));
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
