package dev.skyblockcompanion.settings;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Properties;

final class SavedPresets {
    private final Path path;

    SavedPresets(Path path) {
        this.path = path.toAbsolutePath();
    }

    Properties read() throws IOException {
        var presets = new Properties();
        if (Files.notExists(path)) {
            return presets;
        }
        try (var reader = Files.newBufferedReader(path)) {
            presets.load(reader);
        } catch (IllegalArgumentException exception) {
            throw new IOException("Invalid saved preset file", exception);
        }
        return presets;
    }

    List<String> names(Properties presets) {
        return presets.stringPropertyNames().stream().sorted(String.CASE_INSENSITIVE_ORDER.thenComparing(
                java.util.Comparator.naturalOrder())).toList();
    }

    boolean add(String name, String code) throws IOException {
        var presets = read();
        if (presets.stringPropertyNames().stream().anyMatch(name::equalsIgnoreCase)) {
            return false;
        }
        presets.setProperty(name, code);
        write(presets);
        return true;
    }

    void delete(String name) throws IOException {
        var presets = read();
        if (presets.remove(name) != null) {
            write(presets);
        }
    }

    private void write(Properties presets) throws IOException {
        Files.createDirectories(path.getParent());
        Path temporary = Files.createTempFile(path.getParent(), "vellum-presets-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(temporary)) {
                presets.store(writer, "Vellum saved presets");
            }
            try {
                Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
