package dev.vellum.mobtracker;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class MobTrackerCatalog {
    private static final Pattern LEADING_MARKS = Pattern.compile("^[✯✪☠﴾﴿\\s]+");
    private static final Pattern LEVEL = Pattern.compile("^\\[Lvl?\\s*\\d+\\]\\s*", Pattern.CASE_INSENSITIVE);
    private static final Pattern HEALTH = Pattern.compile(
            "\\s+(?:[0-9,.]+[kmbt]?(?:\\s*/\\s*[0-9,.]+[kmbt]?)?\\s*[❤♥]|DEAD).*$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern SLAYER_TIER = Pattern.compile(
            "^(Inferno Demonlord|Revenant Horror|Sven Packmaster|Tarantula Broodfather|Voidgloom Seraph) [IVX]+$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern FORMATTING = Pattern.compile("§[0-9a-fk-or]", Pattern.CASE_INSENSITIVE);
    private static final double TAG_HORIZONTAL_REACH = 0.7;
    private static final double TAG_VERTICAL_REACH = 0.9;

    public record Entry(String name, Set<String> entityTypes) {
        public String key() { return normalize(name); }
    }

    private static final List<Entry> ENTRIES = read();
    private static final Map<String, Entry> BY_NAME = ENTRIES.stream()
            .collect(Collectors.toUnmodifiableMap(Entry::key, entry -> entry));

    private MobTrackerCatalog() {}

    public static List<Entry> search(String query) {
        String normalized = normalize(query);
        return ENTRIES.stream().filter(entry -> entry.key().contains(normalized)).toList();
    }

    public static Entry identify(String label) {
        String name = FORMATTING.matcher(label).replaceAll("").strip();
        name = LEADING_MARKS.matcher(name).replaceFirst("");
        name = LEVEL.matcher(name).replaceFirst("");
        name = HEALTH.matcher(name).replaceFirst("");
        name = name.strip().replaceFirst("[﴾﴿]$", "").strip();
        name = SLAYER_TIER.matcher(name).replaceFirst("$1");
        String key = normalize(name);
        return BY_NAME.get(switch (key) {
            case "endstone protector" -> "end stone protector";
            case "atoned horror" -> "revenant horror";
            default -> key;
        });
    }

    public static boolean nearNameTag(double horizontalDistanceSquared, double heightAboveFeet, double mobHeight) {
        return horizontalDistanceSquared <= TAG_HORIZONTAL_REACH * TAG_HORIZONTAL_REACH
                && heightAboveFeet >= 0 && heightAboveFeet <= mobHeight + TAG_VERTICAL_REACH;
    }

    private static String normalize(String name) {
        return name.strip().toLowerCase(Locale.ROOT);
    }

    private static List<Entry> read() {
        Map<String, String> names = new LinkedHashMap<>();
        Map<String, Set<String>> types = new LinkedHashMap<>();
        var resource = Objects.requireNonNull(
                MobTrackerCatalog.class.getResourceAsStream("/assets/vellum/skyblock-mobs.tsv"));
        try (var reader = new BufferedReader(new InputStreamReader(resource, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] columns = line.split("\\t", 2);
                String key = normalize(columns[0]);
                names.putIfAbsent(key, columns[0]);
                types.computeIfAbsent(key, ignored -> new LinkedHashSet<>()).add(columns[1]);
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return names.entrySet().stream()
                .map(entry -> new Entry(entry.getValue(), Set.copyOf(types.get(entry.getKey())))).toList();
    }
}
