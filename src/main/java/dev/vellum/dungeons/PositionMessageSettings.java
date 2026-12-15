package dev.vellum.dungeons;

import dev.vellum.dungeons.PositionalMessages.Trigger;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Properties;
import org.slf4j.LoggerFactory;

public final class PositionMessageSettings {
    public static final int MAX_MESSAGE_LENGTH = 240;

    private final Path path;
    private final EnumMap<Trigger, String> messages = new EnumMap<>(Trigger.class);
    private final EnumSet<Trigger> disabled = EnumSet.noneOf(Trigger.class);
    private boolean dirty;

    public PositionMessageSettings(Path path) {
        this.path = path.toAbsolutePath();
        var properties = new Properties();
        if (Files.exists(this.path)) {
            try (var input = Files.newBufferedReader(this.path)) {
                properties.load(input);
            } catch (IOException | IllegalArgumentException exception) {
                LoggerFactory.getLogger(PositionMessageSettings.class).warn("Could not read positional messages", exception);
                properties.clear();
            }
        }
        for (var trigger : Trigger.values()) {
            messages.put(trigger, sanitize(properties.getProperty(key(trigger), trigger.defaultMessage())));
            if ("false".equalsIgnoreCase(properties.getProperty(key(trigger) + ".enabled"))) disabled.add(trigger);
        }
    }

    public String get(Trigger trigger) {
        return messages.get(trigger);
    }

    public boolean enabled(Trigger trigger) {
        return !disabled.contains(trigger);
    }

    public void setEnabled(Trigger trigger, boolean enabled) {
        dirty |= enabled ? disabled.remove(trigger) : disabled.add(trigger);
    }

    public String messageToSend(Trigger trigger) {
        return enabled(trigger) ? get(trigger) : "";
    }

    public void set(Trigger trigger, String message) {
        String value = sanitize(message);
        dirty |= !value.equals(messages.put(trigger, value));
    }

    private static String sanitize(String message) {
        String clean = message.replaceAll("[\\p{Cc}§]", "").strip();
        if (clean.length() <= MAX_MESSAGE_LENGTH) return clean;
        int end = Character.isHighSurrogate(clean.charAt(MAX_MESSAGE_LENGTH - 1))
                ? MAX_MESSAGE_LENGTH - 1 : MAX_MESSAGE_LENGTH;
        return clean.substring(0, end).stripTrailing();
    }

    private static String key(Trigger trigger) {
        return trigger.name().toLowerCase(Locale.ROOT);
    }

    public void save() throws IOException {
        if (!dirty) return;
        var properties = new Properties();
        messages.forEach((trigger, message) -> properties.setProperty(key(trigger), message));
        disabled.forEach(trigger -> properties.setProperty(key(trigger) + ".enabled", "false"));
        Files.createDirectories(path.getParent());
        Path temp = Files.createTempFile(path.getParent(), "vellum-position-", ".tmp");
        try {
            try (var output = Files.newBufferedWriter(temp)) {
                properties.store(output, "Vellum positional messages");
            }
            try {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
