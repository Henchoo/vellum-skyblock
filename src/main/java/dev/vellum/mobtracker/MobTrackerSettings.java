package dev.vellum.mobtracker;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MobTrackerSettings {
    public static final int MIN_RANGE = 8;
    public static final int MAX_RANGE = 64;
    private static final int DEFAULT_RANGE = 32;
    private static final Logger LOGGER = LoggerFactory.getLogger(MobTrackerSettings.class);
    private final Path path;
    private final Set<String> tracked = new TreeSet<>();
    private int range = DEFAULT_RANGE;
    private boolean dirty;

    public MobTrackerSettings(Path path) {
        this.path = path.toAbsolutePath();
        if (Files.notExists(this.path)) return;
        var values = new Properties();
        try (var reader = Files.newBufferedReader(this.path)) {
            values.load(reader);
            values.getProperty("mobs", "").lines().filter(line -> !line.isBlank()).forEach(tracked::add);
            try {
                range = Math.clamp(Integer.parseInt(values.getProperty("range", "")), MIN_RANGE, MAX_RANGE);
            } catch (NumberFormatException ignored) {
                // Use the default range while keeping saved selections.
            }
        } catch (IOException | IllegalArgumentException exception) {
            LOGGER.warn("Could not load mob tracker settings from {}", this.path, exception);
        }
    }

    public boolean hasSelection() { return !tracked.isEmpty(); }
    public boolean isTracked(String key) { return tracked.contains(key); }
    public int selectionCount() { return tracked.size(); }
    public int range() { return range; }
    public boolean inRange(double distanceSquared) { return distanceSquared <= range * range; }

    public void setTracked(String key, boolean enabled) {
        dirty |= enabled ? tracked.add(key) : tracked.remove(key);
    }

    public void setRange(int blocks) {
        int next = Math.clamp(blocks, MIN_RANGE, MAX_RANGE);
        dirty |= next != range;
        range = next;
    }

    public void save() throws IOException {
        if (!dirty) return;
        var values = new Properties();
        values.setProperty("range", Integer.toString(range));
        values.setProperty("mobs", String.join("\n", tracked));
        Files.createDirectories(path.getParent());
        Path staging = Files.createTempFile(path.getParent(), "vellum-mob-tracker-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(staging)) {
                values.store(writer, "Vellum Mob Tracker");
            }
            try {
                Files.move(staging, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(staging, path, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
        } finally {
            Files.deleteIfExists(staging);
        }
    }
}
