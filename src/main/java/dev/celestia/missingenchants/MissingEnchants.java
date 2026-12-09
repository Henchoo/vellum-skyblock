package dev.celestia.missingenchants;

import com.google.gson.Gson;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class MissingEnchants {
    private static final String ULTIMATE = "ultimate_";
    private static final String ONE_FOR_ALL = "ultimate_one_for_all";
    private static final Pattern TYPE = Pattern.compile(
            "\\b(?:VERY SPECIAL|COMMON|UNCOMMON|RARE|EPIC|LEGENDARY|MYTHIC|DIVINE|SPECIAL|SUPREME)"
                    + "\\s+(?:DUNGEON\\s+)?([A-Z ]+?)(?=\\s*[^A-Z ]|$)");
    private static final List<String> ROMAN = List.of("", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X");

    private record Data(Map<String, List<String>> enchants, List<List<String>> enchant_pools,
                        Map<String, List<Integer>> enchants_xp_cost) {}

    public record Result(List<String> missing, List<String> upgrades) {}

    public record ItemType(String name, int rarityLine) {}

    private final Map<String, List<String>> byType = new HashMap<>();
    private final List<Set<String>> conflicts;
    private final Map<String, Integer> levels = new HashMap<>();

    public MissingEnchants(Reader json) {
        Data data = new Gson().fromJson(json, Data.class);
        data.enchants.forEach((type, ids) -> byType.put(type.replace(' ', '_'),
                ids.stream().map(MissingEnchants::id).distinct().toList()));
        conflicts = data.enchant_pools.stream()
                .map(pool -> pool.stream().map(MissingEnchants::id).collect(Collectors.toUnmodifiableSet()))
                .toList();
        data.enchants_xp_cost.forEach((name, costs) -> levels.put(id(name), costs.size()));
        // The snapshot lists prices only for the two available books (IV and V).
        levels.put("the_one", 5);
    }

    public ItemType itemType(List<String> tooltip) {
        for (int line = tooltip.size() - 1; line > 0; line--) {
            var match = TYPE.matcher(tooltip.get(line));
            if (!match.find()) continue;
            String type = match.group(1).strip().replace(' ', '_');
            if (byType.containsKey(type)) return new ItemType(type, line);
        }
        return null;
    }

    public Result inspect(String type, Map<String, Integer> applied) {
        List<String> possible = byType.get(type);
        if (possible == null) return new Result(List.of(), List.of());
        Map<String, Integer> current = new HashMap<>();
        applied.forEach((name, level) -> {
            if (level > 0) current.merge(id(name), level, Math::max);
        });

        List<String> missing = new ArrayList<>();
        if (!current.containsKey(ONE_FOR_ALL)) {
            for (String name : possible) {
                if (!name.startsWith(ULTIMATE) && !current.containsKey(name) && !excluded(name, current.keySet())) {
                    missing.add(displayName(name));
                }
            }
            if (possible.stream().anyMatch(name -> name.startsWith(ULTIMATE))
                    && current.keySet().stream().noneMatch(name -> name.startsWith(ULTIMATE))) {
                missing.add("Ultimate enchant");
            }
        }
        List<String> upgrades = new ArrayList<>();
        current.forEach((name, level) -> {
            int max = levels.getOrDefault(name, name.startsWith(ULTIMATE)
                    ? levels.getOrDefault(name.substring(ULTIMATE.length()), 0) : 0);
            if (max > level) upgrades.add(displayName(name) + " " + roman(level) + " → " + roman(max));
        });
        missing.sort(String.CASE_INSENSITIVE_ORDER);
        upgrades.sort(String.CASE_INSENSITIVE_ORDER);
        return new Result(List.copyOf(missing), List.copyOf(upgrades));
    }

    private boolean excluded(String name, Set<String> applied) {
        return conflicts.stream().anyMatch(pool -> pool.contains(name) && applied.stream().anyMatch(pool::contains));
    }

    private static String id(String name) {
        String normalized = name.toLowerCase(Locale.ROOT);
        return normalized.equals("ultimate_reiterate") ? "ultimate_duplex" : normalized;
    }

    private static String displayName(String name) {
        if (name.equals("pristine")) return "Prismatic";
        if (name.equals("aiming")) return "Dragon Tracer";
        if (name.equals("ultimate_wise")) return "Ultimate Wise";
        if (name.equals("turbo_coco")) return "Turbo-Cocoa";
        if (name.equals("turbo_cactus")) return "Turbo-Cacti";
        if (name.startsWith(ULTIMATE)) name = name.substring(ULTIMATE.length());
        String formatted = List.of(name.split("_")).stream().filter(word -> !word.isEmpty())
                .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
                .collect(Collectors.joining(" "));
        return formatted.startsWith("Turbo ") ? formatted.replaceFirst(" ", "-") : formatted;
    }

    private static String roman(int level) {
        return level < ROMAN.size() ? ROMAN.get(level) : Integer.toString(level);
    }
}
