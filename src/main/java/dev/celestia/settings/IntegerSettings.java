package dev.celestia.settings;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

public final class IntegerSettings<T extends Enum<T> & IntegerSettings.Option> {
    public interface Option {
        int min();
        int max();
        int defaultValue();
    }

    private static final Logger LOGGER = LoggerFactory.getLogger(IntegerSettings.class);
    private final Path path;
    private final EnumMap<T, Integer> values;
    private boolean dirty;

    public IntegerSettings(Path path, Class<T> type) {
        this(path, type, Map.of());
    }

    public IntegerSettings(Path path, Class<T> type, Map<T, T> previousOptions) {
        values = new EnumMap<>(type);
        this.path = path.toAbsolutePath();
        Properties properties = new Properties();
        if (Files.exists(this.path)) {
            try (var reader = Files.newBufferedReader(this.path)) {
                properties.load(reader);
            } catch (IOException | IllegalArgumentException exception) {
                LOGGER.warn("Could not read settings from {}", this.path, exception);
                properties.clear();
            }
        }
        for (T target : type.getEnumConstants()) {
            String value = properties.getProperty(key(target));
            T previous = previousOptions.get(target);
            if (value == null && previous != null) value = properties.getProperty(key(previous));
            values.put(target, parse(target, value));
        }
    }

    public int get(T target) {
        return values.get(target);
    }

    public void set(T target, int value) {
        int clamped = Math.clamp(value, target.min(), target.max());
        dirty |= values.put(target, clamped) != clamped;
    }

    public void save() throws IOException {
        if (!dirty) {
            return;
        }
        Properties properties = new Properties();
        values.forEach((target, value) -> properties.setProperty(key(target), value.toString()));
        Files.createDirectories(path.getParent());
        Path temporary = Files.createTempFile(path.getParent(), "celestia-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(temporary)) {
                properties.store(writer, "Celestia settings");
            }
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

    private static String key(Enum<?> target) {
        return target.name().toLowerCase(Locale.ROOT);
    }

    private static int parse(Option target, String value) {
        if (value == null) {
            return target.defaultValue();
        }
        try {
            return Math.clamp(Integer.parseInt(value), target.min(), target.max());
        } catch (NumberFormatException exception) {
            return target.defaultValue();
        }
    }
}
