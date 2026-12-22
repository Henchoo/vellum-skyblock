package dev.vellum.settings;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

public final class SettingFavorites {
    static final String REMOVED_DYNAMIC_CHAT_FAVORITE = "screen.vellum.chat.dynamic_position";
    static final String REMOVED_SLAYER_KILL_TIME_FAVORITE = "screen.vellum.chat.slayer_kill_time";
    static final String REMOVED_POSITION_ROUTE_FAVORITE = "screen.vellum.settings.dungeons.positional_message_route";
    private static final Set<String> REMOVED_FAVORITES = Set.of(REMOVED_DYNAMIC_CHAT_FAVORITE,
            REMOVED_SLAYER_KILL_TIME_FAVORITE, REMOVED_POSITION_ROUTE_FAVORITE,
            "screen.vellum.settings.slayer.slayer_ground_item_size",
            "screen.vellum.settings.slayer.slayer_ground_item_timeout");

    private static final Logger LOGGER = LoggerFactory.getLogger(SettingFavorites.class);
    private final Path path;
    private final Set<String> keys = new TreeSet<>();
    private boolean dirty;

    public SettingFavorites(Path path) {
        this.path = path.toAbsolutePath();
        if (Files.exists(this.path)) {
            try {
                for (String key : Files.readAllLines(this.path)) {
                    String normalized = partyGroup(key.replaceFirst("^screen[.][a-z0-9_]+[.]", "screen.vellum."));
                    keys.add(normalized);
                    dirty |= !key.equals(normalized);
                }
                dirty |= keys.removeIf(SettingFavorites::isRemoved);
            } catch (IOException exception) {
                LOGGER.warn("Could not read favorite settings from {}", this.path, exception);
            }
        }
    }

    boolean contains(String key) {
        return keys.contains(key);
    }

    static boolean isRemoved(String key) {
        return REMOVED_FAVORITES.contains(key);
    }

    boolean hasFavorites() {
        return !keys.isEmpty();
    }

    Set<String> snapshot() {
        return new TreeSet<>(keys);
    }

    void replace(Set<String> replacement) {
        var normalized = replacement.stream().map(SettingFavorites::partyGroup).collect(Collectors.toSet());
        if (!keys.equals(normalized)) {
            keys.clear();
            keys.addAll(normalized);
            dirty = true;
        }
    }

    private static String partyGroup(String key) {
        String prefix = "screen.vellum.settings.party_commands.";
        if (!key.startsWith(prefix)) return key;
        return switch (key.substring(prefix.length())) {
            case "party_help", "party_version", "party_sleep", "party_rejoin" -> prefix + "general";
            case "party_level", "party_magical_power" -> prefix + "profile";
            case "party_fiesta" -> prefix + "mining_fiesta";
            default -> key;
        };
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
        Path temporary = Files.createTempFile(path.getParent(), "vellum-favorites-", ".tmp");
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
