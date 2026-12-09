package dev.celestia.settings;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.TreeSet;

public final class SettingFavorites {
    static final String REMOVED_DYNAMIC_CHAT_FAVORITE = "screen.celestia.chat.dynamic_position";
    static final String REMOVED_SLAYER_KILL_TIME_FAVORITE = "screen.celestia.chat.slayer_kill_time";

    private static final Logger LOGGER = LoggerFactory.getLogger(SettingFavorites.class);
    private final Path path;
    private final Set<String> keys = new TreeSet<>();
    private boolean dirty;

    public SettingFavorites(Path path) {
        this.path = path.toAbsolutePath();
        if (Files.exists(this.path)) {
            try {
                for (String key : Files.readAllLines(this.path)) {
                    String normalized = key.replaceFirst("^screen[.][a-z0-9_]+[.]", "screen.celestia.");
                    keys.add(normalized);
                    dirty |= !key.equals(normalized);
                }
                dirty |= keys.remove(REMOVED_DYNAMIC_CHAT_FAVORITE);
                dirty |= keys.remove(REMOVED_SLAYER_KILL_TIME_FAVORITE);
            } catch (IOException exception) {
                LOGGER.warn("Could not read favorite settings from {}", this.path, exception);
            }
        }
    }

    boolean contains(String key) {
        return keys.contains(key);
    }

    boolean hasFavorites() {
        return !keys.isEmpty();
    }

    Set<String> snapshot() {
        return new TreeSet<>(keys);
    }

    void replace(Set<String> replacement) {
        if (!keys.equals(replacement)) {
            keys.clear();
            keys.addAll(replacement);
            dirty = true;
        }
    }

    void toggle(String key) {
        if (!keys.remove(key)) {
            keys.add(key);
        }
        dirty = true;
    }

    void save() throws IOException {
        if (!dirty) {
            return;
        }
        Files.createDirectories(path.getParent());
        Path temporary = Files.createTempFile(path.getParent(), "celestia-favorites-", ".tmp");
        try {
            Files.write(temporary, keys);
            try {
                Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException exception) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
